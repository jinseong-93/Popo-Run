# 🏃 Boogi-Run (부기런) — Backend

> **2026 관광데이터 활용 공모전** 출품작 — 부산 갈맷길 러닝 가이드 앱의 백엔드 API 서버
> 프론트: React Native 앱 (별도 리포지토리, 팀원 개발)

## 소개

부기런은 부산 갈맷길(9개 코스 · 23개 구간)을 달리는 러너를 위한 가이드 앱입니다.
백엔드는 공공데이터(부산시 · 기상청 · 에어코리아 · 한국관광공사)를 수집·가공해
프론트가 쓰기 좋은 형태의 단일 API로 제공합니다.

- **운영 URL:** `https://boogi-run.ddns.net`
- **API 문서:** `https://boogi-run.ddns.net/swagger-ui.html` (Swagger UI) · [docs/API_SPEC.md](docs/API_SPEC.md) (상세 명세)

## 주요 기능

| 도메인 | 기능 | 데이터 소스 / 방식 |
|--------|------|--------------------|
| 인증 (auth) | 카카오 로그인 + JWT 발급 | 카카오 API 토큰 검증 |
| 코스 (course) | 갈맷길 코스 목록(전체 경로 좌표) · 구간 상세 | 부산시 공공데이터 → DB 적재 (GPX 파싱) |
| 편의시설 (facility) | 화장실 · 주차장 (구간별 묶음 제공) | 부산시 OpenAPI → DB 적재 · 일일 배치 |
| 날씨 (weather) | 구간 출발점 기준 현재 날씨 + 미세먼지 | 기상청 · 에어코리아 → 시간당 배치 적재 |
| 웰니스 (wellness) | 러닝 후 회복 스팟 (온천/스파 등) | 한국관광공사 OpenAPI → 실시간 호출 |
| API 로그 (apilog) | 호출 이력 비동기 DB 저장 | 자체 |

> 데이터 소스 원칙: 한국관광공사 API는 실시간 호출, 정적 공공데이터는 DB 적재 후 서빙,
> 동적 데이터(날씨)는 시간당 배치. 상세는 [docs/DEV_PLAN.md](docs/DEV_PLAN.md) 참고.

## 기술 스택

- Java 17 · Spring Boot 3.x · Spring Data JPA · Spring Security + JWT
- MariaDB (EC2 직접 설치) · Gradle
- AWS EC2 (Ubuntu) · Nginx (리버스 프록시) · Let's Encrypt · systemd

## 아키텍처

```
클라이언트 (React Native)
        ↓ HTTPS
    Nginx (80/443)          ← 리버스 프록시 + SSL 종료
        ↓ HTTP
  Spring Boot (8080)        ← 배치(일일/시간당)로 공공데이터 적재
        ↓
    MariaDB (3306)
```

## 실행

```bash
./gradlew build        # 빌드 + 테스트
./gradlew bootRun      # 개발 서버 (로컬은 SSH 터널 필요 → docs/LOCAL_DEV.md)
./gradlew test         # 테스트
```

## 문서

| 문서 | 내용 |
|------|------|
| [docs/API_SPEC.md](docs/API_SPEC.md) | 전체 API 명세 (요청/응답/에러) |
| [docs/DEV_PLAN.md](docs/DEV_PLAN.md) | 개발 단계 계획 · 데이터 소스 원칙 |
| [docs/DEV_LOG.md](docs/DEV_LOG.md) | 개발 일지 (기능/이슈/의사결정 기록) |
| [docs/GIT_GUIDE.md](docs/GIT_GUIDE.md) | 브랜치 전략 · 커밋 규칙 |
| [docs/LOCAL_DEV.md](docs/LOCAL_DEV.md) | 로컬 개발 환경 (SSH 터널) |
| [docs/DEPLOY_GUIDE.md](docs/DEPLOY_GUIDE.md) | EC2 초기 배포 절차 |
| [docs/OPS_GUIDE.md](docs/OPS_GUIDE.md) | 운영 (재배포 · 로그 · 서비스 제어) |
| [docs/DB_GUIDE.md](docs/DB_GUIDE.md) | MariaDB 설정 · DBeaver 접속 |
| [docs/KAKAO_AUTH.md](docs/KAKAO_AUTH.md) | 카카오 로그인 흐름 · DB 설계 |
| [docs/WEATHER_IMPLEMENTATION.md](docs/WEATHER_IMPLEMENTATION.md) | 날씨/미세먼지 적재·조합 구현 |
| docs/reference/ | 공모전 공고문 · 제안서 (PDF) |
