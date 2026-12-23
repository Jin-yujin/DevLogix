# DevLogix API 연동 가이드

## 1. 실행과 인증

[개발 환경 설정](SETUP.md)에 따라 Java 17, MySQL 8.4 및 V4 스키마를 준비합니다. STS의 BackendApplication 실행 구성이나 VS Code의 PowerShell에 환경변수를 설정하고 백엔드를 시작합니다.

| 환경변수 | 용도 |
|---|---|
| `DB_PASSWORD` | 기존 로컬 DB 계정의 비밀번호 |
| `JWT_SECRET` | 32바이트 이상 난수를 표준 Base64로 인코딩한 서명 키 |
| `SPRING_PROFILES_ACTIVE` | 로컬 Swagger는 `dev`, 운영은 `prod` |
| `GMS_API_KEY` | 실제 분석을 허용한 개발 환경에서만 백엔드에 설정할 선택 항목 |
| `GMS_MODEL` | 모델명, 생략하면 `gpt-4o-mini`. 공백 없이 유효한 모델명을 100자 이내로 설정 |

프론트엔드 환경변수, Git, 공유 실행 구성, 로그, 스크린샷에 인증정보를 넣지 않습니다. 키가 없어도 로그인, 에러 CRUD, 분석 이력, 트러블슈팅을 사용할 수 있습니다. 분석 생성만 GMS가 필요합니다.

회원가입과 로그인 후 `POST /api/auth/login` 응답의 `data.accessToken`을 사용합니다. 아래 모든 요청에 `Authorization: Bearer <accessToken>`이 필요합니다. 서버는 JWT subject로 소유자를 결정합니다. 요청 본문에 userId를 보내지 않습니다.

## 2. 실제 API

| 메서드 | 경로 | 성공 | 동작 |
|---|---|---|---|
| GET | `/api/users/me` | 200 | 본인 공개 프로필 및 가입 일시 |
| PUT | `/api/users/me` | 200 | 본인 닉네임 변경 |
| POST | `/api/users/me/password` | 200 | 현재 비밀번호 검증, 비밀번호 변경 및 기존 JWT 무효화 |
| POST | `/api/errors` | 201 | 미해결 에러 등록 |
| POST | `/api/errors/with-images` | 201 | 이미지 첨부 포함 에러 등록 |
| GET | `/api/errors` | 200 | 본인 에러 목록, 최신순 |
| GET | `/api/errors/{id}` | 200 | 에러 상세 |
| PUT | `/api/errors/{id}` | 200 | 편집 필드 전체 교체, 해결 상태 유지 |
| PUT | `/api/errors/{id}/with-images` | 200 | 에러 및 첨부 이미지 수정 |
| DELETE | `/api/errors/{id}` | 200 | 휴지통 이동, data는 null |
| PATCH | `/api/errors/{id}/status` | 200 | 해결 상태만 변경 |
| POST | `/api/errors/{id}/analyze` | 201 | 본문 없이 분석 또는 재분석 후 한 건 저장 |
| GET | `/api/errors/{id}/analyses` | 200 | 본인 에러의 분석 이력, 최신순 |
| POST, GET | `/api/errors/{errorId}/troubleshootings` | 201 / 200 | 에러에 트러블슈팅 등록 / 목록 |
| POST | `/api/errors/{errorId}/troubleshootings/improvement-analysis` | 200 | 저장 전 코드 개선 효과 분석과 저장 검증 정보 반환 |
| POST | `/api/errors/{errorId}/troubleshootings/with-images` | 201 | 이미지 첨부 포함 트러블슈팅 등록 |
| PUT | `/api/troubleshootings/{id}/with-images` | 200 | 트러블슈팅 및 첨부 이미지 수정 |
| GET | `/api/troubleshootings` | 200 | 본인 트러블슈팅 목록 |
| GET | `/api/troubleshootings/favorites` | 200 | 본인 즐겨찾기 목록 |
| GET, PUT, DELETE | `/api/troubleshootings/{id}` | 200 | 저장된 분석을 포함한 상세 / 수정 / 휴지통 이동 |
| PATCH | `/api/troubleshootings/{id}/favorite` | 200 | 즐겨찾기 등록·해제 |
| GET | `/api/images/{id}` | 200 | 인증된 소유자 이미지 조회 |
| GET | `/api/dashboard?days=30` | 200 | 본인 에러·트러블슈팅·즐겨찾기 통계 |
| GET | `/api/trash` | 200 | 잠정 삭제된 본인 기록 목록 |
| POST | `/api/trash/{recordType}/{id}/restore` | 200 | 휴지통 기록 복원 |
| DELETE | `/api/trash/{recordType}/{id}` | 200 | 휴지통 기록 영구 삭제 |
| GET | `/api/growth-reports/weekly/statistics?weekStart=2026-12-21` | 200 | 주간 통계 |
| GET | `/api/growth-reports/weekly?weekStart=2026-12-21` | 200 | 현재 통계와 저장된 분석 상태 |
| POST | `/api/growth-reports/weekly/generate?weekStart=2026-12-21` | 200 | 주간 리포트 생성, 같은 주의 저장 결과가 있으면 조회 |
| POST | `/api/growth-reports/weekly/regenerate?weekStart=2026-12-21` | 200 | 주간 리포트 명시적 재생성 |

경로의 id는 해당 기록의 양의 정수 ID입니다. Axios의 `response.data`가 공통 응답이며 실제 값은 `response.data.data`입니다. 휴지통 이동·복원·영구 삭제 성공 응답의 `data`는 `null`입니다.

### 등록과 수정

POST와 PUT은 같은 JSON 본문을 받습니다. 필수 항목은 공백만 사용할 수 없습니다. title은 200자, language는 50자, 선택 항목 framework는 100자까지입니다. 선택 `otherMemo`는 최대 5,000자입니다. 상세는 1~10개이며 각 `errorMessage`가 필수입니다. 선택 `filePath`는 최대 500자, `codeSnippet`은 UTF-8 기준 최대 65,535바이트입니다. 상세 전체 입력은 262,144바이트 이내입니다. PUT에서 생략한 선택 필드는 null이 됩니다.

```json
{
  "title": "검색 결과 렌더링 오류",
  "language": "JavaScript",
  "framework": "Vue",
  "details": [
    {
      "filePath": "src/components/Search.vue",
      "errorMessage": "Cannot read properties of undefined",
      "codeSnippet": "rows[0].name"
    },
    {
      "filePath": "src/api/search.js",
      "errorMessage": "검색 결과가 비어 있습니다.",
      "codeSnippet": "return response.data"
    }
  ],
  "otherMemo": "재현 환경과 추가 관찰"
}
```

기존 API 클라이언트와의 호환을 위해 평면 `errorMessage` 및 `codeSnippet`도 계속 받을 수 있습니다. `details`가 있으면 상세 배열이 원본이고, DB의 평면 필드와 응답의 평면 alias는 첫 상세와 일치합니다. 상세 등록·수정은 부모 에러와 같은 트랜잭션에서 처리되고 입력 순서가 `sortOrder`로 유지됩니다. 등록 응답 예시입니다. 상세·수정·상태 변경도 같은 형태의 data 객체를 반환합니다.

```json
{
  "success": true,
  "message": "에러 등록 성공",
  "data": {
    "id": 17,
    "userId": 1,
    "title": "검색 결과 렌더링 오류",
    "language": "JavaScript",
    "framework": "Vue",
    "errorMessage": "Cannot read properties of undefined",
    "codeSnippet": "rows[0].name",
    "details": [
      {
        "id": 31,
        "errorRecordId": 17,
        "filePath": "src/components/Search.vue",
        "errorMessage": "Cannot read properties of undefined",
        "codeSnippet": "rows[0].name",
        "sortOrder": 0
      }
    ],
    "status": "UNSOLVED",
    "createdAt": "2026-12-21T12:00:00",
    "updatedAt": "2026-12-21T12:00:00"
  }
}
```

### 목록·상태·삭제

- `GET /api/errors?keyword=undefined&language=JavaScript&status=UNSOLVED`에서 조건은 함께 적용합니다. keyword는 제목, 언어, 프레임워크, 기존 에러 메시지, 모든 상세 메시지·경로에서 대소문자 무시 부분 검색합니다. 자유 입력 `language`는 앞뒤 공백 제거 후 대소문자 무시 부분 검색이며, 검색형 선택 UI의 `languageExact`는 정확 일치이고 `languageExact`가 우선합니다. `EXISTS`로 상세가 여러 개 일치해도 부모 에러는 한 번만 반환됩니다. 상태는 정확 일치입니다.
- 목록의 data는 에러 객체 배열입니다. 페이지네이션은 없으며 결과가 없으면 `{"success":true,"message":"에러 목록 조회 성공","data":[]}`입니다.
- `PATCH /api/errors/17/status` 본문은 `{"status":"SOLVED"}` 또는 `{"status":"UNSOLVED"}`입니다. AI 분석은 상태를 바꾸지 않습니다. 신규 트러블슈팅 작성 화면에서 체크한 경우 트러블슈팅 저장 성공 후 기존 상태 API로 연결 에러를 `SOLVED`로 변경합니다. 이미 `SOLVED`이면 요청을 생략합니다. 트러블슈팅 저장 실패 시 상태 변경은 요청하지 않으며, 상태 변경만 실패한 경우 저장된 트러블슈팅을 중복 생성하지 않고 상태 변경만 재시도합니다. 수정 화면에는 이 옵션이 없습니다.
- 에러와 트러블슈팅 DELETE는 기록을 휴지통으로 이동합니다. 연결된 하위 데이터는 보존하고 일반 API에서 숨깁니다. 에러를 움직였다가 복원하면 원래 활성 상태였던 하위 기록과 첨부가 다시 보입니다.

### 휴지통

- `recordType`은 `ERROR` 또는 `TROUBLESHOOTING`입니다. 목록 응답은 `recordType`, `id`, `title`, `deletedAt`, `expiresAt`, `remainingDays`, `linkedTroubleshootings`를 반환합니다. 날짜는 한국 표준시이며 남은 일수는 올림하고 만료 후에는 0을 반환합니다.
- 삭제된 에러의 자식은 일반 API에서 숨겨지며 휴지통 응답에서 부모의 `linkedTroubleshootings`에 한 번만 표시됩니다. 자식의 `individuallyDeleted`로 개별 삭제 여부를 구분합니다. 부모가 휴지통에 있는 동안 자식 단독 복원과 영구 삭제는 404이며, 부모 복원 후에도 개별 삭제된 자식은 휴지통에 남습니다. 다른 사용자의 기록과 이미 영구 삭제된 기록은 404입니다.
- 자동 정리는 앱 시작 및 설정된 간격에 삭제 시각이 현재로부터 7일 이전이거나 정확히 7일 전인 행을 영구 삭제합니다. 만료 표시 후에도 작업이 처리하기 전까지 복원할 수 있습니다. 동시에 복원과 정리가 실행되면 DB 행 잠금과 삭제 시각 조건에 따라 먼저 반영된 작업이 적용됩니다. 영구 삭제 시 에러 상세, AI 분석, 상태 이력, 하위 기록·개선 분석 및 첨부가 외래 키로 정리됩니다.

### AI 분석

`POST /api/errors/17/analyze`에는 요청 본문이 없습니다. 저장된 제목, 언어, 프레임워크와 모든 파일별 상세(파일 경로, 메시지, 코드)를 저장 순서대로 GMS로 전송합니다. 이미지 원본은 전송하지 않습니다. 프롬프트는 각 파일 역할과 에러 위치, 근거 기반 데이터 흐름·의존 관계, 근본 원인과 파생 오류를 구분하고 가능한 수정 파일을 설명하도록 요청합니다. 확인되지 않은 관계는 추정으로 표시하고 실제 실행·측정 사실을 생성하지 않도록 제한합니다. 사전에 개인정보와 비밀값을 직접 제거하세요. 분석은 명시적인 버튼 클릭으로만 실행하고 자동 재시도하지 않습니다.

```json
{
  "success": true,
  "message": "AI 분석 성공",
  "data": {
    "id": 3,
    "errorRecordId": 17,
    "rootCause": "검색 결과가 비어 있습니다.",
    "explanation": "첫 번째 항목이 없어 속성을 읽을 수 없습니다.",
    "solution": "항목이 있는지 확인하세요.",
    "suggestedCode": "rows[0]?.name ?? ''",
    "modelName": "gpt-4o-mini",
    "createdAt": "2026-12-21T12:05:00"
  }
}
```

분석 id와 원본 errorRecordId를 구분합니다. `GET /api/errors/17/analyses`의 data는 위 분석 객체의 배열입니다. 이력이 없으면 빈 배열입니다. 신규 응답과 과거 이력에서 `suggestedCode`의 null, 빈 값, 공백, 문자열 `"null"`과 `"undefined"`는 null로 반환합니다. 화면과 내보내기에 추천 영역이 생략되며 정상 코드 안의 키워드는 보존합니다. 해결 방법의 번호별 단계는 줄바꿈을 유지합니다. 사용자 코드와 모델 응답은 Vue 텍스트 보간으로 출력합니다.

### AI 트러블슈팅 개선 효과 분석

`POST /api/errors/17/troubleshootings/improvement-analysis`는 로그인 사용자의 에러 소유권을 확인한 뒤 연결된 다중 상세와 아래 입력을 함께 분석합니다. 트러블슈팅을 저장하기 전에도 호출할 수 있습니다.

```json
{
  "originalCode": "return rows[0].name",
  "improvedCode": "return rows[0]?.name ?? ''",
  "resolutionNote": "빈 검색 결과에서 오류를 재현했습니다.",
  "improvementReason": "검색 결과가 없어도 화면이 정상 표시되어야 합니다."
}
```

미리보기 응답의 `data`에는 `summary`, `stability`, `performance`, `maintainability`, `considerations`, `suggestedEffect`, `modelName`, `analyzedAt`, `inputHash`, `inputSnapshot`, `stale`, `analysisProof`가 포함됩니다. 트러블슈팅을 등록·수정할 때 선택한 새 미리보기 응답의 전체 `data`를 `improvementAnalysis` 필드로 보냅니다. multipart 요청에서는 JSON Blob `request`에 동일한 필드를 넣습니다.

서버는 소유자, 입력 스냅샷과 결과의 저장 검증 정보를 확인합니다. 변조·잘못된 필드는 400, 분석 뒤 에러 상세·Before·After·WHY·해결 과정이 달라졌으면 409를 반환합니다. 다시 분석하거나 새 분석을 제외해 기록만 저장할 수 있습니다. 분석 필드를 생략한 편집은 기존 결과를 보존합니다. 트러블슈팅 상세의 `improvementAnalysis`에는 최신 저장 결과와 `stale`이 포함되며 저장 검증 정보는 미리보기 응답에만 있습니다. 화면과 내보내기는 분석 일시·모델·이전 분석 표시를 제공합니다. 추천 문장은 사용자가 반영을 선택할 때 기존 개선 효과에 추가되며 WHY는 사용자가 편집합니다.

AI 분석 요청은 빈 코드, 줄바꿈 표기와 주변 공백을 제외하고 동일한 코드, 명백한 반복 입력, 근거 없는 WHY에 대해 GMS 호출 전에 400과 이유를 반환합니다. 기록 저장에는 기존 필수 항목 정책을 적용합니다. 모델이 개선 근거 부족을 반환하면 `suggestedEffect`는 빈 문자열이며 분석 UI에 추천 반영 버튼이 표시되지 않습니다.

```json
{
  "success": true,
  "message": "개선 효과 분석 성공",
  "data": {
    "summary": "실제 변경 내용을 요약합니다.",
    "stability": "근거가 확인되는 효과 또는 불확실성",
    "performance": "측정 자료가 없어 성능 효과를 판단할 수 없습니다.",
    "maintainability": "코드에서 확인되는 유지보수성 변화",
    "considerations": "잠재 부작용이나 회귀 가능성",
    "suggestedEffect": "개선 효과 입력란에 추가할 추천 문장"
  }
}
```

예시는 분석 본문 필드만 표시합니다. 기존 에러 분석과 개선 효과 분석은 GMS 공통 클라이언트의 연결 제한 10초와 읽기 제한 60초를 사용합니다. 에러 분석 응답의 `rootCause`, `explanation`, `solution`은 필수 문자열이며 `suggestedCode`는 선택입니다. 에러·개선 효과 분석 본문의 각 문자열은 10,000자 이내입니다.

### 주간 성장 리포트

- `weekStart`는 ISO 날짜 형식의 월요일입니다. 생략하면 한국 표준시 기준 이번 주를 사용하며 미래 주나 월요일이 아닌 날짜는 400입니다. 조회 범위는 월요일 00:00 이상, 다음 월요일 00:00 미만입니다.
- `newErrors`는 그 주 작성한 활성 에러 수, `solvedErrors`는 그 주에 `SOLVED`로 전환한 서로 다른 활성 에러 수입니다. 같은 에러가 여러 번 해결되어도 한 건이며 V4 이전의 해결 시각은 추정하지 않습니다. `newErrorResolutionRate`는 `solvedNewErrors / newErrors × 100`이고 신규 에러가 없으면 0입니다.
- 해당 주에 작성한 활성 트러블슈팅 및 공백이 아닌 WHY, 에러 AI 분석 생성 건수와 개선 분석 일시 기준의 저장된 분석 건수를 집계합니다. 언어와 프레임워크는 신규 에러 기반 상위 8개이며 비교 지표는 직전 주와의 건수 차이입니다. 알려진 언어는 드롭다운의 표준 이름으로 대소문자·앞뒤 공백 변형을 합산합니다. 나머지 자유 입력은 그대로 집계합니다. 삭제된 기록 및 삭제된 부모의 하위 데이터는 전체 집계에서 제외합니다.
- GET 요청은 GMS를 사용하지 않습니다. 결과에는 `statistics`, `analysis`, `modelName`, `generatedAt`, `stale`, `analysisRestriction`, `availableCandidates`, `insufficientData`, `evidenceRecordCount`가 있습니다. 통계는 현재 시점 기준이며, 원본 수정 후에도 이전 분석과 생성 당시의 모델·일시를 표시합니다. 화면과 내보내기에는 통계와 분석의 기준 시점 차이를 표시합니다.
- 원본이 삭제됐으면 `analysisRestriction: SOURCE_DELETED`, 원본 추적 정보가 없는 기존 리포트에서 변경이 감지됐으면 `LEGACY_EVIDENCE`를 반환합니다. 두 경우 모두 `analysis`는 `null`이며, `availableCandidates`는 여전히 접근 가능한 추천 기록의 현재 제목과 ID만 반환합니다. 추적 가능한 삭제 원본을 모두 복원하면 이전 본문을 다시 조회할 수 있습니다.
- 생성 요청은 신규 또는 실제 해결로 전환한 에러와 해당 주 트러블슈팅에서 각각 최대 12개를 가져옵니다. 분석 자료가 2건 미만이면 호출 없이 `insufficientData: true`를 반환합니다. 제목, 기술 정보, 상태 및 길이를 제한한 해결 과정·WHY·개선 효과를 사용합니다. 코드·원본 에러 메시지·이미지와 감지한 민감정보는 전송 대상에서 제외합니다. 포트폴리오 후보의 ID는 분석에 포함된 본인의 활성 트러블슈팅으로 제한합니다.
- 같은 사용자·주차는 한 행을 보관합니다. 같은 서버에서 생성 중에 다시 요청하거나 저장 직전에 원본·리포트가 바뀌면 409입니다. GMS 호출이 실패하면 502를 반환하고 기존 결과는 보존합니다. Markdown과 PDF 인쇄는 조회 API와 동일한 공개 정책을 적용합니다.

### 오류 처리

```json
{"success":false,"message":"에러 기록을 찾을 수 없습니다.","data":null}
```

| HTTP | 처리 기준 |
|---|---|
| 400 | 잘못된 ID, 입력값·상태 오류 또는 분석 전 민감정보 감지. message를 확인합니다. |
| 401 | 로그인 필요 또는 토큰 만료. 기존 인터셉터에 위임합니다. |
| 404 | 에러가 없거나 다른 사용자 기록입니다. 목록으로 돌아가도록 안내합니다. |
| 502 | GMS 키·모델 설정, 통신, 응답 형식 오류 등으로 분석 실패. 기존 Axios는 5xx 메시지를 일반화하므로 error.status로 구분합니다. |

### 프로필과 비밀번호 변경

`GET /api/users/me`는 `id`, `email`, `nickname`, `createdAt`을 반환합니다. `PUT /api/users/me`는 `{"nickname":"Developer"}` 형식으로 본인 닉네임을 변경하고 최신 프로필을 반환합니다. 이메일은 로그인 식별자이므로 변경하지 않습니다.

`POST /api/users/me/password`는 아래 필드를 받습니다.

```json
{
  "currentPassword": "현재 비밀번호",
  "newPassword": "새 비밀번호",
  "confirmation": "새 비밀번호"
}
```

서버는 BCrypt로 현재 비밀번호를 검증하고 확인값, 기존 비밀번호 재사용 여부 및 UTF-8 72바이트 제한을 확인합니다. 잘못된 현재 비밀번호는 400이며 사용자 세션을 무효화하지 않습니다. 성공하면 DB의 `token_version`을 증가시키고 JWT decoder가 매 인증 요청에서 토큰 버전을 검사하므로 변경 전 해당 사용자의 토큰은 거부됩니다. 성공한 프론트엔드는 로그아웃하고 다시 로그인합니다. 반복 실패 시도에 대한 분산 rate limiter는 아직 적용하지 않았습니다.

### 이미지 및 기타 메모

이미지 변경 API는 기존 JSON 요청 경로를 유지하며 `with-images` 경로에서 multipart를 사용합니다. 각 multipart 요청에는 JSON Blob `request`, 반복 가능한 `images`, 보존할 기존 이미지 ID의 JSON Blob `keepImageIds`를 보냅니다. 서버는 JPEG/PNG/WebP 실제 형식과 확장자를 검사하며 기록당 5장, 장당 5MB까지 허용합니다. 이미지는 DB BLOB으로 저장되고 `GET /api/images/{id}`는 인증 후 소유자 기록의 이미지인지 확인합니다. SVG 및 기타 형식은 허용하지 않으며 이미지 원본은 GMS에 보내지 않습니다. `otherMemo`는 에러 및 트러블슈팅에 선택적으로 저장하며 5,000자까지입니다.

## 3. 대시보드 집계

`days`는 1~90이며 기본값은 30입니다. 일별 에러/트러블슈팅은 기간의 모든 날짜를 포함하고 데이터가 없는 날은 0으로 반환합니다. 기간 비교는 같은 길이의 직전 기간을 사용하고, 직전 값이 0이면 변화율은 null입니다. 해결률은 전체 에러 중 해결된 에러의 비율이며 에러가 없으면 0입니다. AI 활용률 및 트러블슈팅 작성률은 하위 행이 아니라 해당 기록이 하나 이상 있는 distinct 부모 에러 / 전체 부모 에러를 기준으로 합니다. 기술 통계와 목록은 전체 기간을 사용하고 기간별 활동만 `days` 범위에 제한합니다.

```json
{
  "success": true,
  "message": "대시보드 조회 성공",
  "data": {
    "totalErrors": 3,
    "totalTroubleshootings": 2,
    "solvedErrors": 2,
    "unsolvedErrors": 1,
    "resolutionRate": 66.7,
    "favoriteCount": 1,
    "errorsWithTroubleshooting": 1,
    "troubleshootingRate": 33.3,
    "errorsWithAiAnalysis": 2,
    "aiAnalysisRate": 66.7,
    "languageStats": [{"language": "Java", "count": 2, "solvedCount": 1, "unsolvedCount": 1, "resolutionRate": 50.0}],
    "frameworkStats": [{"framework": "Spring", "count": 1}],
    "dailyStats": [{"date": "2026-12-22", "count": 1}],
    "dailyTroubleshootingStats": [{"date": "2026-12-22", "count": 1}],
    "periodChanges": {
      "currentErrorCount": 1, "previousErrorCount": 0, "errorCountChange": 1,
      "errorChangePercent": null, "currentTroubleshootingCount": 1,
      "previousTroubleshootingCount": 0, "troubleshootingCountChange": 1,
      "troubleshootingChangePercent": null
    },
    "oldestUnresolvedErrors": [],
    "recentUnresolvedErrors": [],
    "recentErrors": [],
    "recentTroubleshootings": [],
    "recentAiAnalyses": [],
    "favoriteTroubleshootings": [],
    "recommendations": []
  }
}
```

`favoriteCount`는 본인 즐겨찾기 트러블슈팅 수입니다. 해결 완료 건수, 에러 수, 트러블슈팅 수, 즐겨찾기 수와 기술 통계는 전체 기간 기준이며 일별 추이와 비교만 요청 기간입니다. 평균 해결 시간 등 실제 스키마로 계산할 수 없는 지표는 제공하지 않습니다.

## 4. Vue 화면 및 API 연결

기존 `frontend/src/api/axios.js`는 baseURL이 `/api`이고 JWT를 자동으로 추가합니다. 별도 인스턴스나 토큰 저장소를 만들지 않습니다. 기본 제한 시간은 10초이므로 AI 요청에만 더 긴 시간을 적용합니다.

```js
import api from '@/api/axios'

export async function listErrors(params = {}) {
  const response = await api.get('/errors', { params })
  return response.data.data
}

export async function analyzeError(id) {
  const response = await api.post('/errors/' + id + '/analyze', null, { timeout: 80000 })
  return response.data.data
}
```

현재 `frontend/src/router/index.js`는 보호된 ServiceLayout 아래에서 대시보드, 에러·트러블슈팅 CRUD, 즐겨찾기, 마이페이지, 비밀번호 변경, 보고서 인쇄 화면을 연결합니다. 프로필 메뉴에는 마이페이지, 비밀번호 변경, 로그아웃이 있습니다.

상세 화면의 Markdown 내보내기는 이미지가 없으면 UTF-8 `.md`를, 이미지가 있으면 상대 경로 이미지 파일을 포함한 `.zip`을 다운로드합니다. 코드에는 내용과 겹치지 않는 Markdown fence를 사용합니다. PDF 보고서는 A4 인쇄 레이아웃으로 표시되며 브라우저 인쇄 기능에서 **PDF로 저장**을 선택합니다. 서버가 PDF를 직접 생성하는 방식이 아님을 인쇄 화면에 안내합니다.

각 API 모듈은 공통 응답의 `response.data.data`를 반환합니다. 에러 상세에서 `recordsForError(errorId)`를 조회하고 작성 화면으로 이동하면 query의 `errorId`가 해당 에러에 고정됩니다. 트러블슈팅 목록의 검색은 현재 내려받은 사용자 기록에서 제목, 에러 제목, 언어, 프레임워크, WHY를 대상으로 수행합니다.

분석 요청 중 버튼을 비활성화하고 finally에서 해제합니다. 에러 상세의 첫 로딩에서는 이력 GET만 호출하며, 분석 생성은 사용자 확인 후 명시적으로 요청합니다. 컴포넌트별 로딩·빈 목록·실패 상태를 구분하고 토큰과 전체 요청 객체를 콘솔에 출력하지 않습니다. API 화면·Axios 인스턴스·Pinia 인증 상태를 새로 중복 구현하지 않습니다.

```js
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { recordsForError } from '@/api/troubleshooting'

// script setup에서 사용
const auth = useAuthStore()
const router = useRouter()
// 템플릿에서 auth.user?.nickname, auth.isAuthenticated 사용
const loadSolutions = (errorId) => recordsForError(errorId)
const writeSolution = (errorId) =>
  router.push({ path: '/troubleshootings/new', query: { errorId } })
```

에러 상세에서 트러블슈팅 작성 링크를 누르면 `errorId`가 query로 전달되고, 작성 화면은 해당 에러에 연결해 저장합니다. 연결하지 않은 새 트러블슈팅 작성에서는 에러 목록을 선택하고, 수정 화면에서는 기존 연결 에러를 유지합니다. 신규 작성의 해결 상태 체크 옵션은 기본 해제이며 체크한 경우 저장에 성공한 뒤 상태 변경 API를 호출합니다. 상태 변경 실패 시 저장 성공을 안내하고 다시 저장하는 대신 상태 변경만 재시도합니다. 트러블슈팅 목록·즐겨찾기 화면은 사용자 기록을 조회하고, 상세 화면에서 해결 내용과 Before/After 코드를 표시합니다.

에러 목록·상세·AI 분석·분석 이력과 대시보드는 구현되어 있습니다. 에러 상세 진입 시 저장된 분석 이력을 조회하며, GMS 분석 생성은 사용자가 명시적으로 요청할 때 실행됩니다. 대시보드의 실제 집계 필드와 범위는 위 API 설명을 기준으로 합니다. 서버 측 AI 사용자별 호출 제한 및 사용량 관리는 아직 구현되지 않았으며 향후 개선 사항입니다.

## 5. 확인 순서

1. [SETUP](SETUP.md)의 dev 설정으로 백엔드를 실행하고 [Swagger UI](http://localhost:8080/swagger-ui/index.html)에서 Auth 로그인 후 Authorize에 data.accessToken만 입력합니다.
2. 로컬 개발 DB에 테스트 전용 에러를 등록합니다. Error Records에서 검색, 상세, 수정, 상태 변경을 확인하고 다른 테스트 계정에서 같은 ID에 404가 반환되는지 확인합니다.
3. AI Analysis에서 이력 GET을 확인합니다. 실제 분석 POST는 사용량 차감과 데이터 전송에 동의한 경우에만 실행합니다. 키가 없는 경우 POST는 502이며 다른 기능은 계속 동작합니다.
4. 원래 계정으로 트러블슈팅을 등록하고 연결을 확인합니다. 삭제 확인은 본인이 만든 폐기 가능한 테스트 데이터에만 수행합니다.
5. 외부 호출 없이 검증하려면 backend에서 `.\gradlew.bat clean build`를 실행합니다. 통합 테스트는 H2를 사용하고 GMS는 모의 클라이언트와 모의 HTTP 서버로 검증합니다. 프론트엔드는 `npm run build`, `npm run lint:check`, `node --test tests\*.test.js`로 확인합니다.

실제 AI 분석 POST는 종류별 입력 자료를 GMS에 전송하며 사용량이 발생할 수 있습니다. 같은 서버의 성장 리포트는 동일 사용자의 같은 주 요청을 한 번씩 처리합니다. 사용자별 사용량 제한은 향후 개선 사항입니다.

모의 GMS 테스트에서 의미 없는 Before·After·WHY 입력의 사전 차단, 향후 분석 결과의 근거 부족 처리, 기존 추천 코드의 null 정규화를 검증합니다.
