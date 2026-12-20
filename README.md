# 💻 DevLogix

### Don't just fix it. Understand it.

**AI 기반 개발자 트러블슈팅 분석 및 지식 관리 서비스**

![Java](https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.0.10-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![MyBatis](https://img.shields.io/badge/MyBatis-4.0.1-000000?style=for-the-badge)
![Vue.js](https://img.shields.io/badge/Vue.js-3-4FC08D?style=for-the-badge&logo=vuedotjs&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1?style=for-the-badge&logo=mysql&logoColor=white)

---

## 📌 프로젝트 소개

DevLogix는 개발 과정에서 발생하는 에러를 AI로 분석하고, 실제 해결 과정과 기술적 개선 근거를 체계적으로 기록할 수 있는 개발자 지식 관리 서비스입니다.

단순히 에러를 해결하는 것을 넘어, 문제의 원인과 코드 개선 이유를 이해하고 기록함으로써 개발자의 기술적 성장과 경험 축적을 지원합니다.

---

## 🎯 기획 배경

개발자는 다양한 에러를 해결하며 성장하지만, 해결 과정에서 얻은 기술적 경험을 체계적으로 관리하기 어렵습니다.

- 에러를 해결한 후 원인과 해결 방법을 잊어버리는 문제
- AI가 제안한 코드를 충분히 이해하지 않고 사용하는 문제
- 코드 개선 전후와 기술적 선택 근거를 기록하기 어려운 문제
- 트러블슈팅 경험이 분산되어 포트폴리오에 활용하기 어려운 문제
- 자신의 개발 과정과 에러 해결 패턴을 파악하기 어려운 문제

DevLogix는 AI 분석, WHY 중심의 트러블슈팅 기록, 데이터 시각화를 통해 이러한 문제를 해결하고자 합니다.

---

## ✨ 핵심 기능

### 1. 에러 기록 관리

- 에러 메시지 및 관련 코드 등록
- 에러 기록 조회, 수정, 삭제
- 프로그래밍 언어 및 프레임워크 분류
- 에러 검색 및 필터링
- 해결 여부 관리

### 2. AI 에러 분석

- AI 기반 에러 발생 원인 분석
- 에러에 대한 상세 설명
- 해결 방법 및 개선 코드 제안
- AI 분석 결과 구조화 및 저장
- 재분석 및 분석 이력 관리

### 3. WHY 중심 트러블슈팅 관리

- 트러블슈팅 등록, 조회, 수정, 삭제
- 개선 전후 코드 기록 및 비교
- 실제 에러 해결 과정 기록
- WHY: 기술적 개선 근거 기록
- EFFECT: 코드 개선 효과 기록
- 에러와 트러블슈팅 간 연관관계 관리

### 4. 즐겨찾기 및 스크랩

- 주요 트러블슈팅 즐겨찾기 등록 및 해제
- 즐겨찾기 목록 조회
- 포트폴리오에 활용할 개발 경험 관리

### 5. 대시보드 및 데이터 분석

- 전체 에러 및 트러블슈팅 기록 수
- 에러 해결률
- 프로그래밍 언어별 에러 발생 빈도
- 기간별 에러 발생 추이
- 개발 기록 데이터 시각화

---

## 🔄 서비스 이용 흐름

```mermaid
flowchart TD
    A[회원가입 및 로그인] --> B[에러 및 코드 등록]
    B --> C[AI 에러 분석]
    C --> D[원인 및 해결 방법 확인]
    D --> E[실제 코드 개선]
    E --> F[트러블슈팅 기록]
    F --> G[개선 전후 코드 비교]
    G --> H[WHY 및 개선 효과 기록]
    H --> I[즐겨찾기 및 지식 축적]
    I --> J[대시보드 및 통계]
```

---

## 🛠️ 기술 스택

| 구분 | 기술 |
|---|---|
| Backend | Java 17, Spring Boot 4.0.10 |
| Database Access | MyBatis 4.0.1, JDBC |
| Security | Spring Security, JWT, BCrypt |
| Frontend | Vue.js 3, JavaScript |
| State Management | Pinia |
| Routing | Vue Router |
| HTTP Client | Axios |
| Build Tool | Gradle, Vite |
| Database | MySQL 8.4 |
| AI | LLM API |
| API Documentation | Swagger / OpenAPI |
| Version Control | Git, GitLab, GitHub |
| Development Tools | IntelliJ IDEA, VS Code, DBeaver |

※ JWT와 Swagger는 구현되어 있으며 AI API 등 일부 기능은 구현 예정입니다.

---

## 🏗️ 시스템 아키텍처

```mermaid
flowchart LR
    U[User] --> F[Vue.js]
    F <-->|REST API / Axios| B[Spring Boot]
    B --> S[Spring Security / JWT]
    B <-->|MyBatis / JDBC| DB[(MySQL)]
    B <-->|AI Request / Response| AI[LLM API]
```

### Backend Architecture

```mermaid
flowchart TD
    A[Client] --> B[Controller]
    B --> C[Service]
    C --> D[Mapper]
    D --> E[(MySQL)]
    C <--> F[AI API]
```

---

## 📋 기능명세서

### 회원 관리 및 인증

| 기능 ID | 기능명 | 상세 설명 | 담당자 |
|---|---|---|---|
| USR-01 | 회원가입 | 이메일, 비밀번호, 닉네임을 통한 회원가입 | - |
| USR-02 | 로그인 | 사용자 인증 및 JWT 발급 | - |
| USR-03 | 로그아웃 | 로그인 상태 및 인증 정보 제거 | - |
| USR-04 | 회원 정보 조회 | 현재 로그인한 사용자 정보 조회 | - |

### 에러 기록 관리

| 기능 ID | 기능명 | 상세 설명 | 담당자 |
|---|---|---|---|
| ERR-01 | 에러 등록 | 제목, 언어, 프레임워크, 에러 메시지, 코드 등록 | |
| ERR-02 | 에러 목록 조회 | 사용자별 에러 기록 목록 조회 | - |
| ERR-03 | 에러 상세 조회 | 에러 상세 정보 조회 | - |
| ERR-04 | 에러 수정 | 기존 에러 기록 수정 | - |
| ERR-05 | 에러 삭제 | 에러 기록 삭제 | - |
| ERR-06 | 에러 검색 | 제목 및 에러 메시지 기반 검색 | - |
| ERR-07 | 언어별 필터링 | 프로그래밍 언어별 기록 필터링 | - |
| ERR-08 | 해결 상태 관리 | 해결 및 미해결 상태 변경 | - |

### AI 에러 분석

| 기능 ID | 기능명 | 상세 설명 | 담당자 |
|---|---|---|---|
| AI-01 | 에러 원인 분석 | AI 기반 에러 발생 원인 분석 | - |
| AI-02 | 에러 상세 설명 | 에러의 기술적 원리 및 발생 배경 설명 | - |
| AI-03 | 해결 방법 제안 | 에러 해결을 위한 방법 제안 | - |
| AI-04 | 개선 코드 제안 | AI 기반 개선 코드 생성 | - |
| AI-05 | 재분석 및 이력 관리 | AI 재분석 및 기존 분석 결과 조회 | - |

### 트러블슈팅 관리

| 기능 ID | 기능명 | 상세 설명 | 담당자 |
|---|---|---|---|
| TS-01 | 트러블슈팅 등록 | 에러에 대한 실제 해결 경험 등록 | - |
| TS-02 | 트러블슈팅 조회 | 목록 및 상세 정보 조회 | - |
| TS-03 | 트러블슈팅 수정 | 기존 트러블슈팅 기록 수정 | - |
| TS-04 | 트러블슈팅 삭제 | 트러블슈팅 기록 삭제 | - |
| TS-05 | 개선 전 코드 기록 | 문제 해결 이전 코드 저장 | - |
| TS-06 | 개선 후 코드 기록 | 실제 개선한 코드 저장 | - |
| TS-07 | WHY 기록 | 기술적 선택 및 코드 개선 근거 기록 | - |
| TS-08 | 개선 효과 기록 | 코드 개선으로 얻은 효과 기록 | - |
| TS-09 | 해결 과정 기록 | 문제 해결 과정 및 시행착오 기록 | - |

### 즐겨찾기 및 스크랩

| 기능 ID | 기능명 | 상세 설명 | 담당자 |
|---|---|---|---|
| BM-01 | 즐겨찾기 등록 | 주요 트러블슈팅 즐겨찾기 등록 | - |
| BM-02 | 즐겨찾기 해제 | 기존 즐겨찾기 해제 | - |
| BM-03 | 즐겨찾기 조회 | 사용자별 즐겨찾기 목록 조회 | - |

### 대시보드 및 통계

| 기능 ID | 기능명 | 상세 설명 | 담당자 |
|---|---|---|---|
| DASH-01 | 전체 기록 통계 | 전체 에러 및 트러블슈팅 수 조회 | - |
| DASH-02 | 에러 해결률 | 해결 및 미해결 에러 비율 분석 | - |
| DASH-03 | 언어별 통계 | 프로그래밍 언어별 에러 발생 빈도 | - |
| DASH-04 | 기간별 통계 | 기간별 에러 발생 추이 분석 | - |
| DASH-05 | 즐겨찾기 통계 | 즐겨찾기 등록 건수 조회 | - |

---

## 🗄️ ERD

```mermaid
erDiagram
    USERS ||--o{ ERROR_RECORDS : creates
    ERROR_RECORDS ||--o{ AI_ANALYSES : contains
    ERROR_RECORDS ||--o{ TROUBLESHOOTINGS : contains

    USERS {
        BIGINT id PK
        VARCHAR email UK
        VARCHAR password
        VARCHAR nickname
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
        VARCHAR status
        DATETIME created_at
        DATETIME updated_at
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
        BOOLEAN is_favorite
        DATETIME created_at
        DATETIME updated_at
    }
```

### 테이블 설명

| 테이블 | 설명 |
|---|---|
| USERS | 회원 및 인증 정보 |
| ERROR_RECORDS | 사용자가 등록한 에러 기록 |
| AI_ANALYSES | AI 분석 결과 및 분석 이력 |
| TROUBLESHOOTINGS | 실제 해결 과정, 개선 코드, WHY 및 즐겨찾기 정보 |

### 데이터 설계 원칙

- 사용자와 에러 기록은 1:N 관계로 구성합니다.
- 하나의 에러에 여러 AI 분석 결과를 저장할 수 있습니다.
- 하나의 에러에 여러 트러블슈팅을 기록할 수 있습니다.
- AI 제안 코드와 사용자가 실제로 개선한 코드를 분리합니다.
- WHY는 트러블슈팅의 핵심 데이터로 관리합니다.
- 에러 해결 상태는 사용자가 직접 관리합니다.
- 모든 사용자 데이터는 소유권 검증을 통해 접근을 제한합니다.

---

## 🔗 REST API 명세

### Swagger UI와 OpenAPI

Swagger UI는 실행 중인 컨트롤러의 요청 형식과 응답 예시를 보여 주고 API를 직접 호출합니다. 아래 계획표 중 아직 구현되지 않은 API와 초기 연결 테스트 경로는 Swagger에 표시하지 않습니다.

- Java 17과 Spring Boot 4.0.x에 맞춰 springdoc-openapi-starter-webmvc-ui 3.0.3을 사용합니다. [공식 호환표](https://springdoc.org/#what-is-the-compatibility-matrix-of-springdoc-openapi-with-spring-boot)
- 개발 시 백엔드에 `SPRING_PROFILES_ACTIVE=dev`를 설정하고 재시작합니다. 로컬 기본 포트 기준 [Swagger UI](http://localhost:8080/swagger-ui/index.html)와 [OpenAPI JSON](http://localhost:8080/v3/api-docs)을 사용할 수 있습니다.
- 기본 프로필과 `prod`에서는 문서와 초기 테스트 API를 비활성화합니다. 운영에서는 `SPRING_PROFILES_ACTIVE=prod`를 사용하고 개발용 설정을 공유하지 않습니다.
- 개발 DB에서 Auth의 회원가입과 로그인을 순서대로 **Try it out → Execute**로 호출합니다. 로그인 결과의 `data.accessToken`만 **Authorize → bearerAuth**에 입력합니다. `Bearer ` 접두사는 자동으로 추가됩니다.
- User의 `GET /api/users/me`와 Troubleshooting의 `GET /api/troubleshootings`를 호출합니다. 쓰기 요청은 실제 연결된 DB를 변경합니다.
- 팀원은 컨트롤러에 `@Tag`, 메서드에 `@Operation`과 실제 응답 코드, 보호 API에 `@SecurityRequirement(name = "bearerAuth")`를 적용합니다. DTO의 `@Schema`는 실제 검증 제약과 일치시킵니다. [설정과 문서화 규칙](docs/SETUP.md#swagger-ui)

### Authentication & User

| Method | Endpoint | 설명 |
|---|---|---|
| POST | /api/auth/signup | 회원가입 |
| POST | /api/auth/login | 로그인 |
| GET | /api/users/me | 로그인 사용자 정보 조회 |

### Error Records

| Method | Endpoint | 설명 |
|---|---|---|
| POST | /api/errors | 에러 등록 |
| GET | /api/errors | 에러 목록 조회, 검색 및 필터링 |
| GET | /api/errors/{id} | 에러 상세 조회 |
| PUT | /api/errors/{id} | 에러 수정 |
| DELETE | /api/errors/{id} | 에러 삭제 |
| PATCH | /api/errors/{id}/status | 해결 상태 변경 |

### AI Analysis

| Method | Endpoint | 설명 |
|---|---|---|
| POST | /api/errors/{id}/analyze | AI 분석 및 재분석 |
| GET | /api/errors/{id}/analyses | AI 분석 이력 조회 |

### Troubleshooting

모든 트러블슈팅 및 즐겨찾기 요청에 `Authorization: Bearer <accessToken>`이 필요합니다.
에러 하위 경로의 `{id}`는 에러 ID이고, 나머지 경로의 `{id}`는 트러블슈팅 ID입니다.

| Method | Endpoint | 설명 |
|---|---|---|
| POST | /api/errors/{id}/troubleshootings | 트러블슈팅 등록 |
| GET | /api/errors/{id}/troubleshootings | 에러별 트러블슈팅 조회 |
| GET | /api/troubleshootings | 전체 트러블슈팅 목록 조회 |
| GET | /api/troubleshootings/{id} | 트러블슈팅 상세 조회 |
| PUT | /api/troubleshootings/{id} | 트러블슈팅 수정 |
| DELETE | /api/troubleshootings/{id} | 트러블슈팅 삭제 |

### Favorites

| Method | Endpoint | 설명 |
|---|---|---|
| PATCH | /api/troubleshootings/{id}/favorite | 즐겨찾기 상태 변경 |
| GET | /api/troubleshootings/favorites | 즐겨찾기 목록 조회 |

#### 트러블슈팅 요청과 응답

`POST /api/errors/17/troubleshootings`와 `PUT /api/troubleshootings/42`는 같은 JSON 형식을 사용합니다.
제목과 WHY는 공백만 입력할 수 없습니다. 제목은 최대 200자, 나머지는 항목별 UTF-8 65,535바이트입니다.
수정은 전체 교체 방식으로 생략된 선택 항목은 NULL이 됩니다. 소유자, 연결 에러, 작성일과 즐겨찾기는 일반 수정으로 변경할 수 없습니다.

```json
{
  "title": "빈 결과에서 발생한 오류 해결",
  "resolutionNote": "검색 결과가 비어 있는 경우를 재현했다.",
  "originalCode": "const name = rows[0].name",
  "improvedCode": "const name = rows[0]?.name ?? ''",
  "improvementReason": "결과가 없을 때에도 화면을 정상적으로 표시해야 한다.",
  "improvementEffect": "검색 결과가 없으면 빈 이름을 표시한다."
}
```

등록 시 201, 그 외 성공 시 200입니다. 등록, 상세, 수정, 즐겨찾기 변경은 아래와 같은 상세 객체를 반환합니다.

```json
{
  "success": true,
  "message": "트러블슈팅 등록 성공",
  "data": {
    "id": 42, "errorRecordId": 17, "errorTitle": "검색 결과 렌더링 오류",
    "language": "JavaScript", "framework": "Vue",
    "title": "빈 결과에서 발생한 오류 해결",
    "resolutionNote": "검색 결과가 비어 있는 경우를 재현했다.",
    "originalCode": "const name = rows[0].name",
    "improvedCode": "const name = rows[0]?.name ?? ''",
    "improvementReason": "결과가 없을 때에도 화면을 정상적으로 표시해야 한다.",
    "improvementEffect": "검색 결과가 없으면 빈 이름을 표시한다.",
    "isFavorite": false,
    "createdAt": "2026-12-21T12:00:00", "updatedAt": "2026-12-21T12:00:00"
  }
}
```

- 목록 3종은 `data`에 최신 작성순 배열을 반환합니다. WHY는 앞 180자만 제공하고 해결 과정, 코드 및 개선 효과는 상세에서 조회합니다. 화면 검색은 제목, 에러 제목, 언어, 프레임워크, WHY 미리보기를 대상으로 합니다.
- `PATCH /api/troubleshootings/42/favorite`에 등록은 `{"isFavorite":true}`, 해제는 `{"isFavorite":false}`를 보냅니다. 같은 요청을 반복해도 상태가 뒤집히지 않습니다.
- 삭제 성공 시 `data`는 null입니다. 등록·삭제는 연결된 에러의 상태를 바꾸지 않습니다. 개선 후 코드는 개발자가 실제 적용한 코드이며 AI 제안과 별도로 관리합니다.
- 잘못된 ID·입력값은 400, 인증 누락·만료는 401입니다. 타인의 기록과 없는 기록은 모두 404로 처리합니다. 예를 들어 상세 조회 실패 시 `{"success":false,"message":"트러블슈팅 기록을 찾을 수 없습니다.","data":null}`을 반환합니다.

#### 에러 기록 화면 연동

에러 상세 화면에서는 아래처럼 작성 화면으로 이동하거나 해당 에러의 기록을 조회할 수 있습니다.

```js
import { recordsForError } from '@/api/troubleshooting'

const records = await recordsForError(errorId) // GET /api/errors/{errorId}/troubleshootings
// 작성 버튼 클릭 시 실행
router.push({ path: '/troubleshootings/new', query: { errorId } })
```

에러 ID를 전달하면 에러별 목록으로 소유권을 확인하고 해당 에러로 연결을 고정합니다. 첫 기록이면 에러 번호를 표시합니다.
사이드바에서 직접 작성할 때는 팀원 API `GET /api/errors`가 로그인 회원의 에러를 `data: [{ id, title }]` 또는 `data.content` 배열로 반환해야 합니다. 페이지를 나누는 경우 현재는 반환된 페이지만 표시하므로 추가 조회 규약을 협의해야 합니다.
현재 브랜치에는 에러 CRUD와 에러 상세 화면이 없어 목록 API가 없으면 연동 안내를 표시합니다. 에러 상세의 버튼·목록 연결, AI 분석, 대시보드 통계는 팀원 작업 범위입니다.
코드 비교는 반대편에 없는 줄을 강조하며 줄 이동이나 반복 횟수 차이는 계산하지 않습니다.

### Dashboard

| Method | Endpoint | 설명 |
|---|---|---|
| GET | /api/dashboard | 대시보드 및 통계 데이터 조회 |

※ 세부 요청 및 응답 형식은 개발 과정에서 확정합니다.

---

## 🖥️ 화면설계

| 화면 ID | 화면명 | 주요 기능 |
|---|---|---|
| SCR-01 | 로그인 | 이메일 및 비밀번호 로그인 |
| SCR-02 | 회원가입 | 회원 정보 입력 및 가입 |
| SCR-03 | 대시보드 | 전체 기록, 해결률, 통계 차트 |
| SCR-04 | 에러 목록 | 검색, 필터링, 해결 상태 확인 |
| SCR-05 | 에러 등록 및 상세 | 에러 등록, 수정, AI 분석 |
| SCR-06 | 트러블슈팅 작성 및 수정 | 개선 코드, WHY, 해결 과정 입력 |
| SCR-07 | 트러블슈팅 상세 | 코드 비교, 개선 근거, 즐겨찾기 |
| SCR-08 | 즐겨찾기 | 즐겨찾기 목록 및 상세 이동 |
| SCR-09 | 전체 트러블슈팅 목록 | 누적 트러블슈팅 기록 조회 |
| COMMON | 공통 레이아웃 | 헤더, 사이드바, 페이지 이동 |

### Design System

| 항목 | 색상 |
|---|---|
| Background | #111827 |
| Surface | #1F2937 |
| Primary | #8B5CF6 |
| Success | #10B981 |
| Error | #EF4444 |
| Text | #F9FAFB |

개발자 친화적인 다크 테마를 기반으로 코드 가독성과 정보 전달에 집중한 UI를 구성합니다.

---

## 👥 역할 분담 (Roles & Responsibilities)

본 프로젝트는 프론트엔드와 백엔드를 분리하는 방식이 아닌, 기능 단위의 역할 분담을 통해 각 담당자가 설계부터 구현 및 테스트까지 전반적인 개발 과정에 참여합니다.

| 구분 | 팀원 jabinlee | 팀원 Jin-yujin|
|---|---|---|
| 담당 분야 | Data Analytics & AI | Full Stack Development |
| 에러 기록 CRUD | O | |
| 에러 검색 및 필터링 | O | |
| AI API 연동 및 프롬프트 설계 | O | |
| AI 응답 데이터 구조화 | O | |
| 데이터 집계 및 통계 분석 | O | |
| 대시보드 및 데이터 시각화 | O | |
| 회원 관리 및 JWT 인증 | | O |
| 트러블슈팅 CRUD | | O |
| 개선 전후 코드 및 WHY 기록 | | O |
| 즐겨찾기 및 스크랩 | | O |
| 공통 UI 및 서비스 환경 구축 | | O |
| 서비스 배포 | | O |

---

## 📂 프로젝트 구조

```text
DevLogix/
├── backend/                  # Spring Boot
│   ├── src/
│   ├── gradle/
│   ├── build.gradle
│   └── settings.gradle
├── frontend/                 # Vue.js
│   ├── src/
│   ├── public/
│   ├── package.json
│   └── vite.config.js
├── database/
│   └── schema.sql
├── docs/
│   └── SETUP.md
├── .gitignore
└── README.md
```

---

## 🌱 Git Branch Strategy

| 브랜치 | 설명 |
|---|---|
| main | 최종 제출 및 배포 |
| develop | 개발 코드 통합 |
| chore/common | 공통 프로젝트 설정 |
| feat/auth | 회원 관리 및 인증 |
| feat/error | 에러 기록 관리 |
| feat/ai | AI 에러 분석 |
| feat/troubleshooting | 트러블슈팅 관리 |
| feat/favorite | 즐겨찾기 |
| feat/dashboard | 대시보드 및 통계 |
| feat/layout | 공통 UI |

### 협업 규칙

- GitLab을 협업 기준 저장소로 사용합니다.
- 기능별 브랜치에서 개발합니다.
- Merge Request를 통해 develop 브랜치에 병합합니다.
- 새로운 기능 개발 전 최신 develop을 가져옵니다.
- 통합 테스트 완료 후 main 브랜치에 병합합니다.
- GitHub는 포트폴리오용 저장소로 동기화합니다.
- 비밀번호, API Key 등 민감정보는 커밋하지 않습니다.

---

## 🚀 Getting Started

### 개발 환경

- Java 17
- MySQL 8.4
- Node.js
- Git

상세 개발 환경 설정은 [SETUP.md](docs/SETUP.md)를 참고해 주세요.

### Backend

```bash
cd backend
```

IntelliJ IDEA에서 Gradle 프로젝트를 열고 DB_PASSWORD, JWT_SECRET 환경변수를 설정한 뒤 BackendApplication을 실행합니다. 로컬 Swagger와 연결 테스트에는 dev 프로필을 사용합니다.

```text
http://localhost:8080
```

### Frontend

```bash
cd frontend
npm install
npm run dev
```

```text
http://localhost:5173
```

---
