# Boogi-Run 백엔드 개발 순서

## 전체 흐름

```
Phase 1 → 로컬 기본 서버 구축
Phase 2 → AWS 배포 + HTTPS 도메인
Phase 3 → DB 연동
Phase 4 → 인증/보안
Phase 5 → 핵심 기능 개발
```

---

## Phase 1 — 로컬 기본 서버 구축

**목표:** Spring Boot 프로젝트 생성 → 헬스체크 API → 프론트와 로컬 테스트

1. Spring Initializr로 프로젝트 생성
   - 의존성: Spring Web, Spring Boot Actuator
2. `GET /health` 엔드포인트 구현 → `{ "status": "ok" }` 반환
3. CORS 설정 (React Native 로컬 호출 허용)
4. 프론트와 로컬 환경에서 API 호출 테스트

**검증:** 프론트에서 `http://[로컬IP]:8080/health` 호출 성공

---

## Phase 2 — AWS 배포 + HTTPS 도메인

**목표:** EC2에 서버 올리고, HTTPS 도메인으로 외부 호출 가능하게

### 2-1. EC2 세팅
1. EC2 t2.micro 인스턴스 생성 (Ubuntu 22.04 LTS)
2. 보안 그룹 설정: 22(SSH), 80(HTTP), 443(HTTPS) 오픈
3. Java 17 설치
4. Spring Boot jar 빌드 후 서버에 업로드 & 실행

### 2-2. Nginx 리버스 프록시 설정 (추천)
> Spring Boot를 직접 443으로 열지 말고, Nginx를 앞에 두는 방식 권장
> - HTTPS 처리를 Nginx에서 담당 → Spring Boot는 8080 내부 포트만 사용
> - 추후 무중단 배포, 로드밸런싱 확장 대비 가능

```
클라이언트(앱) → HTTPS 443 → Nginx → HTTP 8080 → Spring Boot
```

5. Nginx 설치 및 리버스 프록시 설정

### 2-3. 도메인 + HTTPS
6. 도메인 발급
   - **무료:** [DuckDNS](https://www.duckdns.org) — 서브도메인 무료 제공 (공모전용으로 충분)
   - **유료:** 가비아 등에서 `.site` 도메인 1년 약 1,000원 수준
7. Let's Encrypt로 무료 SSL 인증서 발급 (Certbot 사용)
8. Nginx에 SSL 인증서 적용

**검증:** 프론트에서 `https://[도메인]/health` 호출 성공

### [추가 제안] GitHub Actions CI/CD
> Phase 2 끝난 시점에 설정하면 이후 개발이 훨씬 편해짐
> - main 브랜치 push → 자동으로 EC2에 배포
> - 매번 수동으로 jar 올리는 과정 생략 가능

---

## Phase 3 — DB 연동

**목표:** MariaDB 설치 → Spring Boot 연동 → 기본 테이블 설계

1. EC2에 MariaDB 설치 및 보안 설정
   - 외부 접속 차단 (localhost only), root 비밀번호 설정
2. Spring Boot 의존성 추가: Spring Data JPA, MariaDB Driver
3. `application.yml` DB 연결 설정
4. 환경변수로 DB 비밀번호 관리 (코드에 하드코딩 금지)
5. User 등 기본 테이블 설계 및 Entity 작성

**검증:** DB 연동 후 회원가입/조회 API 동작 확인

---

## Phase 4 — 인증/보안

**목표:** 카카오 로그인 + JWT 기반 인증

> 클라이언트는 React Native 앱 (웹 배포 없음). 상세 설계는 `docs/KAKAO_AUTH.md` 참고.

1. Spring Security + JWT 설정
2. 카카오 로그인 API 구현 (`POST /auth/kakao` — 회원가입/로그인 통합)
3. 인증이 필요한 API에 토큰 검증 적용
4. HTTPS 강제 리다이렉트 (HTTP → HTTPS, Nginx에서 처리)

> CORS는 웹 브라우저 전용 정책이라 네이티브 앱에는 적용되지 않음. 별도 정비 불필요.

---

## Phase 5 — 핵심 기능 개발

**목표:** 제안서 기반 API 구현

- 한국관광공사 OpenAPI 연동 (두루누비, 관광정보, 집중률, 무장애)
- 부산 갈맷길 API 연동
- 기상청/미세먼지 API 연동
- 러닝 기록 저장 API
- 스탬프 획득 API
- 명소 큐레이션 API

---

## 기술 스택 정리

| 항목 | 선택 |
|------|------|
| 언어 | Java 17 |
| 프레임워크 | Spring Boot 3.x |
| DB | MariaDB |
| ORM | Spring Data JPA |
| 인증 | Spring Security + JWT |
| 서버 | AWS EC2 t2.micro (Ubuntu) |
| 웹서버 | Nginx (리버스 프록시) |
| HTTPS | Let's Encrypt (Certbot) |
| 배포 자동화 | GitHub Actions (추천) |

---

## 주의사항

- EC2 프리티어는 **월 750시간**, 인스턴스 1개 기준 24시간 운영 가능
- RDS는 따로 쓰지 않고 EC2 안에 MariaDB 설치 (프리티어 효율)
- DB 비밀번호, API 키는 절대 GitHub에 올리지 않기 → `.env` 또는 환경변수 사용
