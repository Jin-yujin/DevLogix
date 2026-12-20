# 에러 기록 및 AI 분석 연동 가이드

## 1. 실행과 인증

[개발 환경 설정](SETUP.md)에 따라 Java 17, MySQL과 로컬 개발 DB를 준비합니다. IntelliJ의 BackendApplication 실행 구성에서 환경변수를 설정하고 백엔드를 재시작합니다.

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
| POST | `/api/errors` | 201 | 미해결 에러 등록 |
| GET | `/api/errors` | 200 | 본인 에러 목록, 최신순 |
| GET | `/api/errors/{id}` | 200 | 에러 상세 |
| PUT | `/api/errors/{id}` | 200 | 편집 필드 전체 교체, 해결 상태 유지 |
| DELETE | `/api/errors/{id}` | 200 | 삭제 후 data는 null |
| PATCH | `/api/errors/{id}/status` | 200 | 해결 상태만 변경 |
| POST | `/api/errors/{id}/analyze` | 201 | 본문 없이 분석 또는 재분석 후 한 건 저장 |
| GET | `/api/errors/{id}/analyses` | 200 | 본인 에러의 분석 이력, 최신순 |

경로의 id는 양의 에러 기록 ID입니다. 이전 팀원 브랜치의 최상위 객체·배열 응답은 공통 형식으로 감쌌습니다. 삭제는 본문이 없는 204에서 공통 본문이 있는 200으로 바뀌었습니다. Axios의 `response.data`가 공통 응답이며 실제 값은 `response.data.data`입니다.

### 등록과 수정

POST와 PUT은 같은 JSON 본문을 받습니다. 필수 항목은 공백만 사용할 수 없습니다. title은 200자, language는 50자, 선택 항목 framework는 100자까지입니다. 필수 errorMessage와 선택 codeSnippet은 각각 UTF-8 기준 최대 65,535바이트입니다. PUT에서 생략한 선택 필드는 null이 됩니다.

```json
{
  "title": "검색 결과 렌더링 오류",
  "language": "JavaScript",
  "framework": "Vue",
  "errorMessage": "Cannot read properties of undefined",
  "codeSnippet": "rows[0].name"
}
```

등록 응답 예시입니다. 상세·수정·상태 변경도 같은 형태의 data 객체를 반환합니다.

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
    "status": "UNSOLVED",
    "createdAt": "2026-12-21T12:00:00",
    "updatedAt": "2026-12-21T12:00:00"
  }
}
```

### 목록·상태·삭제

- `GET /api/errors?keyword=undefined&language=JavaScript&status=UNSOLVED`에서 세 조건은 모두 선택이며 동시에 적용합니다. keyword는 제목 또는 메시지의 SQL LIKE 부분 검색입니다. %와 _는 와일드카드입니다. language와 status는 일치 조건입니다. 필터를 해제할 때는 해당 파라미터를 생략합니다.
- 목록의 data는 에러 객체 배열입니다. 페이지네이션은 없으며 결과가 없으면 `{"success":true,"message":"에러 목록 조회 성공","data":[]}`입니다.
- `PATCH /api/errors/17/status` 본문은 `{"status":"SOLVED"}` 또는 `{"status":"UNSOLVED"}`입니다. 분석이나 트러블슈팅 작성은 상태를 바꾸지 않습니다.
- **삭제 전에 연결된 AI 이력과 트러블슈팅, 즐겨찾기도 모두 사라진다는 확인창을 표시하세요.** 기존 외래키의 ON DELETE CASCADE가 적용됩니다. 성공 응답은 `{"success":true,"message":"에러 삭제 성공","data":null}`입니다.

### AI 분석

`POST /api/errors/17/analyze`에는 요청 본문이 없습니다. 저장된 제목, 언어, 프레임워크, 에러 메시지, 코드를 GMS로 전송합니다. 사전에 개인정보와 비밀값을 직접 제거하세요. 서버의 일부 패턴 검사는 모든 민감정보를 탐지하지 못합니다. 분석은 명시적인 버튼 클릭으로만 실행하고 자동 재시도하지 않습니다. 매번 비용이 발생할 수 있습니다.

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

분석 id와 원본 errorRecordId를 구분합니다. `GET /api/errors/17/analyses`의 data는 위 분석 객체의 배열입니다. 이력이 없으면 빈 배열입니다. suggestedCode는 null일 수 있고 실제 개선 코드인 improvedCode와 분리합니다. 사용자 코드와 모델 응답은 Vue 텍스트 보간으로 출력하고 v-html에 전달하지 않습니다.

서버는 `https://gms.ssafy.io/gmsapi/api.openai.com/v1/chat/completions`에 model과 messages를 보내고 choices[0].message.content의 JSON을 읽습니다. rootCause, explanation, solution은 필수 문자열이며 suggestedCode는 선택입니다. 항목별 최대 10,000자로 제한합니다. 연결 제한 10초, 읽기 제한 60초입니다. 브라우저에서 시간이 초과되더라도 서버가 저장했을 수 있으므로 이력을 먼저 확인합니다.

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

## 3. Vue 연결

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

분석 요청 중에는 버튼을 비활성화하고 finally에서 해제합니다. 에러 상세의 첫 로딩에서는 이력 GET만 호출합니다. 컴포넌트별 로딩·빈 목록·실패 상태를 구분하고 토큰과 전체 요청 객체를 콘솔에 출력하지 않습니다.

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

에러 상세에서 위 함수에 에러의 `id`를 전달합니다. 기존 트러블슈팅 작성 화면은 `GET /api/errors`의 data 배열을 읽습니다. `GET /api/errors/{errorId}/troubleshootings`로 해결 기록을 불러오고 각 항목은 `/troubleshootings/{id}`로 연결합니다.

`frontend/src/router/index.js`에서 pages로 생성하는 errors 항목의 PlaceholderView를 실제 목록 컴포넌트로 교체합니다. 상세·작성 경로는 ServiceLayout의 children에 추가해 requiresAuth와 기존 인증 초기화를 유지합니다. 중복된 /errors 라우트를 만들지 않습니다. 공통 CSS 변수, AppIcon, 사이드바를 재사용합니다. 현재 에러·AI 화면과 Dashboard 기능은 후속 개발 대상입니다.

## 4. 확인 순서

1. [SETUP](SETUP.md)의 dev 설정으로 백엔드를 실행하고 [Swagger UI](http://localhost:8080/swagger-ui/index.html)에서 Auth 로그인 후 Authorize에 data.accessToken만 입력합니다.
2. 로컬 개발 DB에 테스트 전용 에러를 등록합니다. Error Records에서 검색, 상세, 수정, 상태 변경을 확인하고 다른 테스트 계정에서 같은 ID에 404가 반환되는지 확인합니다.
3. AI Analysis에서 이력 GET을 확인합니다. 실제 분석 POST는 사용량 차감과 데이터 전송에 동의한 경우에만 실행합니다. 키가 없는 경우 POST는 502이며 다른 기능은 계속 동작합니다.
4. 원래 계정으로 트러블슈팅을 등록하고 연결을 확인합니다. 삭제 확인은 본인이 만든 폐기 가능한 테스트 데이터에만 수행합니다.
5. 외부 호출 없이 검증하려면 backend에서 `.\gradlew.bat clean build`를 실행합니다. 통합 테스트는 H2를 사용하고 GMS는 모의 클라이언트와 모의 HTTP 서버로 검증합니다.
