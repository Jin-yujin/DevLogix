# 🛠️ DevLogix 개발 환경 세팅 가이드

DevLogix 프로젝트의 로컬 개발 환경 구축을 위한 가이드입니다.

Windows 환경을 기준으로 작성되었습니다.

---

## 1. 필수 개발 환경

| 항목 | 버전 및 도구 |
|---|---|
| Java | JDK 17 |
| Spring Boot | 4.0.10 |
| MyBatis | 4.0.1 |
| MySQL | 8.4.x |
| Node.js | `^22.18.0` 또는 `>=24.12.0` (`frontend/package.json` 기준) |
| Frontend | Vue 3 + Vite |
| Backend IDE | IntelliJ IDEA |
| Frontend IDE | VS Code |
| DB 관리 도구 | DBeaver |
| 형상 관리 | Git |

### 설치 확인

터미널에서 다음 명령어를 실행합니다.

```bash
java -version
git --version
node -v
npm -v
```

### 설치 링크

- [JDK 17](https://www.oracle.com/java/technologies/downloads/#java17)
- [IntelliJ IDEA](https://www.jetbrains.com/idea/download/)
- [Visual Studio Code](https://code.visualstudio.com/)
- [MySQL](https://dev.mysql.com/downloads/)
- [DBeaver](https://dbeaver.io/download/)
- [Node.js](https://nodejs.org/)
- [Git](https://git-scm.com/downloads)

---

## 2. 프로젝트 Clone

터미널에서 프로젝트를 저장할 경로로 이동한 후 실행합니다.

```bash
git clone https://lab.ssafy.com/s16/a16/final_pjt/final_pjt_devlogix.git

cd final_pjt_devlogix

git switch develop
git pull origin develop
```

VS Code에서 프로젝트를 엽니다.

```bash
code .
```

기존 프로젝트를 Clone하므로 Spring Boot 및 Vue 프로젝트를 새로 생성하지 않습니다.

---

## 3. MySQL 및 데이터베이스 설정

### 3-1. MySQL 연결

DBeaver에서 MySQL 연결을 생성합니다.

| 항목 | 설정값 |
|---|---|
| Host | localhost |
| Port | 3306 |
| Username | root |
| Password | 본인의 MySQL root 비밀번호 |

### 3-2. 데이터베이스 및 테이블 생성

프로젝트의 다음 SQL 파일을 DBeaver에서 실행합니다.

```text
database/schema.sql
```

생성되는 데이터베이스 및 테이블은 다음과 같습니다.

```text
devlogix
├── users
├── error_records
├── error_details
├── ai_analyses
├── troubleshootings
└── image_attachments
```

신규 설치에서는 `schema.sql`이 모든 테이블을 생성합니다. 이미 `error_records`를 사용하는 DB는 이 스크립트만으로 기존 행이 다중 상세 테이블로 이전되지 않으므로 아래 별도 마이그레이션 절차를 따릅니다.

### 기존 DB 마이그레이션

이번 변경은 기존 `error_records.error_message`와 `code_snippet`을 삭제하지 않습니다. 먼저 로컬 MySQL을 백업하고 백엔드의 쓰기 요청을 중지한 뒤, DBeaver에서 다음 파일을 순서대로 실행합니다.

1. `database/migrations/V2__error_details.sql` — 테이블을 생성하고 기존 각 에러를 `sort_order = 0` 상세로 이전합니다. `CREATE TABLE IF NOT EXISTS`와 행 존재 확인을 사용하므로 재실행해도 중복 상세를 넣지 않습니다.
2. `database/migrations/V2__error_details_verify.sql` — 누락, 평면 필드와 첫 상세 불일치, orphan, 중복 및 전체 건수를 확인합니다. 누락·불일치·orphan·중복 조회 결과는 0행이어야 하고, `error_record_count`와 `first_detail_count`는 같아야 합니다.
3. 검증 결과가 모두 정상인 것을 확인한 뒤 백엔드를 실행합니다. 앱 시작 시 자동으로 마이그레이션되지는 않습니다.

마이그레이션은 스키마와 행을 추가하는 비파괴 변경이며 기존 평면 컬럼을 유지합니다. 오류가 나면 백엔드를 계속 사용하지 말고 백업과 검증 결과를 확인하세요. 이전 애플리케이션으로 되돌려야 한다면 새 버전에서 작성한 상세 데이터를 보존하기 위해 `error_details`를 DROP하지 않습니다. 이전 버전은 첫 상세와 동기화된 평면 필드만 읽을 수 있습니다. 새 버전 적용 후 쓰기 작업이 있었다면 이전 버전을 다시 쓰기 모드로 사용하기 전에 데이터 동기화 계획을 세우세요. 새 상세에만 입력된 데이터가 생긴 뒤 테이블을 삭제하면 해당 데이터가 유실됩니다. 실제 DB에는 이번 작업에서 마이그레이션을 실행하지 않았습니다.

### V3 사용자 경험 마이그레이션

V3는 `users.token_version`, 에러·트러블슈팅의 선택 메모 컬럼, DB BLOB 이미지 테이블을 추가합니다. 기존 회원과 기록을 삭제하거나 초기화하지 않습니다. 이미지 원본은 인증된 API로 제공되며 GMS에 자동 전송하지 않습니다.

1. 백엔드 쓰기 요청을 중지하고 MySQL 8.4 연결을 확인합니다. 프로젝트 루트에서 비밀번호를 명령줄에 넣지 않고 백업합니다.

   ```powershell
   mysqldump -u devlogix_user -p --single-transaction devlogix > devlogix_before_v3.sql
   ```

2. DBeaver에서 `database/migrations/V3__user_experience.sql` 전체를 **스크립트로 실행**합니다. V2가 먼저 적용되어 있어야 합니다. 이 파일은 `information_schema`로 컬럼을 확인하고, 이미지 테이블은 `CREATE TABLE IF NOT EXISTS`를 사용해 정상 완료 후 재실행할 수 있습니다. 기존 이미지 테이블이 있어도 구조를 자동 교정하지 않으므로 검증 결과가 다르면 재실행하지 말고 구조를 검토합니다.
3. `database/migrations/V3__user_experience_verify.sql`을 실행합니다. 컬럼 형식, 이미지 테이블·제약, 토큰 버전 및 기존 핵심 테이블 행 수를 확인합니다. 사용자·에러·상세·AI·트러블슈팅 수를 1단계 기준과 비교하고, 토큰/이미지 무결성 오류 수는 0이어야 합니다. 이미지 테이블은 신규이므로 이미지 수는 처음에는 0입니다.
4. 검증이 끝난 뒤 backend와 frontend를 실행합니다. 기존 JWT는 토큰 버전 0으로 호환되며, 비밀번호 변경 성공 시 버전 증가로 해당 계정의 기존 JWT가 서버에서 거부됩니다.

MySQL DDL은 문장별 자동 커밋될 수 있습니다. 실행 중 오류가 나면 앱을 재시작하거나 테이블을 임의 삭제하지 말고, 검증 SQL로 완료된 변경을 확인합니다. 이 마이그레이션은 안전한 재실행을 지원하지만, 부분 생성된 `image_attachments`의 잘못된 컬럼·제약을 자동 수정하지는 않습니다. 복구가 필요하면 먼저 백업과 적용 후 생성된 데이터를 보존할 방법을 확인한 뒤, 필요 시 별도 DB에 백업을 복원해 비교합니다. 적용 후 사용자가 만든 데이터가 있으면 무조건 백업 전체로 복원하지 마세요. 프로젝트에서는 실제 MySQL에 V3를 실행하지 않았습니다.

### 3-3. 프로젝트 전용 DB 계정 생성

root 계정으로 다음 SQL을 실행합니다.

```sql
CREATE USER 'devlogix_user'@'localhost'
IDENTIFIED BY '본인이_설정한_비밀번호';

GRANT SELECT, INSERT, UPDATE, DELETE
ON devlogix.*
TO 'devlogix_user'@'localhost';
```

이미 해당 계정이 존재한다면 중복 생성하지 않습니다.

DB 비밀번호는 각자 설정하며 Git에 업로드하지 않습니다.

---

## 4. 백엔드 실행

### 4-1. IntelliJ 프로젝트 열기

IntelliJ IDEA에서 프로젝트의 backend 폴더를 엽니다.

```text
DevLogix/backend
```

Gradle 동기화가 완료될 때까지 기다립니다.

### 4-2. JDK 설정

File → Project Structure에서 Project SDK를 Java 17로 설정합니다.

### 4-3. 데이터베이스 연결 설정

다음 파일에 DB 연결 설정이 작성되어 있습니다.

```text
backend/src/main/resources/application.yaml
```

```yaml
spring:
  application:
    name: devlogix

  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/devlogix?serverTimezone=Asia/Seoul&characterEncoding=UTF-8
    username: devlogix_user
    password: ${DB_PASSWORD}

mybatis:
  mapper-locations: classpath:/mapper/**/*.xml
  configuration:
    map-underscore-to-camel-case: true

server:
  port: 8080
```

### 4-4. 환경변수 설정

IntelliJ에서 Run → Edit Configurations로 이동합니다.

Application 실행 구성을 생성합니다.

| 항목 | 설정값 |
|---|---|
| Name | DevLogix Backend |
| JDK | Java 17 |
| Main Class | com.devlogix.BackendApplication |
| Environment Variables | 필수 2개와 필요한 선택 변수를 등록 |

실행 구성에 backend의 main 모듈을 선택합니다.

- `DB_PASSWORD`에는 3단계에서 설정한 로컬 MySQL 계정의 비밀번호를 입력합니다.
- `JWT_SECRET`에는 32바이트 이상의 난수를 표준 Base64로 인코딩한 값을 입력합니다.
- `SPRING_PROFILES_ACTIVE=dev`는 로컬 Swagger와 DB 확인 API가 필요할 때 설정합니다.
- AI 분석 시연을 위해 사용이 승인된 경우에만 `GMS_API_KEY`를 설정합니다. `GMS_MODEL`은 선택이며 기본값은 `gpt-4o-mini`입니다. 키가 없어도 AI 분석 생성 외의 기능은 사용할 수 있습니다.

로컬에서 API 문서와 연결 테스트를 사용할 경우 같은 실행 구성에 `SPRING_PROFILES_ACTIVE=dev`를 추가합니다. IntelliJ의 Active profiles 입력란을 사용한다면 `dev`를 지정합니다. 설정을 바꾼 후에는 백엔드를 재시작합니다.

Windows PowerShell에서 다음 명령을 실행하면 32바이트 서명 키가 생성되어 콘솔 출력 없이 클립보드에 복사됩니다.

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try {
    $rng.GetBytes($bytes)
    [Convert]::ToBase64String($bytes) | Set-Clipboard
} finally {
    $rng.Dispose()
}
```

IntelliJ의 JWT_SECRET 값에 붙여넣은 뒤 클립보드와 기록을 지웁니다. 같은 서버에서는 재시작해도 동일한 키를 사용합니다. 키를 바꾸면 기존 토큰이 무효화됩니다. DB_PASSWORD, JWT_SECRET, GMS_API_KEY는 백엔드 전용이며 공유 실행 구성, Git, 프론트엔드 VITE_ 변수에 넣지 않습니다.

### 4-5. 서버 실행

BackendApplication을 실행합니다.

정상 실행 시 콘솔에서 다음과 유사한 로그를 확인할 수 있습니다.

```text
Tomcat started on port 8080
Started BackendApplication
```

Backend URL:

```text
http://localhost:8080
```

---

## 5. 프론트엔드 실행

VS Code 터미널에서 다음 명령어를 실행합니다.

```bash
cd frontend
npm ci
npm run dev
```

Frontend URL:

```text
http://localhost:5173
```

브라우저에서 해당 주소에 접속합니다.

Axios, Pinia, Vue Router 등 프로젝트 의존성은 package.json 및 package-lock.json을 기반으로 설치됩니다.

---

## 6. 서버 및 DB 연결 테스트

백엔드와 프론트엔드를 모두 실행합니다.

`dev` 프로필에서 브라우저로 `http://localhost:5173/api/test`를 열어 Vite의 /api 프록시와 DB 연결을 확인합니다. Vite가 다른 포트를 표시했다면 해당 포트를 사용합니다.

정상 응답 예시:

```text
DB Connection Success! Users: 0
```

회원 수는 로컬 데이터베이스 상태에 따라 달라질 수 있습니다.

### 6-1. 회원 인증 확인

프론트엔드에서 `/signup`으로 이동해 테스트 계정을 만들고 `/login`에서 로그인합니다. 대시보드의 닉네임과 새로고침 후 로그인 유지를 확인합니다. 로그아웃 후 `/favorites`에 직접 접근하면 로그인 화면이 표시됩니다.

직접 호출할 때는 백엔드 주소 `http://localhost:8080`에 아래 경로를 붙입니다. POST 요청은 `Content-Type: application/json`을 사용합니다.

| 요청 | 입력 | 성공 응답 |
|---|---|---|
| POST /api/auth/signup | JSON 문자열 필드 email, nickname, password | 201, 가입 완료 |
| POST /api/auth/login | JSON 문자열 필드 email, password | 200, data.accessToken |
| GET /api/users/me | Authorization 헤더에 `Bearer <발급받은 accessToken>` | 200, data.id, data.email, data.nickname |

이메일은 100자, 닉네임은 50자, 비밀번호는 UTF-8 기준 72바이트까지 입력합니다. 비밀번호 확인은 화면에서만 검사합니다. 중복 이메일은 409, 잘못된 로그인 정보와 만료된 토큰은 401입니다. 공통 응답의 success와 message를 확인합니다.

현재 브라우저는 Access Token만 localStorage에 보관합니다. 로그아웃하면 저장된 토큰과 메모리의 사용자 정보를 지웁니다. 로그아웃 자체는 JWT를 서버에서 폐기하지 않으며 만료 전까지 다른 복사본은 유효합니다. 비밀번호를 변경하면 DB 토큰 버전이 증가하고 해당 계정의 변경 전 JWT는 서버에서 거부됩니다. 토큰 자동 갱신은 없으며 만료되거나 비밀번호 변경 후 다시 로그인합니다. 요청 헤더, 비밀번호와 토큰이 포함된 화면이나 로그를 공유하지 않습니다.

`PUT /api/users/me`는 JWT 사용자 자신의 닉네임만 변경하며, 이메일은 로그인 식별자로 읽기 전용입니다. `POST /api/users/me/password`는 현재 비밀번호, 새 비밀번호 및 확인값을 받습니다. 새 비밀번호는 UTF-8 72바이트 이하이고 현재 비밀번호와 달라야 합니다. 성공하면 모든 기존 토큰이 거부되므로 새 비밀번호로 로그인합니다.

### 이미지·메모·내보내기

- 이미지는 JPEG, PNG, WebP만 가능하며 서버에서 확장자와 파일 시그니처를 함께 검사합니다. 한 장은 최대 5MB, 기록당 최대 5장입니다. 데이터는 `image_attachments.image_data` BLOB에 저장되어 DB 백업에 포함됩니다.
- 에러 및 트러블슈팅의 기타 메모는 선택 항목이며 5,000자까지입니다.
- 상세 화면의 Markdown 내보내기는 첨부 이미지가 없으면 `.md`, 있으면 Markdown과 이미지 파일을 포함한 `.zip`을 다운로드합니다. ZIP의 이미지 링크는 상대 경로입니다.
- PDF 버튼은 전용 보고서 인쇄 화면을 엽니다. 브라우저 인쇄 대화상자에서 **PDF로 저장**을 선택하는 방식이며 서버가 PDF 파일을 직접 생성·다운로드하지 않습니다.

### 6-2. 테스트 및 정적 검사

백엔드 통합 테스트는 H2를 사용하고 GMS 요청은 Mock 처리하므로 실제 MySQL 기록이나 GMS 사용량을 변경하지 않습니다.

```powershell
# backend 디렉터리
.\gradlew.bat clean build

# frontend 디렉터리
npm run build
npm run lint:check
node --test tests\*.test.js
```

`npm run lint`도 검사 전용입니다. 자동 수정은 명시적으로 `npm run lint:fix`를 실행할 때만 수행됩니다.

---

### Swagger UI

springdoc이 실제 Spring MVC 컨트롤러에서 OpenAPI 문서를 생성합니다. Swagger UI는 이 문서를 읽어 요청 형식, 예시와 오류 응답을 표시합니다. 프론트엔드를 실행하지 않아도 백엔드에서 직접 사용할 수 있습니다.

| 프로필 | Swagger UI 및 OpenAPI JSON | /api/test 및 하위 경로 |
|---|---|---|
| 미지정 | 비활성 | 비활성 |
| dev | 공개 | GET 공개 |
| test | 비활성 | GET 공개 |
| prod (dev와 동시 지정한 경우 포함) | 비활성 | 비활성 |

운영에서는 `SPRING_PROFILES_ACTIVE=prod`를 지정하고 springdoc 활성화 속성을 별도로 덮어쓰지 않습니다. 등록되지 않은 경로도 Spring Security가 먼저 처리하므로 무인증 요청은 401, 유효한 JWT를 사용한 요청은 404가 될 수 있습니다.

#### 개발 서버에서 호출하기

1. 4장의 백엔드 설정에 `SPRING_PROFILES_ACTIVE=dev`를 추가하고 실행합니다. PowerShell에서 실행할 경우 두 필수 환경변수를 설정한 세션에서 backend 폴더로 이동해 `$env:SPRING_PROFILES_ACTIVE = 'dev'`를 설정하고 `.\gradlew.bat bootRun`을 실행합니다.
2. [Swagger UI](http://localhost:8080/swagger-ui/index.html)와 [OpenAPI JSON](http://localhost:8080/v3/api-docs)을 엽니다. 서버 주소가 다르면 같은 경로를 해당 백엔드 주소에 붙입니다.
3. **Auth → POST /api/auth/signup → Try it out**에서 email, password, nickname을 테스트 계정 정보로 교체하고 **Execute**를 누릅니다. 개발 DB에 실제로 등록되며 성공은 201, 중복 이메일은 409입니다.
4. **POST /api/auth/login**에 동일한 email과 password를 입력합니다. 200 응답의 `data.accessToken` 문자열만 복사합니다. 비밀번호나 토큰이 보이는 화면을 공유하지 않습니다.
5. 상단 **Authorize → bearerAuth**에 따옴표와 `Bearer ` 접두사 없이 토큰만 붙여넣고 **Authorize → Close**를 누릅니다. JWT_SECRET은 입력하지 않습니다.
6. **User → GET /api/users/me**와 **Troubleshooting → GET /api/troubleshootings**를 실행합니다. 본인 에러 ID가 있으면 에러별 조회도 확인합니다. 등록·수정·삭제는 개발 DB를 변경하므로 테스트 전용 데이터만 사용합니다.
7. **Authorize → Logout** 후 내 정보 조회가 401인지 확인합니다. 토큰은 발급 후 1시간 동안 유효하며 만료되거나 UI를 새로고침하면 다시 인증합니다. UI에서 로그아웃해도 발급된 토큰 자체가 폐기되지는 않습니다.

#### 팀원 API 문서화 규칙

- 실제 구현된 `/api/**` 컨트롤러에 기능별 `@Tag`를 붙입니다. 메서드에는 `@Operation`으로 요약, 동작 설명 및 프로젝트에서 고유한 operationId를 지정합니다.
- 보호 경로는 `@SecurityRequirement(name = "bearerAuth")`를 붙이고 서버에서 주입하는 JWT는 `@Parameter(hidden = true)`로 숨깁니다. 문서에 붙이는 어노테이션은 실제 접근 권한을 제어하지 않으므로 SecurityConfig와 일치하는지 확인합니다.
- 경로 및 쿼리 매개변수는 `@Parameter`, DTO는 `@Schema`에 의미와 예시, 필수 여부, 길이를 기재합니다. 바이트 제한은 설명에 단위를 쓰고 검증용 getter는 `@Schema(hidden = true)`로 제외합니다.
- 성공 응답에 Swagger의 `@io.swagger.v3.oas.annotations.responses.ApiResponse`와 `useReturnTypeSchema = true`를 사용해 기존 공통 응답의 제네릭 타입을 유지합니다. OpenApiConfig의 successExamples에 민감정보가 없는 응답 예시를 추가합니다.
- 실제 발생하는 오류만 `ref = "#/components/responses/INVALID_INPUT"`처럼 참조합니다. 새 오류는 OpenApiConfig에 해당 ErrorCode로 등록합니다. 현재 소유권 불일치는 404이며 별도 권한 검사가 도입되는 경우에만 403을 추가합니다.
- OpenApiTests에 경로, 메서드, 상태 코드, 인증 여부를 추가하고 경로 개수도 갱신합니다. backend에서 `.\gradlew.bat clean build`로 개발 및 운영 프로필 테스트를 함께 실행합니다.

---

## 7. Git 협업 규칙

### 브랜치 구성

| 브랜치 | 용도 |
|---|---|
| main | 최종 제출 및 배포 |
| develop | 개발 코드 통합 |
| feat/* | 기능별 개발 |
| chore/* | 공통 설정 및 환경 구축 |
| fix/* | 버그 수정 |

### 기능 개발 시작

```bash
git switch develop
git pull origin develop
git switch -c feat/기능명
```

### 개발 완료

```bash
git status
git add .
git commit -m "feat: 기능 구현"
git push -u origin feat/기능명
```

GitLab에서 Merge Request를 생성합니다.

- Source Branch: feat/기능명
- Target Branch: develop

코드 리뷰 이후 develop 브랜치에 병합합니다.

### 최신 개발 코드 반영

```bash
git switch develop
git pull origin develop
```

---

## 8. 개발 시 주의사항

- DB 비밀번호, JWT Secret, AI API Key 커밋 금지
- node_modules, build, .gradle, .idea 업로드 금지
- 사용자별 데이터 접근 권한 검증 필수
- DB 스키마 변경 시 팀원과 사전 협의
- 공통 설정 파일 변경 시 팀원에게 공유
- 기능별 브랜치에서 개발
- GitLab을 협업 기준 저장소로 사용
- GitHub는 포트폴리오용으로 동기화

---

## 9. 자주 발생하는 오류

| 오류 | 확인 사항 |
|---|---|
| Access denied for user | DB 계정 및 비밀번호 확인 |
| Communications link failure | MySQL 실행 여부 확인 |
| Unknown database | schema.sql 실행 여부 확인 |
| Port 8080 already in use | 기존 백엔드 서버 종료 |
| npm 명령어 인식 불가 | Node.js 설치 및 터미널 재실행 |
| 프론트엔드 API 연결 실패 | 백엔드 실행 여부 및 Vite Proxy 확인 |
| Gradle 빌드 실패 | JDK 버전 및 Gradle 동기화 확인 |

---
