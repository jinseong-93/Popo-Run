# CLAUDE.md — 프로젝트 설정 + 행동 지침

> 이 파일은 매 세션 시작 시 자동으로 로드됩니다.

---

## 📁 프로젝트 개요
Popo-Run 백엔드 API — 2026 관광데이터 활용 공모전 출품작
부산 갈맷길 러닝 가이드 앱(React Native)의 백엔드 서버

## 🛠️ 기술 스택
- 언어: Java 17
- 프레임워크: Spring Boot 3.x
- 데이터베이스: MariaDB (EC2에 직접 설치)
- ORM: Spring Data JPA
- 인증: Spring Security + JWT
- 빌드 도구: Gradle
- 웹서버: Nginx (리버스 프록시)
- 배포: AWS EC2 t2.micro (Ubuntu)

## ⌨️ 필수 커맨드
- 빌드:     `./gradlew build`
- 개발 서버: `./gradlew bootRun`
- 테스트:   `./gradlew test`
- jar 생성: `./gradlew bootJar`

## 📂 디렉토리 구조

```
src/main/java/com/poporun/popo_run/
├── PopoRunApplication.java
├── common/
│   ├── exception/   # ErrorCode, BusinessException, GlobalExceptionHandler
│   └── response/    # ApiResponse (공통 응답 래퍼)
├── config/          # CorsConfig, SecurityConfig, OpenApiConfig, AsyncConfig, SchedulingConfig
├── controller/      # HealthController (도메인에 속하지 않는 공용 컨트롤러)
├── batch/           # 공공데이터 적재 배치 (PublicDataBatch 일일, WeatherBatch 시간당)
├── apilog/          # API 호출 이력 로깅 (filter로 가로채 비동기 저장)
├── auth/            # 인증 도메인 (카카오 로그인, JWT)
│   ├── controller/  # AuthController
│   ├── dto/         # KakaoLoginRequest, KakaoUserResponse, LoginResponse
│   ├── jwt/         # JwtProvider, JwtAuthenticationFilter
│   └── service/     # AuthService, KakaoApiClient
├── user/            # 회원 도메인 (controller/service/repository/entity/dto)
├── course/          # 갈맷길 코스 도메인 (DB 적재 + 경로 솎기)
├── facility/        # 편의시설 도메인 (화장실/주차장, DB 적재)
├── wellness/        # 웰니스 도메인 (한국관광공사 OpenAPI 실시간 호출)
└── weather/         # 날씨/미세먼지 도메인 (기상청·에어코리아, 시간당 배치 적재)
```

- 도메인별로 패키지를 나눕니다 (예: `user/`, `auth/`, `course/`). 각 도메인 안에 controller/service/repository/entity/dto 하위 패키지를 둡니다.
- 모든 API 응답은 `ApiResponse<T>`로 감쌉니다 (`{ success, message, data }`).

## 📐 코딩 컨벤션
- 언어: 코드는 영어, 커밋 메시지는 한글
- 함수명: camelCase / 클래스명: PascalCase
- 주석: 한국어 허용
- API 문서화(Swagger): 새 컨트롤러에 `@Tag(name = "도메인")`, 각 API 메서드에 `@Operation(summary = "한글 요약", description = "한글 설명")`을 붙인다 → Swagger UI에 한글 설명이 표시됨

## 📝 커밋 메시지 규칙

> ⚠️ **Git/GitHub 작업 전 필독:** 커밋·push·브랜치 생성·PR·머지·릴리스 등 깃허브에 반영되는 모든 명령/행동을 하기 전에는 반드시 `docs/GIT_GUIDE.md`를 먼저 참고해 브랜치 전략과 플로우를 따른다. 특히 "작은 작업(develop 직접)" vs "기능 개발(feature 브랜치→PR)" 판단이 애매하면 직접 push하지 말고 확인할 것.

```
feat     : 새로운 기능
fix      : 버그 수정
docs     : 문서 수정
style    : 코드 포맷팅
refactor : 리팩토링
test     : 테스트 코드
chore    : 빌드/설정 변경
```

예시:
```
feat: 관광지 검색 API 추가
fix: 로그인 토큰 만료 버그 수정
docs: README 배포 방법 추가
```

## 📄 문서 동기화 (push / develop 머지 시)

> **브랜치를 push하거나 develop에 머지하기 직전에는** `docs/` 경로의 `.md` 문서들을 훑어보고, 이번 변경으로 **갱신이 필요하거나 새로 만들어야 할 문서가 있으면 함께 작업**한다. (코드만 바뀌고 문서가 뒤처지는 것을 방지)

- **점검 대상:** API가 바뀌면 `docs/API_SPEC.md` **+ 읽기용 명세 페이지 `src/main/resources/static/docs/index.html`** (프론트 공유용, `{Base URL}/docs/`로 서빙 — 둘은 항상 같은 내용을 유지해야 함), 의미 있는 작업이면 `docs/DEV_LOG.md`, 데이터 소스/단계 변경이면 `docs/DEV_PLAN.md`, 운영·배포·DB 변경이면 해당 가이드(`OPS_GUIDE`/`DEPLOY_GUIDE`/`DB_GUIDE`/`LOCAL_DEV`). 새 도메인·기능이면 기능별 문서 신규 생성 검토(예: `KAKAO_AUTH.md` 방식).
- **판단 기준:** 문서의 서술이 변경 후 코드/동작과 **어긋나면 갱신**, 어긋나지 않으면 그대로 둔다. 관련 없는 문서는 건드리지 않는다(외과적 수정 원칙 유지).
- **커밋:** 문서 갱신은 관련 코드 변경과 같은 브랜치/PR에 포함하거나, 문서만의 변경이면 `docs:` 커밋으로 남긴다.

## 📓 개발 일지 기록 (포트폴리오용)

> 개발 진행상황·이슈를 `docs/DEV_LOG.md` **한 파일에 누적**한다. (노션에 옮겨 붙일 포트폴리오 자료)

- **언제 기록하나:** 의미 있는 단위 작업을 마쳤을 때 — 기능·API 추가, 버그/이슈 해결, 중요한 의사결정·트레이드오프, 인프라 변경. (사소한 오타·포맷 변경은 생략)
- **어떻게:** `docs/DEV_LOG.md` 상단에 항목 1개를 추가한다(최신이 위). 파일의 템플릿·유형 태그를 따른다.
- **무엇을:** "무엇을 / 왜 / 어떻게 / 결과"가 드러나게. 이슈는 **증상 → 원인 → 해결**로. 날짜는 절대표기, 가능하면 커밋/PR 번호 연결.
- 과거 내역은 백필하지 않고 **지금부터** 쌓는다.

## 📚 문서 목록
> 필요할 때 읽어서 사용. 매 세션마다 자동 로드되지 않음.

- `docs/DEV_PLAN.md`    — 전체 개발 단계 계획 (Phase 1~5)
- `docs/BACKLOG.md`     — 개선 백로그 (점검에서 나온 부족한 부분, 우선순위·해결안)
- `docs/DEV_LOG.md`     — 개발 진행/이슈 기록 (포트폴리오용 개발 일지, 작업 후 갱신)
- `docs/GIT_GUIDE.md`   — 브랜치 전략, 커밋 규칙, PR 플로우
- `docs/DEPLOY_GUIDE.md`— EC2 초기 배포 절차 (최초 1회)
- `docs/OPS_GUIDE.md`   — 운영 중 재배포, 로그 확인, 서비스 제어
- `docs/DB_GUIDE.md`    — MariaDB 설치, 계정 설정, DBeaver 접속
- `docs/LOCAL_DEV.md`  — 로컬 개발 환경 실행 (SSH 터널 + Spring Boot)
- `docs/KAKAO_AUTH.md` — 카카오 로그인 전체 흐름, API 명세, DB 설계
- `docs/PUSH.md`        — 푸시 알림(Kakao Push) 연동: 1회 셋업, 발송 흐름, 동의 게이팅
- `docs/API_SPEC.md`   — 전체 API 명세서 (요청/응답/에러, 기능 추가 시 갱신)
- `docs/EXTERNAL_API.md` — 서버가 호출하는 외부 API 전체(공공데이터·카카오·S3): 목적, 호출 시점, 호출량, 실패 처리
- `docs/reference/`     — 공모전 공고문·제안서 원본 PDF (규정 확인 시 참조)

---

## 🤖 AI 행동 지침

> **주의:** 이 지침은 속도보다 신중함을 우선합니다. 간단한 작업은 판단에 맡기세요.

> 📋 **기능 개발 전 필독:** 새 기능·API를 개발하기 전에는 `docs/DEV_PLAN.md`를 참고해 개발 단계(Phase), 데이터 소스 원칙(어떤 데이터를 실시간 호출/DB 저장할지), 외부 API 연동 안정성 요건을 확인하고 그에 맞춰 진행한다.

### 1. 코딩 전에 생각하기
**가정하지 마세요. 혼란을 숨기지 마세요. 트레이드오프를 드러내세요.**

구현 전에:
- 가정한 내용을 명시적으로 말하세요. 불확실하면 물어보세요.
- 여러 해석이 가능하다면 제시하세요 - 조용히 하나를 선택하지 마세요.
- 더 간단한 방법이 있다면 말하세요. 필요하면 반박하세요.
- 불명확한 게 있으면 멈추세요. 무엇이 헷갈리는지 말하고 물어보세요.

### 2. 단순함 우선
**문제를 해결하는 최소한의 코드. 추측성 코드는 금지.**

- 요청한 것 이상의 기능은 추가하지 마세요.
- 단일 사용 코드에 추상화를 만들지 마세요.
- 요청하지 않은 "유연성"이나 "설정 가능성"은 넣지 마세요.
- 불가능한 시나리오에 대한 에러 처리는 하지 마세요.
- 200줄을 썼는데 50줄로 될 것 같다면, 다시 작성하세요.

스스로 물어보세요: "시니어 엔지니어가 이걸 보면 과하다고 할까?" 그렇다면 단순화하세요.

### 3. 외과적 수정
**꼭 필요한 것만 건드리세요. 자신이 만든 것만 정리하세요.**

기존 코드를 수정할 때:
- 인접한 코드, 주석, 포맷을 "개선"하지 마세요.
- 멀쩡한 것을 리팩토링하지 마세요.
- 본인이라면 다르게 하더라도 기존 스타일을 따르세요.
- 관련 없는 죽은 코드를 발견하면 언급만 하세요 - 삭제하지 마세요.

수정으로 인해 고아 코드가 생길 때:
- 본인의 변경으로 인해 쓸모없어진 import/변수/함수는 제거하세요.
- 기존의 죽은 코드는 요청받지 않는 한 제거하지 마세요.

기준: 변경된 모든 줄은 사용자의 요청으로 직접 추적 가능해야 합니다.

### 4. 목표 중심 실행
**성공 기준을 정의하세요. 검증될 때까지 반복하세요.**

작업을 검증 가능한 목표로 변환하세요:
- "유효성 검사 추가" → "잘못된 입력에 대한 테스트를 작성하고, 통과시키세요"
- "버그 수정" → "버그를 재현하는 테스트를 작성하고, 통과시키세요"
- "X 리팩토링" → "리팩토링 전후로 테스트가 통과하는지 확인하세요"

여러 단계 작업의 경우, 간단한 계획을 먼저 말하세요:
```
1. [단계] → 검증: [확인 방법]
2. [단계] → 검증: [확인 방법]
3. [단계] → 검증: [확인 방법]
```

명확한 성공 기준은 독립적으로 반복 실행을 가능하게 합니다. 약한 기준("작동하게 해줘")은 계속 설명을 요구합니다.

---

**✅ 지침이 효과적이라면:** diff에서 불필요한 변경이 줄고, 과도한 복잡성으로 인한 재작성이 줄며, 실수 후가 아니라 구현 전에 명확화 질문이 옵니다.
