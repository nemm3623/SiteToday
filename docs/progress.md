# 프로젝트 진행 현황

## 2026-11-25

- 기능 제안, 버그 보고, 개발 작업용 GitHub 이슈 양식과 변경 이유 및 검증 결과를 기록하는 PR 템플릿을 추가했다.
- [Git 작업 흐름](git-workflow.md)에 이슈부터 PR 검증까지의 절차와 반복 작업의 스킬 도입 기준을 정리했다.

### 첫 버전 API 후보 (논의 중)

[첫 버전의 이용 흐름](../README.md#첫-버전의-이용-흐름)을 기준으로 정리한 구현 예정 후보이다. 각 행에는 해당 업무에 필요한 API를 나열했다.

| 업무 | 사용자 | API 후보 |
| --- | --- | --- |
| 계정 (포함 확정) | 고용주·사무소·근로자 | 이메일·비밀번호 회원가입 및 로그인 |
| 인력 요청 | 고용주 | 사무소 목록 조회, 선택한 사무소에 인력 요청 등록 |
| 공고 게시 | 사무소 | 받은 인력 요청 목록·상세 조회, 요청을 바탕으로 공고 게시 |
| 공고 탐색과 지원 | 근로자 | 날짜별 공고 목록 조회, 공고 상세 조회, 직행·픽업을 선택해 지원 |
| 배정 심사 | 사무소 | 공고별 지원자 목록 조회, 지원자의 근무 이력·리뷰 조회, 배정 확정 |
| 배정 결과 확인 | 근로자 | 내 지원 목록과 상태 조회, 확정된 현장의 집결 장소·시각 조회 |
| 출석 관리 | 고용주 | 현장별 배정 명단 조회, 배정 근로자의 이전 리뷰 조회, 출석 기록 |
| 근무 후기 | 고용주·근로자 | 고용주의 근무별 별점·후기 등록, 근로자의 받은 후기 조회와 답글 등록 |

배정 확정에 성공하면 시간이 겹치는 다른 지원을 자동 취소하고 근로자에게 확정 알림을 보낸다. 알림 전달 방식은 추후 논의한다.

### 합의한 구현 순서

1. 이메일·비밀번호 회원가입과 로그인을 구현한다.
2. 로그인한 고용주가 사무소 목록을 조회하고 선택한 사무소에 인력 요청을 등록할 수 있도록 한다.
3. 인력 요청 등록 흐름을 완성한 뒤 소셜 로그인 제공자 한 곳을 연동한다. 제공자는 추후 결정한다.

두 로그인 방식 모두 오늘현장 회원 ID로 사용자를 식별한다. 고용주·사무소 담당자·근로자의 역할은 오늘현장에서 관리한다.

### 이메일 가입 및 로그인 구현

- `GET /api/auth/csrf`로 CSRF 토큰을 얻는다. 같은 세션 쿠키를 유지하고 POST 요청에 `X-CSRF-TOKEN` 헤더를 보낸다. 로그인 성공 후 다음 POST 전에는 토큰을 다시 조회한다.
- `POST /api/members`는 JSON으로 email, password(8~128자), role(WORKER 또는 EMPLOYER)을 받아 201과 memberId를 반환한다. 이메일은 소문자로 정규화하고 DB 고유 제약으로 중복 가입을 막는다(409). OFFICE 공개 가입은 권한 부여 방식 결정 전까지 403을 반환한다.
- `POST /api/auth/login`은 폼 데이터(email, password)로 인증한다. 성공하면 세션 인증을 설정하고 204, 실패하면 401을 반환한다.
- `GET /api/auth/me`는 현재 세션의 memberId와 role을 반환한다. 익명 요청은 401이다.
- 로컬 계정 데이터는 파일 기반 H2에 저장하고 비밀번호는 PBKDF2로 해시한다. 통합 테스트는 메모리 H2를 사용한다.

## 2026-11-26

- 회원가입 서비스와 저장소 이름을 MemberRegistrationService, MemberRepository, JdbcMemberRepository로 정리했다.
- 전역 보안 설정은 common.config.SecurityConfig로 옮기고, 로그인에 필요한 회원 조회는 account.infrastructure.MemberUserDetailsService에 두었다.
- 회원 API의 요청·응답 DTO를 account.presentation.dto 패키지의 SignupRequest, SignupResponse, CurrentMemberResponse로 분리했다.
- 회원가입 컨트롤러의 별도 예외 처리 메서드를 제거하고 가입 요청에서 403·409 응답을 직접 반환하도록 정리했다.

### 회원 저장소 JPA 전환

- 회원 도메인과 members 테이블 매핑을 분리했다. MemberRepositoryImpl이 MemberEntity와 Member 간 변환을 담당하고 MemberJpaRepository가 저장·조회한다. 기존 schema.sql을 유지하고 Hibernate가 시작 시 매핑을 검증한다.

### 공통 오류 응답

- API 오류 본문은 code와 message를 가진 JSON이다. 공통 MVC 예외 핸들러가 잘못된 입력과 JSON을 400 INVALID_REQUEST로 변환한다. 전역 예외 핸들러는 중복 이메일을 409 EMAIL_ALREADY_REGISTERED, 사무소 공개 가입을 403 OFFICE_REGISTRATION_RESTRICTED로 변환한다.
- Security 필터에서도 같은 응답 형식을 사용한다. 미인증 접근은 401 AUTHENTICATION_REQUIRED, 잘못된 로그인 정보는 401 INVALID_CREDENTIALS, CSRF 검증 실패는 403 ACCESS_DENIED로 응답한다.
- 공통 ErrorCode는 오류의 이름·메시지·분류를 정의한다. 업무 오류 발생 시 모듈별 enum(회원은 AccountErrorCode)을 BusinessException에 담아 던지면 전역 핸들러가 분류에 맞는 HTTP 상태와 JSON으로 변환한다. MVC 입력 오류와 Security 인증·인가 오류에는 CommonErrorCode를 사용한다.

## 2026-11-27

### 서비스 입출력 객체 분리

- 회원가입 Command·Result를 독립 파일로 분리하고 개발 컨벤션에 명명 규칙을 기록했다.

### 2단계 · 고용주의 사무소 조회와 인력 요청 등록

- 사무소는 이름과 고유 ID를 가지며, 기존 로그인 체계의 OFFICE 회원 한 명을 전용 계정으로 사용한다. DB 외래 키와 고유 제약으로 계정 역할과 1:1 연결을 보장한다. 사무소 개설과 전용 계정 발급 절차는 추후 결정한다.
- 로그인한 고용주가 `GET /api/offices`를 호출하면 사무소의 officeId와 name 목록을 이름순으로 받는다. 등록된 사무소가 없으면 빈 배열을 반환한다.
- 목록에서 고른 officeId로 `POST /api/offices/{officeId}/labor-requests`를 호출한다. 로그인 세션 쿠키와 로그인 후 재발급받은 CSRF 토큰이 필요하다. 서버는 세션의 회원 ID를 고용주로 기록하고 성공 시 201과 requestId를 반환한다.
- 요청 JSON에는 startsAt·endsAt(현지 날짜와 시각, 예: 2026-12-01T22:00), workDescription(작업 내용), workerCount(인원), dailyWage(일당)를 보낸다. 종료는 시작 이후여야 하며 다음 날 종료도 가능하다. 인원과 일당은 양의 정수다.
- 유효하지 않은 입력은 400 INVALID_REQUEST, 존재하지 않는 사무소는 404 OFFICE_NOT_FOUND다. 미인증은 401, 고용주 외 역할과 CSRF 검증 실패는 403이다. POST는 인증·인가보다 CSRF 검사를 먼저 받는다.
- [이슈 #1](https://github.com/nemm3623/SiteToday/issues/1) 검증으로 실제 HTTP 세션에서 두 사무소 중 선택한 곳과 고용주·근무 조건의 H2 저장값, 오류 응답, 사무소 계정의 역할·고유 제약을 확인했다. `./gradlew test --rerun-tasks` 전체 6개 통과.

- 인력 요청 등록의 Command·Result를 독립 파일로 분리했다. 사무소 목록 조회는 서비스의 OfficeSummaryResult를 컨트롤러에서 OfficeSummaryResponse로 변환한다.

## 2026-11-27 · 회원 모듈 생성자 주입

- [이슈 #3](https://github.com/nemm3623/SiteToday/issues/3)에서 회원 컨트롤러, 가입 서비스, 회원 저장소 구현체, 로그인 사용자 조회 서비스의 필수 의존성 생성자를 Lombok으로 생성하도록 변경했다.
- [Git 작업 흐름](git-workflow.md)에 배포용 master와 통합용 develop을 기준으로 브랜치 분기·병합 규칙을 기록했다.

## 2026-11-28 · 가입 정책 합의

- 카카오 신규 가입과 기존 회원의 명시적 계정 연결을 지원하기로 했다.
- 사무소 담당자는 직접 등록을 신청하고 운영자 승인 후 OFFICE 권한을 받는다. 신청 대기와 반려 상태에는 사무소 업무 권한을 부여하지 않는다.

### 카카오 가입·연결과 사무소 승인 구현

- 서버 환경에 KAKAO_CLIENT_ID(REST API 키), KAKAO_REDIRECT_URI(등록한 콜백의 전체 주소), 앱 설정에 따른 KAKAO_CLIENT_SECRET을 지정한다. 모든 POST는 세션 쿠키와 CSRF 토큰을 사용한다.
- 로그아웃 상태에서 POST /api/auth/kakao/login, 기존 회원 로그인 상태에서 POST /api/auth/kakao/link로 시작한다. 브라우저에서 303의 Location을 따라간다. GET /api/auth/kakao/callback은 세션의 일회용 state를 확인한다. 연결 또는 재로그인 성공 시 204다. 처음 보는 카카오 ID이면 SIGNUP_REQUIRED를 받고 10분 이내에 POST /api/auth/kakao/signup으로 role을 전송한다. 성공 시 201과 memberId를 받고 로그인된다. 로그인 후 CSRF 토큰은 다시 조회한다.
- 이메일·카카오 신규 가입에서 WORKER, EMPLOYER, OFFICE_APPLICANT를 선택할 수 있다. OFFICE_APPLICANT는 사무소 신청자로 로그인하며 OFFICE 권한은 승인 후 재로그인 시 적용된다.
- 신청자는 POST /api/office-applications에 officeName, businessNumber(숫자 10자리), contact를 보낸다. GET /api/office-applications/me로 본인 신청의 PENDING, APPROVED, REJECTED 상태를 조회한다.
- 별도로 준비한 ADMIN 계정은 GET /api/admin/office-applications로 대기 목록을 보고, POST /api/admin/office-applications/{memberId}/review에 decision(APPROVED 또는 REJECTED)을 제출한다. 승인 시 회원 역할과 사무소 생성, 신청 상태 변경을 함께 저장한다. 승인된 사무소의 사업자등록번호는 고유하다. 운영자가 제출 정보를 직접 확인하며 자동 사업자 조회와 반려 후 재신청은 제공하지 않는다.

- 카카오 계정 연결과 사무소 신청·심사의 영속성 처리를 JPA 저장소로 옮겼다. 신규 연결과 신청은 INSERT로만 저장하고, 심사는 PENDING 상태일 때만 갱신해 중복 처리를 방지한다.

## 2026-11-29 · 카카오 로그인 Spring Security 전환

- 로그인·연결 시작 POST와 303 응답은 유지한다. Spring Security OAuth2 Client가 인가 요청을 생성하고 세션에 보관한다. 기존 콜백 주소에서 oauth2Login 필터가 state 검증, 토큰 교환, 사용자 정보 조회 및 기존 회원의 세션 인증을 처리한다.
- 서비스는 인가 요청의 유효 시간과 연결을 시작한 회원의 일치 여부를 확인한다. 처음 보는 카카오 ID는 역할 선택 전까지 가입 대기로 두며 기존 이메일 회원은 로그인 상태에서 명시적으로 연결한다.
- 회원·사무소·인력 요청의 중첩 record를 독립 파일로 분리하고 개발 규칙에 반영했다.

### 소셜 계정의 제공자 구분

- 소셜 로그인 시작·계정 연결·가입·콜백 경로는 /api/auth/{provider} 아래에 둔다. 현재 등록한 제공자는 kakao이며 기존 카카오 주소와 오류 코드를 유지한다.
- OAuth2 인가 요청, 가입 대기, 계정 저장에 제공자 식별자를 함께 전달한다. SocialIdentityExtractor는 제공자 응답을 해석하고 SocialAccountService는 (provider, subject)로 회원을 조회한다.
- social_accounts는 제공자 사용자 ID의 중복 연결과 회원당 같은 제공자의 중복 연결을 DB 제약으로 막는다. 초기화 시 기존 kakao_accounts 행을 같은 회원 ID로 복사하며 원본은 보존한다.

## 2026-11-30 · 소셜 계정 저장소

- 소셜 계정으로 회원을 조회하고 연결하는 작업을 Spring Data JPA 저장소로 옮겼다. 신규 연결은 saveAndFlush로 저장해 DB 고유 제약 충돌을 기존 409 응답으로 변환한다.

### 독립 계정 가입과 소셜 로그인 시작 경로 (#5)

- 브라우저는 GET /oauth2/authorization/kakao로 이동한다. Spring Security가 카카오 인가 화면으로 302 리다이렉트하며 등록된 콜백은 GET /api/auth/kakao/callback이다. 기존 POST 로그인 시작과 계정 연결 API는 폐지했다.
- 처음 보는 소셜 ID는 SIGNUP_REQUIRED를 받는다. POST /api/auth/kakao/signup에 역할을 제출하면 별도 회원 ID가 생성된다. 기존 이메일 회원에게 소셜 로그인 수단을 추가하지 않는다. 같은 소셜 ID로 재로그인하면 원래 소셜 회원 ID를 사용한다.
- 이전 버전에서 이미 연결된 계정의 기존 회원 ID와 업무 이력은 보존한다.

## 2026-12-02 · 테스트 구조와 회귀 검증

- 테스트 패키지를 운영 코드의 `account`와 `staffing` 모듈 및 계층에 맞췄다. 세션·OAuth2·인가를 검증하는 HTTP 통합 테스트는 공통 HTTP 지원 코드를 사용하며 상태 코드와 JSON 필드를 확인한다.
- 이메일과 카카오에서 같은 이메일을 사용하더라도 실제 회원 ID가 다르고, 같은 카카오 사용자로 다시 로그인하면 기존 소셜 회원 ID를 유지하는지 확인한다. 용역소 신청자의 실제 승인 요청이 거절되고 신청 상태가 유지되는지도 검증한다.
- 용역소 승인 중 사업자등록번호 고유 제약에 걸리면 신청 상태와 회원 역할이 함께 롤백되는지 실제 서비스와 H2로 확인한다. 용역소 계정 제약과 카카오 스키마 재실행은 독립 H2 테스트에서, 근무 시간·인원·일당 경계는 Spring 없이 도메인 테스트에서 확인한다.

## 2026-12-05 · 사무소 신청 연락처 검증

- 연락처는 전체 24자 이내이며 숫자가 7개 이상이어야 한다. 공백, 하이픈, 괄호, 더하기 기호는 숫자 개수에서 제외한다. 조건을 충족하지 않으면 400 INVALID_REQUEST를 반환한다.

- OAuth 로그인 필터 설정을 account 모듈 내부로 이동해 소셜 인증과 회원 처리의 의존 방향을 account → common으로 정리했다.

### 용역소의 받은 인력 요청 조회와 공고 게시 (#7)

- 고용주의 인력 요청 등록에 필수 `siteAddress`(최대 255자)를 추가했다. 기존 주소 없는 요청은 조회할 수 있으며 게시 시 409 `LABOR_REQUEST_ADDRESS_REQUIRED`를 반환한다.
- 로그인한 `OFFICE` 회원은 `GET /api/office/labor-requests`와 `GET /api/office/labor-requests/{requestId}`로 자기 용역소에 도착한 요청만 볼 수 있다. 존재하지 않거나 다른 용역소의 요청은 상세 조회와 게시 시 404 `LABOR_REQUEST_NOT_FOUND`로 응답한다.
- `POST /api/office/labor-requests/{requestId}/postings`는 `assignmentDeadline`과 선택 값인 `pickupAddress`, `pickupAt`을 받아 201과 `postingId`를 반환한다. 픽업 정보는 두 값을 함께 보내고 집결 시각은 마감 이후, 근무 시작 이전이어야 한다. 배정 마감도 근무 시작 이전이어야 한다. 시각은 기존 요청과 같은 현지 시각 형식이다.
- 공고는 인력 요청을 참조하며 요청당 공고 한 건을 DB 고유 제약으로 보장한다. 중복 게시에는 409 `JOB_POSTING_CONFLICT`를 반환한다.
- 공통 `JpaInsert`를 제거했다. 용역소 신청과 승인 저장소에서 각각 INSERT와 flush를 수행하고 고유 제약 충돌을 기존 신청 오류로 변환한다.
- 인력 요청과 공고의 UUID는 JPA가 신규 저장 시 생성한다. 저장소 구현체는 각각 Spring Data JPA의 `save()`, `saveAndFlush()`에 위임하고 생성된 ID를 서비스에 반환한다. 받은 요청 조회는 Spring Data JPA 쿼리로 처리한다.

## 2026-12-07 · 근로자 공고 조회와 지원 (#9)

- 로그인한 `WORKER` 회원은 `GET /api/worker/job-postings?date=YYYY-MM-DD`로 근무 **시작일** 기준 공고 목록을, `GET /api/worker/job-postings/{postingId}`로 한 건을 조회한다. 목록은 근무 시작 시각순이며 마감된 공고도 조회할 수 있다. 응답에는 용역소 이름, 근무 시간·내용·인원·일당, 현장 주소, 배정 마감 시각, 선택적인 픽업 주소·시각을 포함한다.
- `POST /api/worker/job-postings/{postingId}/applications`에 `arrivalMethod`를 `DIRECT` 또는 `PICKUP`으로 보낸다. 세션과 로그인 후 받은 CSRF 토큰이 필요하다. 성공 시 201과 `applicationId`를 반환한다. 근로자 ID는 로그인 세션에서 가져온다.
- 공고가 없으면 404 `JOB_POSTING_NOT_FOUND`를 반환한다. 배정 마감 시각부터는 409 `JOB_POSTING_APPLICATION_CLOSED`를 반환하며 마감 판정에는 한국 현지 시각을 사용한다. 픽업 미제공 공고에 픽업으로 지원하면 409 `JOB_POSTING_PICKUP_UNAVAILABLE`를 반환한다.
- DB에서 공고와 근로자 ID의 조합을 고유하게 유지한다. 중복 지원은 409 `JOB_APPLICATION_CONFLICT`로 응답한다. 근무 시간이 겹치는 다른 공고에도 지원할 수 있다. 지원자 심사와 배정은 후속 작업이다.

## 2026-12-08

### 테스트 구조와 실행 전략 정리

- 고용주 인력 요청, 용역소 공고 게시, 근로자 공고 조회·지원을 독립 HTTP 테스트로 나눴다. 근로자가 아닌 사용자의 지원 거절, CSRF 헤더 누락, 응답 ID와 저장 행의 일치, 동시 요청에서 한 건만 저장되는 동작을 실제 서버와 H2로 확인한다.
- 공고 지원의 마감 직전·정각·직후와 픽업 규칙은 고정 시각을 사용한 도메인 테스트에서 검증한다. 근로자 공고의 JSON 계약과 회원 가입·인력 요청·용역소 신청의 입력 검증에는 서비스 스텁을 사용하는 MVC 테스트를 배치했다.
- 소셜 계정 통합 테스트는 실제 서비스를 사용한다. 카카오 HTTP 스텁은 등록한 인가 코드와 토큰에만 성공 응답을 반환한다. 공통 HTTP 헬퍼는 로그인·CSRF 발급을 지원하고 상태 검증 실패에 요청 메서드와 경로를 표시한다.
- 테스트에 `// given`, `// when`, `// then`, 한국어 `@DisplayName`을 적용했다. `unit`, `integration`과 통합 테스트의 `mvc`, `http`, `database` 태그로 실행 범위를 선택할 수 있다. PR 전에는 태그 필터 없이 전체 테스트를 실행한다.
- PR #10 병합 직후에는 전체 35건이 통과했다. 이슈 #11에서 테스트를 분리하고 검증을 보강한 뒤의 실행 결과는 아래에 기록한다.

### 테스트 클래스 안에서 동작별 그룹 사용

- 이메일 가입·로그인, 카카오 가입·콜백 거절, 인력 요청 등록·접근 제어, 용역소 신청 제출·심사, 공고 지원 마감·픽업을 각각 `@Nested` 그룹으로 묶었다. 그룹 이름은 한국어 `@DisplayName`으로 표시한다.

### 테스트 본문과 준비 코드 정리

- 카카오 재로그인 흐름에 포함돼 있던 다른 제공자로의 가입, 용역소 역할 가입, 기존 계정 연결 경로, 세션이 사라진 뒤의 콜백 검증을 네 개의 독립 테스트로 분리했다.
- HTTP 헬퍼에서 로그인 폼 인코딩과 서버 요청을 공통 처리하고 CSRF 헤더가 없는 요청을 별도 메서드로 표현했다. 용역소 심사는 해당 클래스 안에서 대기 중인 신청과 관리자 세션을 준비한다.
- 인력 요청의 요청 본문과 기대 결과에 같은 근무 조건을 사용한다. 저장된 행을 값 단위로 비교해 응답 ID, 행 개수, 필드마다 차이가 있는지 확인한다.

### 검증 결과

- `./gradlew test --offline` 전체 67건이 통과했다. 실패·오류·건너뜀은 모두 0건이다.
- `./gradlew test --offline -PtestTag=<태그>`로 각각 실행했다. `unit` 12건, `integration` 55건이며, 통합 테스트의 구성은 `mvc` 10건, `http` 39건, `database` 6건이다. 태그별 테스트 목록을 전체 실행 결과와 대조했다.
- `--tests`로 용역소 심사 그룹 4건, 재심사 파라미터 사례 2건, 동시 지원 1건을 각각 실행해 통과했다. 동시 지원은 HTTP 201·409 각 한 건과 H2에 저장된 지원 한 건을 확인했다.

## 2026-12-15

### [이슈 #14](https://github.com/nemm3623/SiteToday/issues/14) · PostgreSQL 개발 및 테스트 환경

- #13 배정 동시성 검증을 준비하기 위해 로컬 Compose와 통합 테스트를 PostgreSQL 17로 통일했다. HTTP 테스트는 클래스별 Testcontainers JDBC URL로 데이터를 격리한다. API 계약은 유지했다.
- 기존 schema.sql을 Flyway V1 초기 스키마와 V2 카카오 계정 이전으로 나눴다. PostgreSQL 시각 컬럼은 마이크로초 정밀도를 사용하며 Hibernate가 매핑을 검증한다. 기존 H2 파일의 데이터 이전은 포함하지 않는다.
- 로컬 기본 포트는 15432이며 SITETODAY_DB_PORT로 변경할 수 있다. 실행 방법은 README에 정리했다.

### 검증 결과

- `./gradlew test -PtestTag=unit`, `./gradlew test`, `./gradlew bootJar` 성공. 전체 테스트 67건 통과, 실패·오류·건너뜀 0건.
- 별도 Compose 프로젝트에서 빈 DB에 앱을 기동해 V1과 V2 적용을 확인했다. 같은 DB로 재기동했을 때 추가 적용이 없었고 Flyway 이력에는 성공 두 건이 남았다.

### #14 코드 리뷰 · 근무와 공고 시각 정밀도

- 근무 시작·종료, 배정 마감·픽업 시각에서 마이크로초 미만을 버리고 그 값으로 순서를 검증하고 저장한다. 절삭 후 시작과 종료 또는 마감과 픽업이 같아지면 HTTP 400 `INVALID_REQUEST`로 거절한다.
- 수정 전 도메인과 HTTP 회귀 테스트 3건이 실패했다. 수정 후 `./gradlew test --offline` 전체 71건이 통과했다. PostgreSQL에서 마감과 픽업의 1마이크로초 간격 및 실제 저장값을 확인했다.
