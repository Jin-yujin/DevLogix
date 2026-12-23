# DevLogix — Development Instructions

## 1. 프로젝트 소개

- 프로젝트명: DevLogix
- 목적: AI 기반 개발자 에러 분석 및 트러블슈팅 지식 관리 서비스
- 개발 인원: 2명
- SSAFY 최종 프로젝트
- 제출 마감일: 2026년 12월 22일

## 2. 기술 스택

### Backend
- Java 17
- Spring Boot 4.0.10
- Spring Security
- MyBatis 4.0.1
- MySQL 8.4
- Gradle
- Lombok
- JWT

### Frontend
- Vue 3
- JavaScript
- Vite
- Axios
- Pinia
- Vue Router

## 3. 프로젝트 문서

개발 시작 전 다음 파일을 확인한다.

- README.md: 프로젝트 소개, 기능명세, ERD, API 명세, 역할 분담
- docs/SETUP.md: 개발 환경 설정
- database/schema.sql: 데이터베이스 스키마
- backend/build.gradle: 백엔드 의존성
- frontend/package.json: 프론트엔드 의존성

문서와 실제 코드가 일치하지 않는 경우 임의로 변경하지 말고 사용자에게 보고한다.

## 4. 역할 분담

### 팀원 A — Data Analytics & AI
- 에러 기록 CRUD
- 에러 검색 및 필터링
- AI API 연동
- 프롬프트 설계
- AI 응답 데이터 구조화
- 데이터 집계 및 통계
- 대시보드 및 시각화

### 팀원 B — Full Stack Development (현재 사용자)
- 회원가입 및 로그인
- JWT 인증 및 인가
- 회원 정보 관리
- 트러블슈팅 CRUD
- 개선 전후 코드 비교
- WHY 및 개선 효과 기록
- 즐겨찾기 및 스크랩
- 공통 UI 및 레이아웃
- 공통 환경 설정 및 배포

팀원 A의 담당 코드는 사용자 승인 없이 수정하지 않는다.

## 5. 백엔드 개발 규칙

- JPA 대신 반드시 MyBatis를 사용한다.
- 기존 기능별 패키지 구조를 유지한다.
- Controller, Service, Mapper, DTO, Domain의 역할을 분리한다.
- 기존 ApiResponse를 사용하여 응답 형식을 통일한다.
- ErrorCode, BusinessException, GlobalExceptionHandler를 활용한다.
- 적절한 HTTP 상태 코드를 반환한다.
- 비밀번호는 BCrypt로 암호화한다.
- 사용자별 데이터 소유권 및 접근 권한을 검증한다.
- JWT Secret 및 DB 비밀번호는 환경변수로 관리한다.
- 기존 데이터베이스 스키마를 임의로 변경하지 않는다.
- Spring Boot 4 및 Java 17 호환성을 확인한다.

## 6. 프론트엔드 개발 규칙

- Vue 3 Composition API와 script setup을 사용한다.
- TypeScript가 아닌 JavaScript를 사용한다.
- 기존 Axios 공통 인스턴스를 활용한다.
- Pinia를 사용하여 인증 상태를 관리한다.
- Vue Router를 사용하여 페이지를 구성한다.
- 재사용 가능한 컴포넌트를 분리한다.
- 불필요한 라이브러리 추가를 지양한다.
- API 로딩 및 실패 상태를 처리한다.

## 7. UI 디자인

- 개발자 친화적인 다크 모드 대시보드
- Background: #111827
- Surface: #1F2937
- Primary: #8B5CF6
- Success: #10B981
- 깔끔하고 현대적인 SaaS 서비스 스타일
- 일관된 디자인 시스템 유지

## 8. Git 협업 규칙

- origin: GitLab 협업 저장소
- github: GitHub 포트폴리오 저장소
- main: 최종 제출 및 배포
- develop: 개발 통합
- feat/*: 기능 개발
- chore/*: 환경 및 공통 설정
- fix/*: 버그 수정

작업 전 현재 브랜치와 git status를 확인한다.

사용자의 명시적인 승인 없이 다음 작업을 수행하지 않는다.

- Git commit
- Git push
- Git merge
- 브랜치 변경 및 삭제
- git reset --hard
- Force push
- 데이터베이스 삭제 및 초기화

작업 완료 후 적절한 커밋 메시지를 한국어로 추천한다.

## 9. 작업 방식

1. 기존 코드 및 문서를 분석한다.
2. 요청받은 기능의 구현 계획을 수립한다.
3. 필요한 파일을 생성하거나 수정한다.
4. 빌드 및 테스트를 수행한다.
5. 발생한 오류를 확인하고 해결한다.
6. 변경된 파일과 주요 구현 내용을 설명한다.
7. 직접 테스트하는 방법을 안내한다.
8. 추천 커밋 메시지를 제공한다.

요청 범위를 벗어난 리팩터링은 하지 않는다.

설명은 한국어로 작성하며, 초보 개발자도 이해할 수 있도록 주요 코드와 설계 이유를 설명한다.

실행하지 못한 테스트를 성공했다고 보고하지 않는다.

## 10. 보안

- 비밀번호, JWT Secret, API Key를 하드코딩하지 않는다.
- 민감한 정보를 Git에 업로드하지 않는다.
- 기존 .gitignore 설정을 유지한다.
- 실제 환경변수 값을 로그에 출력하지 않는다.