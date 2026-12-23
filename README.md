# DevLogix

### Don't just fix it. Understand it.

AI 기반 개발자 에러 분석 및 트러블슈팅 지식 관리 서비스입니다. 에러를 기록하고, AI 분석을 참고하며, 실제로 적용한 해결 과정과 그 이유(WHY)를 축적합니다. 로컬 실행 및 화면 시연을 대상으로 하며, 공개 배포 URL은 제공하지 않습니다.

## 프로젝트 목표와 핵심 가치

- **이해하는 해결:** 에러의 원인과 기술적 배경을 이해합니다.
- **검증 가능한 기록:** AI 제안과 개발자가 실제 적용한 코드를 분리합니다.
- **WHY 중심 학습:** 개선 근거와 효과를 함께 기록해 경험을 재사용합니다.
- **개인 데이터 보호:** JWT 사용자 기준으로 기록을 분리하고 소유권을 확인합니다.

## 주요 기능

| 기능 | 구현 내용 | 담당 |
|---|---|---|
| 회원가입·로그인·프로필 | 입력 검증, BCrypt, 내 정보·가입일, 닉네임 변경, 토큰 버전 기반 비밀번호 변경 | 팀원 B |
| 에러 기록 | 사용자별 CRUD, 파일별 다중 상세, 이미지·기타 메모, 통합 검색·언어·상태 필터 | 팀원 A |
| AI 에러 분석 | 다중 에러 상세 기반 GMS 분석, 구조화 결과 저장, 재분석·이력 조회 | 팀원 A |
| 대시보드 | 부모 에러 기준 해결·활용률, 기간별 에러/트러블슈팅, 기술 통계, 미해결·최근 활동 | 팀원 A |
| 트러블슈팅 | 에러 연결, 이미지·기타 메모, Before/After 코드, WHY·개선 효과, Myers 기반 Diff | 팀원 B |
| AI 개선 효과 분석 | 항목별 미리보기, 트러블슈팅 저장 시 분석 결과 보관, 입력 변경 시 이전 분석 표시 | 팀원 B |
| 즐겨찾기 | 등록·해제, 사용자별 목록, 상세 상태 동기화 | 팀원 B |
| 휴지통 | 에러와 트러블슈팅 복원, 7일 경과 후 자동 영구 삭제 | 팀원 B |
| 주간 성장 리포트 | 주간 통계, AI 학습 분석, 다음 주 목표 및 포트폴리오 후보 | 팀원 B |
| 내보내기 | 상세 기록과 주간 성장 리포트 Markdown, 이미지 포함 기록 ZIP, 브라우저 PDF 저장 | 팀원 B |
| 공통 UI | 언어 검색형 선택, 프로필 메뉴, 반응형 화면과 실패·빈 상태 처리 | 팀원 B |

로그아웃은 브라우저의 Access Token과 사용자 상태를 제거합니다. 로그아웃은 서버 토큰을 폐기하지 않지만 비밀번호 변경은 토큰 버전을 증가시켜 기존 JWT를 무효화합니다. 자동 갱신은 제공하지 않습니다.

## 기술 스택

| 구분 | 기술 |
|---|---|
| Backend | Java 17, Spring Boot 4.0.10, Spring Security |
| Persistence | MyBatis 4.0.1, MySQL 8.4 |
| Authentication | JWT Access Token, BCrypt |
| AI | SSAFY GMS API (백엔드에서 호출) |
| API 문서 | Springdoc OpenAPI / Swagger UI |
| Frontend | Vue 3 Composition API, JavaScript, Vite |
| Client state / routing | Pinia, Vue Router |
| HTTP | Axios 공통 인스턴스 |
| Test | JUnit 5, Spring MockMvc, H2, Node.js `node:test` |

## 시스템 아키텍처

```mermaid
flowchart LR
    Browser[Vue 3 SPA] -->|Axios /api via Vite proxy| API[Spring Boot REST API]
    API --> Security[Spring Security / JWT]
    API --> Mapper[MyBatis]
    Mapper --> DB[(MySQL)]
    API -->|명시적 분석 요청| GMS[SSAFY GMS API]
```

```mermaid
flowchart TD
    Controller --> Service
    Service --> Mapper
    Mapper --> MySQL
    AIService[AI Error Analysis Service] --> GMSClient
    GMSClient --> GMS[SSAFY GMS]
    AIService --> AnalysisMapper
    AnalysisMapper --> MySQL
    ImprovementService[Improvement Analysis Service] --> GMSClient
```

프론트엔드의 API 기본 경로는 `/api`이며 Vite 개발 서버가 `localhost:8080` 백엔드로 프록시합니다. GMS 키는 백엔드 환경변수로만 전달됩니다.

## 데이터 모델 (ERD)

```mermaid
erDiagram
    USERS ||--o{ ERROR_RECORDS : owns
    USERS ||--o{ IMAGE_ATTACHMENTS : owns
    ERROR_RECORDS ||--|{ ERROR_DETAILS : contains
    ERROR_RECORDS ||--o{ AI_ANALYSES : has_history
    ERROR_RECORDS ||--o{ TROUBLESHOOTINGS : has_solutions
    ERROR_RECORDS ||--o{ ERROR_STATUS_HISTORY : has_transitions
    TROUBLESHOOTINGS ||--o{ TROUBLESHOOTING_IMPROVEMENT_ANALYSES : has_analyses
    USERS ||--o{ WEEKLY_GROWTH_REPORTS : owns
    ERROR_RECORDS ||--o{ IMAGE_ATTACHMENTS : includes
    TROUBLESHOOTINGS ||--o{ IMAGE_ATTACHMENTS : includes

    USERS {
        BIGINT id PK
        VARCHAR email UK
        VARCHAR password
        VARCHAR nickname
        BIGINT token_version
        DATETIME created_at
        DATETIME updated_at
    }
    ERROR_RECORDS {
        BIGINT id PK
        BIGINT user_id FK
        VARCHAR title
        VARCHAR language
        VARCHAR framework
        TEXT error_message
        TEXT code_snippet
        TEXT other_memo
        VARCHAR status
        DATETIME created_at
        DATETIME updated_at
        DATETIME deleted_at
    }
    ERROR_DETAILS {
        BIGINT id PK
        BIGINT error_record_id FK
        VARCHAR file_path
        TEXT error_message
        TEXT code_snippet
        INT sort_order
    }
    AI_ANALYSES {
        BIGINT id PK
        BIGINT error_record_id FK
        TEXT root_cause
        TEXT explanation
        TEXT solution
        TEXT suggested_code
        VARCHAR model_name
        DATETIME created_at
    }
    TROUBLESHOOTINGS {
        BIGINT id PK
        BIGINT error_record_id FK
        VARCHAR title
        TEXT resolution_note
        TEXT original_code
        TEXT improved_code
        TEXT improvement_reason
        TEXT improvement_effect
        TEXT other_memo
        BOOLEAN is_favorite
        DATETIME created_at
        DATETIME updated_at
        DATETIME deleted_at
    }
    ERROR_STATUS_HISTORY {
        BIGINT id PK
        BIGINT error_record_id FK
        VARCHAR status
        DATETIME changed_at
    }
    TROUBLESHOOTING_IMPROVEMENT_ANALYSES {
        BIGINT id PK
        BIGINT troubleshooting_id FK
        TEXT summary
        TEXT stability
        TEXT performance
        TEXT maintainability
        TEXT considerations
        TEXT suggested_effect
        VARCHAR model_name
        DATETIME analyzed_at
        CHAR input_hash
        LONGTEXT input_snapshot
        DATETIME created_at
    }
    WEEKLY_GROWTH_REPORTS {
        BIGINT id PK
        BIGINT user_id FK
        DATE week_start
        DATE week_end
        LONGTEXT statistics_snapshot
        LONGTEXT evidence_snapshot
        LONGTEXT report_content
        CHAR evidence_hash
        VARCHAR model_name
        DATETIME generated_at
        DATETIME created_at
        DATETIME updated_at
    }
    IMAGE_ATTACHMENTS {
        BIGINT id PK
        BIGINT user_id FK
        BIGINT error_record_id FK
        BIGINT troubleshooting_id FK
        VARCHAR file_name
        VARCHAR content_type
        INT size_bytes
        INT sort_order
        LONGBLOB image_data
        DATETIME created_at
    }
```

즐겨찾기는 `troubleshootings.is_favorite`에 저장합니다. 휴지통 이동은 `deleted_at`을 기록하며 에러의 상세, AI 분석, 트러블슈팅과 첨부 이미지를 보존합니다. 영구 삭제할 때 외래 키가 연결 데이터도 삭제합니다. 성장 리포트는 사용자·주 시작일마다 한 건입니다. 신규 설치는 `database/schema.sql`을 사용하고, V3가 적용된 기존 DB는 V4 마이그레이션을 적용합니다. [PowerShell·MySQL CLI 설정 및 V4 절차](docs/SETUP.md#v4-휴지통-및-성장-리포트-마이그레이션)

## 기능 명세 및 API

모든 성공·실패 응답은 `{ "success": boolean, "message": string, "data": object | array | null }` 형식입니다. 보호 API는 `Authorization: Bearer <accessToken>`을 사용하며, 서버는 토큰 subject로 사용자를 결정합니다. 요청 본문의 `userId`는 소유권 판단에 사용하지 않습니다.

| 기능 | 메서드 및 경로 | 성공 |
|---|---|---:|
| 회원가입 | `POST /api/auth/signup` | 201 |
| 로그인 | `POST /api/auth/login` | 200 |
| 내 정보 | `GET /api/users/me` | 200 |
| 닉네임 변경 | `PUT /api/users/me` | 200 |
| 비밀번호 변경 및 기존 토큰 무효화 | `POST /api/users/me/password` | 200 |
| 에러 등록 / 목록 | `POST /api/errors`, `GET /api/errors` | 201 / 200 |
| 에러 상세 / 수정 / 삭제 | `GET, PUT, DELETE /api/errors/{id}` | 200 |
| 해결 상태 변경 | `PATCH /api/errors/{id}/status` | 200 |
| AI 분석 / 재분석 | `POST /api/errors/{id}/analyze` | 201 |
| AI 분석 이력 | `GET /api/errors/{id}/analyses` | 200 |
| 트러블슈팅 개선 효과 분석 | `POST /api/errors/{errorId}/troubleshootings/improvement-analysis` | 200 |
| 에러별 트러블슈팅 등록 / 목록 | `POST, GET /api/errors/{errorId}/troubleshootings` | 201 / 200 |
| 트러블슈팅 목록 / 즐겨찾기 목록 | `GET /api/troubleshootings`, `GET /api/troubleshootings/favorites` | 200 |
| 트러블슈팅 상세 / 수정 / 삭제 | `GET, PUT, DELETE /api/troubleshootings/{id}` | 200 |
| 에러 이미지 포함 등록 / 수정 | `POST /api/errors/with-images`, `PUT /api/errors/{id}/with-images` | 201 / 200 |
| 트러블슈팅 이미지 포함 등록 / 수정 | `POST /api/errors/{errorId}/troubleshootings/with-images`, `PUT /api/troubleshootings/{id}/with-images` | 201 / 200 |
| 인증 이미지 조회 | `GET /api/images/{id}` | 200 |
| 즐겨찾기 상태 변경 | `PATCH /api/troubleshootings/{id}/favorite` | 200 |
| 대시보드 통계 | `GET /api/dashboard?days=30` | 200 |
| 휴지통 목록 | `GET /api/trash` | 200 |
| 복원 / 영구 삭제 | `POST /api/trash/{recordType}/{id}/restore`, `DELETE /api/trash/{recordType}/{id}` | 200 |
| 주간 통계 / 리포트 조회 | `GET /api/growth-reports/weekly/statistics`, `GET /api/growth-reports/weekly` | 200 |
| 주간 리포트 생성 / 재생성 | `POST /api/growth-reports/weekly/generate`, `POST /api/growth-reports/weekly/regenerate` | 200 |

`GET /api/errors`는 선택 쿼리 `keyword`, `language`, `status`를 함께 적용합니다. keyword는 제목, 언어, 프레임워크, 기존 에러 메시지, 모든 상세의 에러 메시지와 파일 경로를 대소문자 구분 없이 부분 검색하고 앞뒤 공백을 제거합니다. 자유 입력 `language`도 대소문자 구분 없는 부분 검색이며 앞뒤 공백을 제거하고 빈 입력은 필터를 적용하지 않습니다. 여러 상세가 일치해도 부모 에러는 한 번만 반환됩니다. 상태 값은 `SOLVED` 또는 `UNSOLVED`입니다. 페이지네이션은 없으며 목록은 최신순입니다.

### 요청 예시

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
  ]
}
```

상세 배열은 순서대로 저장하며 1~10개를 받습니다. 각 에러 메시지는 필수이고 파일 경로는 선택(최대 500자), 관련 코드는 선택입니다. 제목은 200자, 언어는 50자, 프레임워크는 100자 이내이며 상세별 메시지·코드는 UTF-8 기준 각각 최대 65,535바이트, 전체 입력은 262,144바이트 이내입니다. 기존 클라이언트의 평면 `errorMessage`, `codeSnippet` 요청도 지원합니다. 신규 상세 배열이 오면 그것을 기준으로 저장하고 평면 필드와 응답 alias는 첫 상세와 일치시킵니다. 수정 API는 전체 교체 방식입니다.

트러블슈팅은 `POST /api/errors/{errorId}/troubleshootings`로 에러에 연결합니다. `title` 및 `improvementReason`(WHY)은 필수이고 제목은 200자, 각 본문은 UTF-8 65,535바이트 이내입니다.
신규 작성 화면에서 선택한 경우 트러블슈팅 저장에 성공한 뒤 기존 `PATCH /api/errors/{errorId}/status` API를 사용해 관련 에러를 `SOLVED`로 변경합니다. 기본값은 선택 해제이며, 이미 해결된 에러에는 상태 변경 요청을 생략합니다. 트러블슈팅 저장 실패 시 상태를 변경하지 않습니다. 상태 변경만 실패하면 저장된 트러블슈팅은 유지하고 상태 변경만 재시도해 중복 생성을 방지합니다. 수정 화면에는 이 옵션이 없습니다.

```json
{
  "title": "빈 검색 결과 처리",
  "resolutionNote": "빈 배열에서 재현했다.",
  "originalCode": "const name = rows[0].name",
  "improvedCode": "const name = rows[0]?.name ?? ''",
  "improvementReason": "검색 결과가 없어도 화면이 정상 표시되어야 한다.",
  "improvementEffect": "빈 결과에서 속성 접근 오류가 발생하지 않는다."
}
```

AI 개선 효과 분석은 트러블슈팅 저장 전 `originalCode`, `improvedCode`, `resolutionNote`, `improvementReason`과 소유한 에러의 상세를 바탕으로 실행합니다. 분석 응답의 `data`에는 분석 본문, 분석 시각, 모델, 입력 스냅샷, 저장 검증 정보가 포함됩니다. 작성·수정 요청의 `improvementAnalysis`에 새 결과를 포함하면 트러블슈팅과 함께 저장합니다. 일반 편집은 기존 분석을 보존하며 분석 대상이 바뀌면 상세와 내보내기에 이전 결과로 표시합니다. 추천 문장은 사용자가 반영을 선택할 때 개선 효과에 추가됩니다. [트러블슈팅 개선 분석 API](docs/INTEGRATION.md#ai-트러블슈팅-개선-효과-분석)

```json
{
  "success": true,
  "message": "개선 효과 분석 성공",
  "data": {
    "summary": "실제 코드 변경을 요약합니다.",
    "stability": "근거가 확인되는 안정성 효과 또는 불확실성",
    "performance": "측정 자료가 없어 성능 효과를 판단할 수 없습니다.",
    "maintainability": "실제 변경으로 확인되는 유지보수성 변화",
    "considerations": "잠재 부작용 또는 회귀 테스트 항목",
    "suggestedEffect": "개선 효과 입력란에 추가할 추천 문장",
    "modelName": "gpt-4o-mini",
    "analyzedAt": "2026-12-23T12:00:00",
    "stale": false
  }
}
```

위 예시는 표시용 필드 일부입니다. 저장할 때는 실제 응답의 전체 `data`를 사용합니다.

### 공통 응답 예시

```json
{
  "success": true,
  "message": "로그인 성공",
  "data": {
    "accessToken": "<발급된 Access Token>"
  }
}
```

주요 오류 상태는 입력 오류 400, 인증 실패/만료 401, 중복 이메일 409, 데이터 없음 또는 타인 소유 데이터 404, AI 분석 실패 502입니다. 삭제 성공은 `data: null`입니다.

에러 및 트러블슈팅에는 선택 `otherMemo`를 저장할 수 있으며 최대 5,000자입니다. 이미지 저장은 기존 JSON 요청과 별도 multipart `with-images` 경로를 사용하여 기존 API 클라이언트와 호환됩니다. JPEG, PNG, WebP만 가능하고 서버에서 형식·크기·개수를 검사합니다. 상세 화면의 Markdown 내보내기는 이미지가 있으면 상대 경로 이미지 파일을 포함한 ZIP을 만듭니다. PDF 보고서는 A4 인쇄 레이아웃이며 브라우저 인쇄 대화상자에서 PDF로 저장합니다. 별도 PDF 서비스나 폰트 라이브러리를 추가하지 않습니다.

비밀번호 변경은 `POST /api/users/me/password`로 현재 비밀번호, 새 비밀번호, 확인값을 전송합니다. 새 비밀번호는 UTF-8 72바이트 이하이고 현재 비밀번호와 달라야 합니다. 성공 시 `users.token_version`이 증가하여 서버가 이전 JWT를 거부합니다. 프로필 이메일은 읽기 전용이며 닉네임은 `PUT /api/users/me`에서 변경합니다.

### AI 분석 동작

분석은 사용자가 에러 상세에서 명시적으로 요청할 때에만 GMS를 호출합니다. 저장된 에러 정보가 백엔드에서 GMS로 전송되므로 민감정보는 먼저 제거해야 합니다. 분석 결과는 `rootCause`, `explanation`, `solution`, `suggestedCode`로 저장되며 실제 적용 코드는 트러블슈팅의 `improvedCode`에 따로 기록합니다. 키가 없거나 GMS/응답에 문제가 있으면 502를 반환하고, 다른 CRUD 기능은 계속 사용할 수 있습니다.

에러 분석은 파일별 `details`의 경로, 메시지, 코드를 저장 순서대로 전달합니다. AI 프롬프트는 파일 역할과 에러 위치, 근거가 확인되는 파일 간 데이터 흐름·의존 관계, 근본 원인과 파생 오류를 구분하도록 요청합니다. 해결 단계는 줄바꿈된 번호 목록으로, 수정 방향과 가능한 파일별 코드 예시를 제시하도록 합니다. 확인할 수 없는 API·코드 관계는 추정으로 표시하고 실제 실행·측정 사실을 만들어내지 않도록 제한합니다. 개선 효과 분석과 성장 리포트 AI 분석은 사용자가 생성 버튼을 누를 때 호출합니다.

### 휴지통과 주간 성장 리포트

- 휴지통은 프로필 메뉴와 마이페이지에서 엽니다. 일반 화면과 내보내기에서 삭제된 기록과 삭제된 에러의 하위 기록을 숨깁니다. 부모 에러를 복원하면 연결 데이터가 다시 표시되며, 먼저 개별 삭제된 트러블슈팅은 휴지통에 남습니다. 자동 정리는 7일이 지난 기록을 삭제하며 기본 점검 간격은 1시간입니다.
- 사이드바의 **Growth Report** 또는 대시보드 바로가기에서 주간 통계와 저장된 리포트를 봅니다. 주간 범위는 한국 표준시 월요일부터 일요일까지입니다. 주중 해결 전환은 에러당 한 번 세고, 신규 에러 해결률은 해당 주 신규 에러 중 현재 해결 상태인 비율입니다.
- 원본을 수정하면 저장된 분석과 생성 일시·모델을 유지하고, 현재 통계와 분석의 기준 시점 차이를 경고합니다. 원본을 삭제하면 안전하게 분리할 수 없는 분석 본문과 추천 사유를 숨깁니다. 새 분석은 재생성 버튼으로 요청하며 Markdown과 PDF도 같은 공개 정책을 적용합니다. [API 및 집계 세부 기준](docs/INTEGRATION.md#주간-성장-리포트)

## 대시보드 집계

`GET /api/dashboard?days=30`은 로그인 사용자의 데이터만 집계합니다. `days`는 1~90(기본 30)입니다.

| 응답 필드 | 의미 |
|---|---|
| `totalErrors` | 사용자 에러 총계 |
| `totalTroubleshootings` | 사용자 트러블슈팅 총계 |
| `solvedErrors`, `unsolvedErrors` | 상태별 에러 수 |
| `resolutionRate` | 해결률(%), 소수점 첫째 자리 반올림, 에러가 없으면 0 |
| `favoriteCount` | 즐겨찾기한 트러블슈팅 수 |
| `errorsWithTroubleshooting`, `troubleshootingRate` | 트러블슈팅이 하나 이상 연결된 부모 에러 수 및 전체 에러 대비 비율 |
| `errorsWithAiAnalysis`, `aiAnalysisRate` | AI 분석이 하나 이상 있는 부모 에러 수 및 전체 에러 대비 비율 |
| `languageStats` | 언어별 부모 에러 수, 해결/미해결 수 및 해결률 |
| `frameworkStats` | 프레임워크별 부모 에러 수 |
| `dailyStats`, `dailyTroubleshootingStats` | 요청 기간의 날짜별 에러·트러블슈팅 수, 비어 있는 날짜는 0 |
| `periodChanges` | 동일 길이 직전 기간과 비교한 두 활동의 건수 변화 |
| `oldestUnresolvedErrors`, `recentUnresolvedErrors` | 오래된/최근 미해결 에러 |
| `recentErrors`, `recentTroubleshootings`, `recentAiAnalyses` | 최근 기록 활동 |
| `favoriteTroubleshootings`, `recommendations` | 즐겨찾기 바로가기와 실제 집계 기반 추천 |

예시:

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
    "languageStats": [{"language": "Java", "count": 2}],
    "dailyStats": [{"date": "2026-12-22", "count": 1}]
  }
}
```

## 로컬 실행

상세 절차 및 Windows PowerShell 예시는 [`docs/SETUP.md`](docs/SETUP.md), API/GMS 연동 설명은 [`docs/INTEGRATION.md`](docs/INTEGRATION.md)를 참고하세요.

필수 환경은 JDK 17, Node.js `^22.18.0` 또는 `>=24.12.0`, MySQL 8.4.x입니다. 신규 DB는 `database/schema.sql`을 실행하고, V3까지 적용된 DB는 V4 마이그레이션을 적용한 뒤 백엔드 실행 환경에 다음 변수를 지정합니다. [설치 및 V4 검증 절차](docs/SETUP.md)

| 환경변수 | 필수 | 설명 |
|---|---|---|
| `DB_PASSWORD` | 필수 | `devlogix_user` 로컬 MySQL 비밀번호 |
| `JWT_SECRET` | 필수 | Base64 디코딩 기준 32바이트 이상인 서명 키 |
| `SPRING_PROFILES_ACTIVE` | 개발용 | Swagger 및 로컬 DB 테스트용 `dev`; 운영은 `prod` |
| `GMS_API_KEY` | 분석 시 | 백엔드 전용 GMS API Key. 미설정 시 분석 생성은 실패하지만 나머지 기능 사용 가능 |
| `GMS_MODEL` | 선택 | GMS 모델명, 기본값 `gpt-4o-mini`, 최대 100자 |
| `DEVLOGIX_TRASH_PURGE_ENABLED` | 선택 | 자동 영구 삭제 활성 여부, 기본값 `true` |
| `DEVLOGIX_TRASH_PURGE_INTERVAL_MS` | 선택 | 자동 정리 간격, 기본값 `3600000` |

민감한 값은 Git, 프론트엔드 `VITE_` 변수, 공유 실행 구성이나 로그에 넣지 않습니다.

```powershell
# 터미널 1: 백엔드 (환경변수 값은 각자 로컬에서 안전하게 설정)
cd backend
$env:DB_PASSWORD = '<local-db-password>'
$env:JWT_SECRET = '<base64-encoded-random-key>'
$env:SPRING_PROFILES_ACTIVE = 'dev'
.\gradlew.bat bootRun

# 터미널 2: 프론트엔드
cd frontend
npm ci
npm run dev
```

기본 주소는 프론트엔드 `http://localhost:5173`, 백엔드 `http://localhost:8080`입니다. `/api/test`는 dev 프로필에서만 제공되며 Vite 프록시와 DB 연결 확인용입니다.

### Swagger

백엔드 `dev` 프로필에서만 공개됩니다.

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

기본 및 `prod` 프로필에서는 비활성화됩니다. Swagger에서 회원가입/로그인 후 응답의 `data.accessToken`만 Authorize에 입력합니다. 개발 DB에 쓰기 요청을 보낼 때는 테스트 전용 데이터를 사용하세요.

## 테스트 및 정적 검사

Windows PowerShell에서 실행합니다.

```powershell
cd backend
.\gradlew.bat clean build

cd ..\frontend
npm run build
npm run lint:check
node --test tests\*.test.js
```

`npm run lint`도 검사 전용이며 파일을 변경하지 않습니다. 자동 수정은 명시적으로 `npm run lint:fix`를 실행할 때만 수행됩니다. 백엔드 통합 테스트는 H2 및 GMS Mock을 사용하므로 실제 MySQL 데이터나 GMS 사용량을 변경하지 않습니다.

3차 개발 검증에서 백엔드 H2·GMS Mock 테스트 58개와 프론트엔드 테스트 44개가 통과했습니다. 프론트엔드 빌드와 `lint:check`도 통과했습니다. Mock API를 사용하는 Chrome에서 휴지통 필터·복원·영구 삭제 확인창, 성장 리포트 생성, 390px 화면, 긴 한글을 넣은 PDF 인쇄와 이전 분석 숨김을 확인했습니다. 실제 MySQL V4 적용과 외부 GMS 호출은 실행하지 않았습니다.

최종 QA에서는 백엔드 H2·GMS Mock 테스트 63개, 프론트엔드 테스트 46개, 양쪽 빌드와 프론트엔드 린트를 통과했습니다. 모의 Chrome에서 성장 리포트 원본 수정·삭제에 따른 PDF 표시, 모바일 프로필 메뉴, 휴지통 검색, 긴 Before/After 코드의 독립 스크롤을 확인했습니다. 적용된 V4 스키마를 사용하므로 최종 QA를 위한 추가 마이그레이션은 없습니다.

2026-12-22의 2차 회귀 검증에서는 `gradlew.bat clean build`와 백엔드 40개 테스트, 프론트엔드 빌드·`lint:check`·28개 테스트가 통과했습니다. Mock API 브라우저에서 로그인, 다중 에러 등록·상세, AI 에러 분석, AI 개선 효과 미리보기·반영, 트러블슈팅 저장·수정, 즐겨찾기 및 로그아웃을 확인했습니다. 사이드바는 1920×1080, 1366×768, 390×844 CSS 뷰포트에서 확인했습니다.

## 팀원별 역할

| 담당 | 주요 업무 |
|---|---|
| 팀원 A — Data Analytics & AI | 에러 기록 CRUD·검색·필터, AI API·프롬프트·응답 구조화, 분석 이력, 대시보드 및 통계 |
| 팀원 B — Full Stack Development | 회원가입·로그인·JWT, 회원 정보, 트러블슈팅 CRUD, WHY·코드 비교, 즐겨찾기, 공통 UI·설정·문서 |

## 디렉터리 구조

```text
DevLogix/
├── backend/
│   ├── src/main/java/com/devlogix/  # 기능별 Controller, Service, Mapper, DTO
│   ├── src/main/resources/          # application.yaml, MyBatis XML
│   ├── src/test/                    # 인증·CRUD·AI Mock·통계·OpenAPI 테스트
│   └── build.gradle
├── frontend/
│   ├── src/api/                     # Axios 기반 API 모듈
│   ├── src/components/              # 공통 및 기능 컴포넌트
│   ├── src/router/                  # Vue Router 및 페이지 메타데이터
│   ├── src/stores/                  # Pinia 인증 상태
│   ├── src/views/                   # 로그인, 대시보드, 에러, 트러블슈팅 화면
│   └── tests/                       # Node.js 자동화 테스트
├── database/
│   ├── schema.sql
│   └── migrations/
│       ├── V2__error_details.sql
│       └── V2__error_details_verify.sql
├── docs/SETUP.md
├── docs/INTEGRATION.md
└── README.md
```

## 향후 개선 사항

- AI 분석의 서버 측 사용자별 호출 제한, 쿨다운 및 사용량 관리
- 에러·트러블슈팅 목록의 페이지네이션과 대량 데이터 최적화
- 저장 전 작성 내용의 임시 보관/복구 UX
- 토큰 만료·로그아웃을 포함한 세션 정책 고도화
- 실제 배포는 현재 범위가 아니며, 공개 서비스 구성은 별도 보안 검토 후 결정
