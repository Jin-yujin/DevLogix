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
| Node.js | 26.x (초기 개발 환경 기준) |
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
├── ai_analyses
└── troubleshootings
```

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
| Environment Variables | DB_PASSWORD=본인의 DB 비밀번호 |

실행 구성에 backend의 main 모듈을 선택합니다.

비밀번호가 포함된 실행 구성은 Git에 공유하지 않습니다.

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

초기 프로젝트에서는 프론트엔드의 서버 연결 테스트 버튼을 클릭하여 연결 상태를 확인할 수 있습니다.

정상 응답 예시:

```text
DB Connection Success! Users: 0
```

회원 수는 로컬 데이터베이스 상태에 따라 달라질 수 있습니다.

해당 테스트 화면과 API는 초기 개발 환경 확인용이며 실제 서비스 기능 구현 이후 제거될 예정입니다.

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