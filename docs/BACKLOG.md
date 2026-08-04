# 개선 백로그 (BACKLOG)

> 2026-07-14 프로젝트 점검에서 나온 부족한 부분을 우선순위대로 정리한 목록입니다.
> 하나씩 해결하며 체크하고, 완료 시 날짜·커밋/PR을 기록합니다. (완료 항목은 `docs/DEV_LOG.md`에도 일지 작성)

## 우선순위 1 — 코드 결함 (몇 줄 수정, 즉시 가능)

- [x] **KakaoApiClient 타임아웃 + 네트워크 예외 처리** — ✅ 2026-07-15 완료 (커밋 9d94bcd)
  - 문제: 외부 API 클라이언트 중 유일하게 타임아웃이 없음 (`auth/service/KakaoApiClient.java`). 카카오 장애 시 로그인 요청이 무한 대기.
  - 문제 2: `RestClientResponseException`만 잡아서 네트워크 장애(`ResourceAccessException`)는 500으로 노출.
  - 해결: 다른 클라이언트와 동일하게 연결 3초/읽기 5초 타임아웃 + 네트워크 예외를 `EXTERNAL_API_ERROR`(503)로 변환.

- [x] **500 에러 서버 로그 기록** — ✅ 2026-07-15 완료 (커밋 851aa4f)
  - 문제: `GlobalExceptionHandler`의 catch-all이 스택트레이스를 로그에 안 남김 → 운영 500 원인 추적 불가.
  - 해결: `log.error("unhandled exception", e)` 추가 (응답은 지금처럼 일반 메시지 유지).

## 우선순위 2 — 핵심 기능 공백 (Phase 5 잔여)

- [x] **러닝 기록 저장/조회 API** — ✅ 2026-07-20 완료 (`run/` 도메인, API 4종 — 저장/목록/상세/삭제)
- [ ] **스탬프 / 순위 API** — 자체 DB
- [ ] **관광 API (명소·혼잡도)** — 한국관광공사 OpenAPI 실시간 호출

## 2026-08-03 회의 항목

> 팀 회의에서 나온 요구사항. 백엔드 작업이 있는 것만 추적한다.

- [x] **약관 동의 이력 저장** — ✅ 2026-08-03 완료 (PR #40)
  - `users`에 이용약관·개인정보·위치기반(필수)·마케팅(선택) 동의 시각 기록. 가입 시 `POST /auth/kakao`의 `consents`로 수신.
- [x] **백오피스 (공지·이벤트)** — ✅ 2026-08-03 완료
  - `notice/` 도메인(공지·이벤트 단일 테이블 + `type` 구분), 관리자 CRUD(`/admin/notices`) + 앱 조회(`/notices`). `users.role`(USER/ADMIN) + JWT `role` 클레임으로 접근 제어.
- [ ] **회원 탈퇴 정책 확정** — API(`DELETE /users/me`)는 2026-07-29 완료. 남은 건 정책 문서화 + 앱 확인 플로우.
  - 현재 구현: **즉시 완전 삭제, 유예기간 없음, 카카오 unlink 안 함.** 유예기간을 두기로 하면 설계 변경 필요.
- [ ] **편의시설 상세보기 API** — 판단 보류. 목록 API가 이미 상세 화면에 필요한 필드(이름·구분·주소·전화·이용시간·비상벨·좌표)를 전부 내려주고 있어, 화면 시안이 목록에 없는 정보를 요구하지 않으면 **추가 API 불필요**.
- [ ] **로그인 관련 추가 작업** — 회의 항목 "로그인"의 범위 미확정. 카카오 로그인은 완료 상태이며, 애플 로그인이라면 iOS 심사(가이드라인 4.8) 요건이라 별도 작업 필요.

> 백엔드 작업 없음: 포포 활용처 정리(기획), 개인정보처리방침·위치동의 문서 작성(기획), 백그라운드 위치 권한(OS 권한 — 앱 방침 문서에 사유 명시 필요).

> 프론트 화면 일정에 맞춰 선제공. 상세 원칙은 `docs/DEV_PLAN.md` Phase 5.

## 우선순위 3 — 인프라/운영 (반나절 내외)

- [x] **DB 백업** — ✅ 2026-07-23 완료 (PR #37, 운영 반영·검증 완료)
  - 문제: 백업이 전무. EC2 한 대에 앱+DB → 인스턴스 장애 시 회원·즐겨찾기·러닝 기록 전부 유실.
  - 해결: `scripts/db-backup.sh` — mysqldump→gzip→**비공개** S3 버킷(`poporun-db-backup`) 일일 업로드(root 크론 04:00), 보관 7일(라이프사이클). 절차는 `docs/OPS_GUIDE.md` "DB 백업 / 복원".
  - ⚠️ 기존 `runimages` 버킷은 읽기 공개라 회원정보 노출 위험 → 별도 비공개 버킷으로 확정.

- [x] **외부 헬스체크 모니터링** — ✅ 2026-07-23 완료 (Down/Up 알림 실검증)
  - 문제: 서버가 죽어도 알림이 없음 (심사 기간 무중단 필요).
  - 해결: UptimeRobot 무료 플랜 Keyword 모니터로 `/health`(키워드 `success`)를 5분 간격 감시 → Down/Up 이메일 알림. 설정·검증 이력은 `docs/OPS_GUIDE.md` "외부 헬스체크 모니터링".

## 우선순위 4 — 개발 환경 (여유 있을 때)

- [x] **테스트의 로컬 DB 의존 분리** — ✅ 2026-07-23 완료
  - 문제: `@SpringBootTest` 2개 클래스(테스트 6건)가 SSH 터널(로컬 DB) 없이는 실패 → 전체 테스트를 못 돌리고 배포하는 상황 반복.
  - 해결: H2/Testcontainers 대신 **@WebMvcTest로 전환** — `UserControllerTest`는 웹 슬라이스(DB 미로드)로 재작성(`UserService` 목킹), 가치 낮은 `PopoRunApplicationTests`(contextLoads)는 삭제. `@SpringBootTest` 전면 제거. 테스트 전용 `src/test/resources/application.yml`로 gitignore된 로컬 yml 의존도 제거. 70건 전부 터널 없이 통과.

- [x] **CI (GitHub Actions)** — ✅ 2026-07-23 완료
  - 문제: Phase 2에서 계획만 되고 미실행. PR마다 수동으로 테스트 돌리는 상태.
  - 해결: `.github/workflows/ci.yml` — develop/main 대상 push·PR 시 `./gradlew build`(테스트 포함) 자동 실행. 위 DB 의존 분리 덕에 러너에서 별도 DB 없이 동작.

## 알고 있는 리스크 (조치 불필요, 리마인드)

| 항목 | 상태 |
|------|------|
| 테스트 로그인 API 공개 | 제거가 `DEV_PLAN.md` Phase 6 보안 체크리스트에 등록됨 |
| no-ip 도메인 30일 갱신 | 문서화됨 — 심사 전 갱신 확인 (`DEV_PLAN.md` Phase 2) |
| `ddl-auto: update` 운영 사용 | 공모전 규모에서 수용. 컬럼 rename 시 데이터 유실 주의 |
| DB 비밀번호 단순함 | localhost 전용 접속이라 낮은 위험 |
| Rate limiting 없음 | 공모전 규모에서 과설계로 판단, 보류 |
