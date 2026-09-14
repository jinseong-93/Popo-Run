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
- [x] **스탬프 API** — ✅ 2026-08-31 완료 (`feature/stamp`). 구간 완주 스탬프 — `POST /runs`의 `completed`로 지급하고 같은 응답의 `newStamps`로 **최초 획득분만** 반환, 보유 목록은 `GET /stamps`. `stamp`(마스터)·`user_stamp`(이력) 테이블 신설.
  - 완주 판정은 **앱이 보낸 값을 신뢰**한다. 서버가 거리로 추측하면 GPS 오차 때문에 실제 완주자가 스탬프를 못 받는다.
  - 3km 단위 스탬프도 검토했으나(구간당 3~5개, 총 100개) **완주 뱃지만 먼저** 넣기로 결정. `stamp.type`으로 나중에 추가할 수 있게 열어뒀다.
- [ ] **순위 API** — 자체 DB
- [ ] **관광 API (명소·혼잡도)** — 한국관광공사 OpenAPI 실시간 호출

## 2026-08-03 회의 항목

> 팀 회의에서 나온 요구사항. 백엔드 작업이 있는 것만 추적한다.

- [x] **약관 동의 이력 저장** — ✅ 2026-08-03 완료 (PR #40)
  - `users`에 이용약관·개인정보·위치기반(필수)·마케팅(선택) 동의 시각 기록. 가입 시 `POST /auth/kakao`의 `consents`로 수신.
- [x] **백오피스 (공지·이벤트)** — ✅ 2026-08-03 완료
  - `notice/` 도메인(공지·이벤트 단일 테이블 + `type` 구분), 관리자 CRUD(`/admin/notices`) + 앱 조회(`/notices`). `users.role`(USER/ADMIN) + JWT `role` 클레임으로 접근 제어.
- [ ] **회원 탈퇴 정책 확정** — API(`DELETE /users/me`)는 2026-07-29 완료, 카카오 연결 끊기는 2026-08-13 추가, 재가입 제한(7일)은 2026-08-27 추가. 남은 건 앱 확인 플로우 + 아래 스토어 제출 항목.
  - 현재 구현: **즉시 완전 삭제, 탈퇴 취소 유예기간 없음, 탈퇴 시 카카오 unlink 호출, 탈퇴 후 7일간 재가입 불가.**
  - ✅ **재가입 제한 7일 복구** — 2026-09-11 완료. `WithdrawnUser.REJOIN_COOLDOWN`을 `Duration.ofDays(7)`로 되돌리고 `AuthServiceTest`의 `@Disabled` 3건 해제.
  - ⚠️ **개인정보처리방침에 재가입 제한용 보관 근거를 명시해야 한다** — "탈퇴 회원의 카카오 회원번호를 재가입 제한을 위해 7일간 보관". 기획 작업.
  - 사용자가 탈퇴 없이 **카카오에서만 연결을 끊는 경우**는 미처리(연결 끊기 콜백 미구현). 재로그인 시 카카오가 같은 회원번호를 재부여해 기존 계정으로 붙으므로 기능상 문제는 없음 — 공모전 규모에서 **수용**하기로 결정.
- [ ] **푸시 알림** — 발송 배관 1차 완료 (`feature/push-notification`). **카카오 푸시(bypass)** 경유로 `devices` 토큰에 직접 발송, `PushSender`(@Async best-effort). 현재 트리거는 **이벤트 게시**만. 2026-09-08부터 **동의 게이팅 제거** — `devices`에 토큰이 있으면 전원 발송(수신 거부는 기기 OS 알림 설정). `pushAgreedAt` 컬럼·`consents.push`·`pushAgreed` 삭제. ⚠️ 이벤트 푸시가 광고성 정보면 정보통신망법상 사전 수신동의 필요 여부를 개인정보처리방침 정비 시 확인.
  - 남은 것: **죽은 토큰 정리** — 카카오는 발송 성공 시 200 빈 응답이고 무효 토큰(`BadDeviceToken`/`Unregistered`)은 `return_url` 웹훅으로 비동기 통보한다. 웹훅 엔드포인트(공개, Kakao가 POST)를 만들어 `userId`·`pushToken`으로 `Device` 행을 지워야 한다. 지금은 로그만 남긴다.
  - 남은 것: 트리거 확대(공지·스탬프 등)는 협의 후 `NotificationService`에 연결.
  - 사람 작업: Firebase 프로젝트 + 서비스계정 JSON, APNs .p8 키, **Kakao 콘솔 Push 제품 활성화 + 자격증명 업로드**, 앱 `@react-native-firebase/messaging` + `PUT /users/me/device`. 절차는 `docs/PUSH.md`.

## 스토어 제출 준비 (2026-08-13 정리)

> 앱을 실제 스토어에 제출하기로 확정. 회원 탈퇴 프로세스 점검에서 나온 항목.

- [x] **탈퇴 시 카카오 연결 끊기** — ✅ 2026-08-13 완료 (`feature/kakao-unlink`). 운영 반영 시 `application-prod.yml`에 `kakao.admin-key` 추가 필요.
- [x] **웹 회원탈퇴 페이지** — ✅ 2026-08-26 완료 (`feature/withdraw-page`). `static/withdraw/index.html` — 카카오 로그인 → 확인 → `DELETE /users/me`. 주소는 `https://popo-run.ddns.net/withdraw/`.
  - `kakao.redirect-uri` 고정 문제는 `purpose`(`BACKOFFICE`|`WITHDRAW`) 파라미터로 해결. `GET /auth/kakao/login-url?purpose=`·`POST /auth/kakao/web`이 용도별 redirect_uri를 쓴다.
  - ✅ **수동 작업 완료 (2026-08-28)** — 카카오 콘솔 Redirect URI 등록 + 운영 재배포. 재배포 전에는 `purpose=WITHDRAW`·`BACKOFFICE` 모두 503이었다(운영 jar가 다른 경로에서 빌드돼 gitignore 파일인 `application-prod.yml`의 kakao 키가 통째로 누락). 원인·해결은 `DEV_LOG.md` 2026-08-28 항목 참고.
  - ⚠️ **Play Console 데이터 안전 섹션에 이 주소를 제출**해야 요건이 충족된다.
- [ ] **앱 내 네이티브 탈퇴 화면** — 프론트 작업. Apple은 앱 안에서 탈퇴를 시작할 수 있어야 하며 웹페이지 링크만으로는 불충족. **웹뷰로 감싸지 않는다** — 웹뷰는 앱의 로그인 상태를 물려받지 못해 재로그인이나 토큰 주입 브릿지가 필요한데, 앱은 이미 JWT가 있어 네이티브 호출이 더 단순하다.
- [x] **api_call_log 보관기간·호출 IP** — ✅ 2026-09-01 완료 (`feature/apilog-ip-retention`)
  - **보관기간 30일 삭제 배치** 추가(`ApiCallLogCleanupBatch`, 매일 04:40). 이 배치가 없어 2026-06부터 14만 건이 무기한 쌓여 있었다.
  - **호출 IP 수집 정상화** — Nginx가 `X-Forwarded-For`를 안 붙여 13만 건이 전부 `127.0.0.1`로 기록됐다. Nginx에 헤더 추가 + 앱에 `X-Real-IP` 폴백.
  - ⚠️ **개인정보처리방침에 수집 항목(접속 IP·서비스 이용기록)과 보관기간(30일)을 명시해야 한다** — 기획 작업. 방침의 기간과 `RETENTION_DAYS`가 어긋나면 안 된다.
- [ ] **api_call_log 남은 개인정보 항목** — 요청 본문 마스킹은 `/auth/**`만 적용돼 동작 중(검증 완료). 남은 것 2가지.
  - **응답 본문에 개인정보가 남는다** — `GET /users/me` 응답이 그대로 저장돼 닉네임(온보딩 후엔 이름·이메일까지)이 들어간다. 호출 IP가 정상 수집되면서 결합 식별성이 올라갔다. 해결안: 응답 마스킹 경로 목록에 `/users/me` 추가.
  - **`userId` 컬럼이 없어 탈퇴 시 선별 삭제가 불가능하다.** 30일 배치로 결국 지워지지만, 탈퇴 즉시 파기 원칙과는 어긋난다.
- [x] **`/auth/test-login` 제거** — ✅ 2026-09-11 완료. 엔드포인트·서비스 메서드·백오피스 "개발용 로그인" 버튼·테스트·문서 함께 삭제.
- [x] **테스트 코스 `T-1`~`T-4` 앱 노출 차단** — ✅ 2026-09-11 완료. 삭제 대신 `course.enabled`(신규 컬럼, 기본 true) 도입 — `GET /courses`·`GET /courses/{id}`가 `enabled=false`인 행을 없는 것처럼 취급(목록 제외·상세 404). T-1~T-4를 `enabled=false`로 내려 앱에서 안 보이게 했고, DB 행·GPX·`CourseService.TEST_COURSE_PREFIX` 분기는 **그대로 유지**(나중에 `enabled=true`로 되돌리면 즉시 재노출).
  - 🔄 **2026-09-13 다시 노출** — 앱 출시 전 실기기 테스트를 더 하기로 해 T-1~T-4를 `enabled=1`로 되돌리고 **T-5(양평동~문래동 2.4km 루프)** 추가. ⚠️ **출시 전 `UPDATE course SET enabled = 0 WHERE section_id LIKE 'T-%';`로 다시 숨길 것.**
  - ⚠️ 완전 삭제가 필요해지면(예: 스토어 제출 최종) 예전 계획대로 ① `scripts/test-course.sql` 하단 `DELETE` 2줄 ② `gpx/T-*.gpx` ③ `TEST_COURSE_PREFIX` 분기 되돌리기를 진행.
  - ⚠️ **미세먼지는 서울에서 틀린 값이 나온다** — 에어코리아를 `sidoName=부산`으로만 적재해 최근접 측정소가 부산(화명동 등)으로 잡힌다. 부산 전용 서비스라 의도된 동작이며 고칠 대상이 아니다. 날씨(기상청)는 격자 변환이 전국이라 정상.
- [ ] **편의시설 상세보기 API** — 판단 보류. 목록 API가 이미 상세 화면에 필요한 필드(이름·구분·주소·전화·이용시간·비상벨·좌표)를 전부 내려주고 있어, 화면 시안이 목록에 없는 정보를 요구하지 않으면 **추가 API 불필요**.
- [ ] **로그인 관련 추가 작업** — 회의 항목 "로그인"의 범위 미확정. 카카오 로그인은 완료 상태이며, 애플 로그인이라면 iOS 심사(가이드라인 4.8) 요건이라 별도 작업 필요.

> 백엔드 작업 없음: 포포 활용처 정리(기획), 백그라운드 위치 권한(OS 권한 — 앱 방침 문서에 사유 명시 필요).
>
> **약관·개인정보 처리방침 웹페이지** — ✅ 2026-09-11 게시. `static/legal/index.html`, `{Base URL}/legal` (로그인 없이 열람, 탭 딥링크 `?doc=privacy|location|terms`). 개인정보 처리방침·위치정보 이용약관은 전문 게시, **서비스 이용약관은 제4조까지만** — 제5조 이하(회원 의무·콘텐츠·면책·분쟁) 확정 시 페이지 업데이트 필요. 위 ⚠️ 항목들(재가입 제한 7일 보관 근거, api_call_log IP·30일 보관)이 현재 방침 문안에 반영됐는지 스토어 제출 전 대조.
>
> **고객지원 페이지** — 2026-09-14 추가. `static/support/index.html`, `{Base URL}/support` (로그인 없이 열람). 안내 문구 + 문의 이메일 `poporun.app@gmail.com`·전화 `010-2585-9212`. **App Store Connect의 Support URL**에 이 주소를 넣는다. ⚠️ `/legal` 페이지(개인정보 처리방침 제9조·푸터)의 문의 이메일은 아직 `sudo9100@gmail.com` — 통일할지 결정 필요.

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
| no-ip 도메인 30일 갱신 | 문서화됨 — 심사 전 갱신 확인 (`DEV_PLAN.md` Phase 2) |
| EC2 8080 포트 보안그룹 공개 | ⚠️ 2026-09-11 확인 — Nginx(80/443) 우회해 직접 접근 가능. AWS 콘솔에서 인바운드 제거 필요 (코드로 못 고침) |
| `ddl-auto: update` 운영 사용 | 공모전 규모에서 수용. 컬럼 rename 시 데이터 유실 주의 |
| DB 비밀번호 단순함 | localhost 전용 접속이라 낮은 위험 |
| Rate limiting 없음 | 공모전 규모에서 과설계로 판단, 보류 |
