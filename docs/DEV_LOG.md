# 개발 일지 (DEV_LOG)

> Popo-Run 백엔드 개발 진행상황·이슈를 한 곳에 누적하는 개발 일지입니다.
> **포트폴리오용** — "무엇을 / 왜 / 어떻게 / 결과(+이슈면 원인·해결)"가 드러나게 적습니다.
> 그대로 노션에 옮겨 붙일 수 있도록 마크다운으로 관리합니다.

---

## 📌 기록 규칙

- **최신 항목을 맨 위**에 추가합니다 (역순).
- 의미 있는 단위로만 기록: 기능 추가 · 버그/이슈 해결 · 중요한 의사결정·트레이드오프 · 인프라 변경. (사소한 오타·포맷 변경은 생략)
- 날짜는 **절대표기**(`YYYY-MM-DD`). 가능하면 커밋/PR 번호를 연결.
- 이슈 항목은 **증상 → 원인 → 해결**이 보이게. 포트폴리오에서 "문제 해결 능력"으로 읽히는 핵심 부분.

### 유형(태그) 범례

| 태그 | 의미 |
|------|------|
| `기능` | 새 기능·API 추가 |
| `이슈` | 버그·장애·문제 해결 |
| `리팩토링` | 동작 변경 없는 구조 개선 |
| `인프라` | 배포·DB·CI 등 환경 |
| `문서` | 명세·가이드 정비 |
| `결정` | 설계/방향 의사결정 기록 |

### 항목 템플릿

```markdown
## YYYY-MM-DD — 제목

**유형:** 기능 | 상태: ✅ 완료 / 🔄 진행 중 / ⏸ 보류
**관련:** PR #00, 커밋 0000000, `파일경로`

### 배경 / 문제
(왜 이 작업을 했는지, 어떤 문제가 있었는지)

### 진행 / 해결
(무엇을 어떻게 했는지)

### 결정 · 트레이드오프
(고려한 선택지와 고른 이유 — 선택)

### 결과
(완료 후 상태, 검증 방법)
```

---

# 기록

## 2026-08-27 — 재가입 제한 (탈퇴 후 7일)

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/rejoin-cooldown`, `WithdrawnUser`, `WithdrawalCleanupBatch`, `POST /auth/kakao`, `POST /auth/kakao/check`

### 배경 / 문제
탈퇴 직후 곧바로 재가입하는 것을 막아달라는 요청. 그런데 우리는 탈퇴 시 **`users` 행을 완전 삭제**해서 "이 사람이 언제 탈퇴했는지" 알 방법이 없었다. 뭔가를 남기지 않으면 쿨다운을 걸 수 없는데, 남기는 순간 **"즉시 완전 삭제" 정책과 충돌**한다.

### 진행 / 해결
- `withdrawn_user` 테이블 신설 — **카카오 회원번호와 탈퇴 시각 두 값만** 남긴다. 닉네임·이메일·프로필·기록은 지금처럼 완전 삭제.
- `AuthService.kakaoLogin`의 신규 가입 분기에서 쿨다운 검사 → `REJOIN_BLOCKED`(400).
- `POST /auth/kakao/check` 응답에 `rejoinableAt` 추가 — 제한 중일 때만 내려간다.
- `WithdrawalCleanupBatch` — 매일 04:30(KST) 쿨다운이 끝난 이력 삭제.

### 결정 · 트레이드오프
- **소프트 삭제(users에 `deleted_at`)를 택하지 않았다.** 구현은 더 단순했겠지만 닉네임·이메일·동의이력을 7일 더 보유하게 되고, 모든 조회 쿼리에 `deleted_at IS NULL`을 붙여야 한다. **보관하는 개인정보를 카카오 회원번호 하나로 줄이는 쪽**이 파기 원칙에 맞다.
- **쿨다운이 끝나면 이력도 지운다.** 이게 없으면 "재가입 제한"이라는 명분으로 탈퇴자 식별자를 영구 보유하게 된다. 보관 목적이 사라지면 데이터도 사라져야 한다.
- **가입 가능 여부는 이력 존재가 아니라 시각으로 판단한다.** 배치가 아직 안 돌았어도 7일만 지났으면 가입된다. 배치를 정확성의 전제로 삼지 않는다.
- **쿨다운 검사를 약관 동의 검사보다 앞에 뒀다.** 순서가 반대면 사용자가 약관에 다 동의한 뒤에야 "가입 불가"를 듣는다. 테스트로 순서를 고정했다.
- **기존 회원 로그인은 이력을 조회조차 하지 않는다.** 재가입 후 다시 탈퇴하기 전까지 이력이 남아 있을 수 있어서, 로그인 경로가 영향받지 않는지 테스트로 확인한다.
- **에러 메시지에 날짜를 넣지 않았다.** `ErrorCode`가 정적 문자열이라 동적 메시지를 넣으려면 예외 구조를 바꿔야 한다. **정확한 시각은 `/auth/kakao/check`의 `rejoinableAt`이 주므로**, 안내 문구는 그 값으로 앱이 조립하면 된다.
- `kakaoId`를 해시하지 않고 그대로 저장했다. 조회 키로 써야 해 어차피 동일 함수로 역인덱싱이 가능하고, 7일 후 삭제되며, 그 값만으로는 사람을 특정할 수 없다.

### 결과
- 테스트 7건 추가(차단 / 7일 경과 후 허용 / 약관보다 먼저 / 기존 회원 무영향 / check의 `rejoinableAt` / 쿨다운 종료 / 탈퇴 시 이력 기록) — 전체 **122건 통과**.
- 탈퇴 페이지 문구에 "탈퇴 후 7일이 지나야 다시 가입" 안내 추가.
- ⚠️ **개인정보처리방침에 보관 근거를 명시해야 한다** — 기획 작업으로 남아 있다.

## 2026-08-27 — 카카오 가입 여부 확인 API 추가

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/kakao-check`, `POST /auth/kakao/check`, `AuthService.checkRegistered`

### 배경 / 문제
앱이 카카오 로그인 직후 **약관 동의 화면을 띄울지 바로 로그인시킬지** 정해야 하는데, 그걸 알아낼 방법이 `POST /auth/kakao`를 `consents` 없이 호출해 `CONSENT_REQUIRED`(400)가 오는지 보는 것뿐이었다.

두 가지가 걸렸다 — ① **정상적인 화면 분기를 에러 응답으로 판단**하게 되고, ② **기존 회원이면 그 호출로 로그인까지 되어버린다.** 확인만 하고 싶은 순간에 부작용이 생긴다.

### 진행 / 해결
- `POST /auth/kakao/check` 신설 — `{ accessToken }`을 받아 카카오로 회원번호를 조회하고 `users`에 있는지만 확인해 `{ registered: true|false }`를 반환한다.
- `AuthService.checkRegistered()`는 `@Transactional(readOnly = true)` — 계정을 만들지도, `lastLoginAt`을 갱신하지도 않는다.

### 결정 · 트레이드오프
- **응답을 `registered` 하나로만 뒀다.** 카카오 사용자 정보를 이미 받아오므로 닉네임·프로필 이미지도 같이 줄 수 있지만, 프론트가 요청하지 않은 필드다. 가입 화면에 "OO님 환영합니다"가 필요해지면 그때 추가한다.
- **기존 `POST /auth/kakao`는 그대로 뒀다.** `consents` 없이 호출하면 400이 나는 동작도 유효하다 — 이미 그렇게 붙인 화면이 있을 수 있고, 이 API는 선택지를 하나 더 준 것이다.
- **로그인 부작용이 없다는 점을 테스트로 고정했다.** `save()`·`createToken()`이 호출되지 않는지 검증한다. 나중에 이 메서드에 로그인 로직이 섞여 들어가는 것을 막는다.
- `KakaoLoginRequest`를 재사용하지 않고 `KakaoCheckRequest`를 따로 만들었다. 재사용하면 Swagger에 `consents`·`deviceToken` 같은 무관한 필드가 노출된다.

### 결과
- 테스트 4건 추가(가입됨 / 미가입 / 부작용 없음 / 잘못된 토큰 전파) — 전체 **115건 통과**.
- 명세는 `docs/API_SPEC.md` + `/docs/` + `docs/KAKAO_AUTH.md`에 권장 흐름도와 함께 반영.

## 2026-08-26 — 실기기 테스트용 서울 코스(T-1·T-2) 추가

**유형:** 인프라 | 상태: ✅ 완료 (운영 반영) · ⏳ 제출 전 제거 예정
**관련:** `scripts/test-course.sql`, `gpx/T-1.gpx`, `CourseService`, `CourseRepository`

### 배경 / 문제
개발팀은 서울에 있는데 코스 데이터가 **부산 갈맷길뿐**이라, 앱을 들고 실제로 뛰면서 GPS 추적·코스 따라가기를 확인할 방법이 없었다. 러닝 앱에서 지도와 경로 이탈은 **책상에서 검증되지 않는 종류의 기능**이다.

### 진행 / 해결
- 네이버지도로 뽑은 GPX 2개를 그대로 넣었다. 기존 `GpxParser` 정규식에 전부 매칭돼 파서는 손대지 않았다.
  - `T-1` **거여동 위례둘레** — 5.32km 루프, 341점, 누적상승 49m
  - `T-2` **올림픽공원** — 3.31km 루프, 172점, 누적상승 20m
- `course` + `course_track` 행을 넣는 `scripts/test-course.sql` 생성.
- **`refreshCourses()`가 테스트 코스를 지우지 않도록 수정** — 이게 없으면 다음 날 05시에 사라진다.

### 결정 · 트레이드오프
- **좌표를 직접 만들지 않고 네이버지도 GPX를 받아 썼다.** 지도에서 점을 찍어 만든 좌표는 보행로에서 수십 미터씩 어긋나, 정작 확인하려는 "경로를 제대로 따라가는가"를 검증할 수 없다. 실측 GPX여야 의미가 있다.
- **자르지 않고 통째로 썼다.** 둘 다 출발·도착이 같은 지점(3~5m 차)인 루프라 뛰고 돌아오기 좋다. 서울둘레길 한 코스(10km+)를 잘라 쓰는 것보다 낫다.
- **길이가 다른 코스 2개를 뒀다.** 3.3km(올림픽공원)는 한 번 돌며 빠르게 확인하는 용도, 5.3km(위례둘레)는 좀 더 긴 러닝과 고도 변화를 보는 용도다. 접두사 방식이라 코스를 늘려도 코드는 그대로다.
- **`deleteAllInBatch()` → `deleteBySectionIdNotLike("T-%")`.** 접두사로 구분하는 방식이 가장 단순하고, 제출 전 지울 때 무엇을 지워야 하는지가 코드에 그대로 드러난다. 별도 플래그 컬럼이나 프로파일 분기는 과했다.
- **`T-1` 코스 행은 코드로 seed하지 않고 SQL로 넣었다.** `ApplicationRunner`를 하나 더 만들면 `PublicDataBatch`의 `count() == 0` 검사와 실행 순서가 얽혀, **빈 DB에 갈맷길이 안 들어가는 버그**가 생긴다. 운영 코드 변경은 1줄로 끝내는 편이 안전했다.
- **GPX는 리포에 커밋했다.** 빈 DB에서 `TrackDataLoader`가 자동으로 트랙을 적재하고, 좌표 출처도 남는다.

### 결과
- 운영 반영 완료 — `GET /courses` 25개(갈맷길 23 + T-1·T-2), 상세·트랙 모두 정상.
- 테스트 1건 추가(갱신 시 테스트 코스 보존) — 전체 **111건 통과**.
- **날씨는 자동으로 채워진다** — `refreshWeather()`가 `course_track`을 읽어 격자를 만들므로 다음 정시 배치(매시 20분)에 서울 격자가 포함된다. 기상청 격자 변환은 전국이라 값도 정확하다.
- **미세먼지는 서울에서 틀린 값이 나온다** — 에어코리아를 `sidoName=부산`으로만 적재해 최근접 측정소가 부산으로 잡힌다(화명동 등). **부산 전용 서비스라 의도된 동작**이고, 이 테스트 코스 때문에 전국을 적재하는 것은 배보다 배꼽이 크다. 현장 테스트 때 미세먼지 값은 무시하면 된다.
- 편의시설(화장실·주차장)은 갈맷길 데이터라 서울에선 0건이다. 이것도 정상.
- ⚠️ **제출 전 제거 대상** — `BACKLOG.md`에 지울 것 3가지를 적어뒀다.

## 2026-08-26 — 웹 회원탈퇴 페이지 (스토어 제출 요건)

**유형:** 기능 | 상태: ✅ 완료 (카카오 콘솔 등록 후 동작)
**관련:** `feature/withdraw-page`, `static/withdraw/index.html`, `auth/service/KakaoOAuthClient`, `GET /auth/kakao/login-url`, `POST /auth/kakao/web`

### 배경 / 문제
Google Play는 **앱 설치 없이 접근 가능한 계정 삭제 URL**을 요구하고, 그 주소를 Play Console 데이터 안전 섹션에 제출해야 한다. `DELETE /users/me`는 2026-07-29에, 카카오 연결 끊기는 2026-08-13에 이미 끝나 있었지만 **웹에서 그 API에 도달할 방법이 없었다.**

막고 있던 건 하나였다 — `kakao.redirect-uri`가 설정값 **하나로 고정**(`/backoffice/`)이라, 탈퇴 페이지에서 카카오 로그인을 시작해도 로그인 후 백오피스로 돌아와 버린다.

### 진행 / 해결
- **`purpose` 파라미터 도입** — `KakaoLoginPurpose`(`BACKOFFICE` | `WITHDRAW`) enum을 만들고, `GET /auth/kakao/login-url?purpose=`와 `POST /auth/kakao/web`의 body에 받는다. `KakaoOAuthClient`가 이 값으로 redirect_uri를 골라 **인가 URL 생성과 토큰 교환 양쪽에 같은 값**을 쓴다.
- **`static/withdraw/index.html` 신설** — 3단계(안내 → 카카오 로그인 후 최종 확인 → 완료). 삭제되는 데이터를 먼저 명시하고, 확인 체크박스를 켜야 탈퇴 버튼이 활성화된다.
- `WebConfig` 포워딩 + `SecurityConfig` permitAll 2줄 (`/notice`·`/backoffice`와 같은 패턴).

### 결정 · 트레이드오프
- **새 엔드포인트를 만들지 않고 기존 웹 로그인에 `purpose`를 붙였다.** PR #51(앱 인가 코드 방식)은 **가입 분기까지 달라서** 엔드포인트를 새로 팠지만, 탈퇴는 `redirect_uri`만 다르고 나머지가 완전히 같다. 엔드포인트를 2개 더 만들면 로직이 거의 중복된다. 그 PR에서 실제로 가져온 건 **redirect_uri를 용도별로 분리하는 구조**뿐이다.
- **`purpose` 기본값을 `BACKOFFICE`로 뒀다.** 백오피스는 `{ code }`만 보내는 기존 코드를 그대로 쓴다 — 프론트·백오피스 어느 쪽도 손대지 않았다. record의 compact constructor에서 null을 채우고, 기본값이 깨지면 백오피스 로그인이 죽으므로 그걸 지키는 테스트를 따로 뒀다.
- **미가입자는 `NOT_A_MEMBER`(400)로 거부한다.** 백오피스에서 온 정책을 그대로 물려받았는데, 탈퇴에서도 맞는 동작이다 — **가입한 적 없는 계정은 지울 것도 없다.** 여기서 가입시키고 곧바로 지우는 건 말이 안 된다.
- **JWT를 localStorage에 저장하지 않는다.** 백오피스는 작업 세션이라 저장하지만, 탈퇴는 **한 번 쓰고 버리는 플로우**다. 공용 기기에 토큰을 남기지 않는 편이 안전하고, 새로고침하면 처음부터 다시 하는 것이 이 화면에서는 오히려 옳다.
- **앱 내 탈퇴 화면을 이 페이지로 대체하지 않는다.** Apple은 앱 안에서 탈퇴를 시작할 수 있어야 하는데, WebView로 감싸면 앱의 로그인 상태를 물려받지 못해 사용자가 카카오 로그인을 다시 해야 한다. 앱은 이미 JWT가 있으니 네이티브에서 `DELETE /users/me`를 바로 부르는 게 단순하다. 이 판단은 2026-08-13 백로그에 적어둔 것과 같고, 명세(`API_SPEC`·`/docs/`)에도 명시했다.

### 결과
- 테스트 4건 추가(탈퇴용 redirect_uri로 교환 / 탈퇴도 미가입 거부 / 용도별 인가 URL / `purpose` 기본값) — 전체 **110건 통과**.
- **남은 수동 작업:** 카카오 콘솔에 Redirect URI `https://popo-run.ddns.net/withdraw/` 등록 → 운영 `application-prod.yml`에 `kakao.withdraw-redirect-uri` 추가 → 재배포. **등록 전에는 카카오가 인가 단계에서 거부**한다.
- Play Console 데이터 안전 섹션에 제출할 주소가 확보됐다.

## 2026-08-18 — 공지·이벤트 본문 에디터 + 앱용 뷰 페이지

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/notice-editor`, `static/backoffice/index.html`, `static/notice/index.html`, `NoticeService`

### 배경 / 문제
공지·이벤트 본문이 평문 `textarea`라 대표 이미지 1장 외에는 서식을 넣을 방법이 없었다. 2026-08-06 이미지 업로드 작업 때 "에디터·마크업 렌더링·앱 파서까지 필요하다"며 범위에서 뺐던 리치 텍스트가 실사용에서 다시 요구됐다.

제약이 하나 붙었다 — **앱은 수정하지 않는다.** 앱에 마크다운/HTML 렌더러를 추가할 여력이 없다는 조건이었다.

### 진행 / 해결
- **백오피스 에디터** — `textarea` → `contenteditable` + 최소 툴바(굵게·목록·링크·이미지·서식 지우기). 본문 이미지는 기존 `POST /admin/notices/image`를 그대로 재사용해 받은 URL을 커서 위치에 삽입한다. 붙여넣기는 `insertText`로 가로채 **글자만** 들어가게 했다.
- **앱용 뷰 페이지** — `static/notice/index.html` 신설. `/notice/?id={noticeId}`로 열면 `GET /notices/{id}`를 fetch해 제목·기간·대표 이미지·본문을 렌더한다. **앱은 WebView로 이 주소를 열기만** 하면 된다.
- **저장 시 XSS 필터링** — jsoup `Safelist.basicWithImages()` 화이트리스트로 `script`·이벤트 핸들러 등 실행 가능한 것을 제거한다.

### 결정 · 트레이드오프
- **뷰 페이지를 새 컨트롤러·템플릿 엔진 없이 정적 HTML + fetch로 만들었다.** `GET /notices/{id}`가 이미 공개(permitAll)라 서버가 HTML을 조립할 이유가 없었고, `/backoffice/`·`/docs/`와 같은 기존 패턴이라 Thymeleaf 같은 의존성이 늘지 않는다. 추가된 건 `WebConfig` 포워딩과 `SecurityConfig` permitAll 두 줄뿐.
- **에디터에 라이브러리를 넣지 않았다.** Quill·Toast UI 등은 CDN 금지 방침(2026-08-05 카카오 SDK 제거) 때문에 200KB짜리를 `static/`에 직접 넣어야 하는데, 관리자 한두 명이 굵게·목록·이미지만 쓰는 용도에는 과하다. `contenteditable` + `execCommand`는 표준에서 폐기됐지만 모든 브라우저가 여전히 지원한다.
- **본문을 `white-space: pre-wrap`으로 렌더한다.** 기존 게시물은 평문이라 HTML로 그리면 줄바꿈이 사라진다. pre-wrap이면 **평문 줄바꿈과 HTML 태그가 함께 살아** 마이그레이션 없이 두 형식이 섞여 있어도 된다.
- **sanitize를 넣었다.** 작성자가 ADMIN뿐이라 위험 자체는 낮지만, 저장된 HTML이 앱 WebView에서 그대로 실행되는 구조라 스토어 제출 전 지적받기 좋은 지점이다. 화이트리스트 방식이라 서식 태그는 남고 실행 가능한 것만 걸러진다.
- **본문 이미지는 대표 이미지 업로드 API를 재사용**했다. 새 엔드포인트를 만들 이유가 없었다. 다만 2026-08-06에 적어둔 대로 업로드 후 저장하지 않고 나가면 S3에 고아 객체가 남는 건 그대로다.

### 결과
- 테스트 3건 추가(script 제거 / 이벤트 핸들러 제거·서식 유지 / 수정 시에도 필터링) — 전체 **106건 통과**.
- **API 계약은 그대로**(`content: String`). 다만 값이 HTML이 됐다는 점과 뷰 페이지 주소를 `docs/API_SPEC.md`·`/docs/`에 명시했다.
- 앱이 할 일은 `/notice/?id=N`을 WebView로 여는 화면 하나뿐이다.

## 2026-08-18 — 앱 카카오 로그인 방식: SDK vs 인가 코드 (SDK 유지로 결론)

**유형:** 결정 | 상태: ✅ 결론 (SDK 방식 유지, 서버 변경 없음)
**관련:** PR #51 (closed), `POST /auth/kakao`, `docs/KAKAO_AUTH.md`

### 배경 / 문제
프론트에서 카카오 REST API 문서를 근거로 **인가 코드 방식**으로 로그인을 붙이자는 요청이 왔다. 이유는 "**프론트가 카카오 액세스 토큰을 직접 취급하는 게 보안상 꺼려진다**"는 것. 우리 서버는 앱이 SDK로 받은 액세스 토큰을 보내는 방식(`POST /auth/kakao`)으로 이미 완성돼 있었다.

### 검토 과정
1. **카카오 공식 문서 확인** — REST API 방식 문서 첫머리에 "PC 및 모바일 웹에서 사용하기 적합한 방식"이라고 명시돼 있고, 네이티브 앱(Android·iOS)은 **전담 SDK 문서가 따로** 있다. 즉 프론트가 보던 문서는 웹용이었다.
2. **양쪽이 동의한 지점** — 토큰 교환(`POST /oauth/token`)은 반드시 서버가 해야 한다. 우리 카카오 앱은 client secret이 켜져 있어 앱에 심으면 유출된다. 이건 카카오 문서의 시퀀스 다이어그램에서도 "서비스 서버"가 주체로 그려져 있다.
3. **인가 코드 방식 구현 착수·완료** (PR #51) — 기존 백오피스 웹 로그인이 미가입자를 거부하고 `redirect-uri`가 하나로 고정돼 있어 앱에 그대로 쓸 수 없었기에, `redirect_uri` 용도별 분리 + 앱용 엔드포인트 2개를 만들었다. 테스트 107건 통과.
4. **되짚은 반론** — 프론트는 어느 방식이든 **우리 JWT를 저장·사용한다.** "토큰을 안 만진다"는 성립하지 않고, 정확히는 "카카오 계정 자격증명은 안 만진다"가 맞다. 그런데 SDK 방식에서도 카카오 토큰은 **로그인 순간 서버로 넘기고 버리면 그만**이라 보관하지 않는다. 명분의 실익이 작았다.
5. **대가는 컸다** — 인가 코드 방식은 WebView라 **카카오톡 간편로그인이 불가**하고 매번 카카오 아이디·비밀번호를 입력해야 한다. 국내 카카오톡 설치율을 감안하면 실사용자 대부분이 손해를 본다.
6. 최종적으로 프론트가 "액세스 토큰을 보낼 테니 검증하고 JWT만 달라"로 정리 → **기존 SDK 방식 그대로** 확정.

### 결정 · 트레이드오프
- **네이티브 앱은 SDK가 표준이다.** 카카오가 플랫폼별로 SDK와 문서를 나눠 제공하는 이유가 그것이고, 앱에서 웹 방식을 쓰는 건 동작은 하되 비표준 조합이다.
- **보안 명분과 UX 비용을 비교했다.** 카카오 토큰이 앱을 한 번 스쳐 가는 위험을 없애는 대가로 간편로그인을 포기하는 것은 비용 대비 이득이 없다고 판단했다.
- **PR #51은 머지하지 않고 닫았다.** 쓰지 않을 엔드포인트를 미리 넣어두는 것은 추측성 코드다. 다만 **`redirect_uri` 용도별 분리 구조는 웹 회원탈퇴 페이지**(스토어 제출 필수 항목)에 그대로 필요하므로, 그때 이 PR의 diff를 참고한다. 닫힌 PR도 diff는 계속 조회된다.

### 결과
- **서버 변경 없음.** `POST /auth/kakao`가 그대로 유효해 재배포도 불필요.
- 브랜치·설정 정리 완료(`kakao.app-redirect-uri` 제거).
- **부수적으로 정리된 사실 2가지:**
  - **카카오 앱은 백엔드가 만든 것으로 통일해야 한다.** 프론트가 다른 앱 키를 보내왔는데, 앱이 다르면 `kakaoId`(카카오 회원번호)가 다르게 부여돼 기존 가입자 매칭과 탈퇴 unlink가 모두 깨진다. 앱에 넣을 것은 **네이티브 앱 키**이고, 콘솔에 플랫폼(Android 패키지명·키 해시 / iOS 번들 ID) 등록이 필요하다.
  - **리프레시 토큰이 없다는 점이 드러났다.** 프론트가 "만료되면 리프레시로 자동 연장"을 전제로 설계하려 했으나 현재는 JWT 단일 토큰(30일)이고 만료 시 재로그인뿐이다. 도입 여부는 **미결**.

## 2026-08-13 — 회원 탈퇴 시 카카오 연결 끊기(unlink) 추가

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/kakao-unlink`, 커밋 d9533bd, `auth/service/KakaoApiClient`, `user/service/UserService`

### 배경 / 문제
앱을 실제 스토어에 제출하기로 확정되면서 회원 탈퇴 프로세스를 다시 점검했다. 2026-07-29에 `DELETE /users/me`로 우리 데이터는 완전 삭제하도록 만들었지만, **카카오 연결 끊기는 당시 범위에서 제외**했었다(그 일지 참조). 그 결과 탈퇴한 사용자의 카카오 계정에는 여전히 우리 앱이 '연결된 서비스'로 남아 있었다. 카카오 로그인 검수에서 지적될 수 있고, 사용자 입장에서도 "탈퇴했는데 왜 남아있냐"는 혼란을 준다.

### 진행 / 해결
- `KakaoApiClient.unlink(kakaoId)` 추가 — `POST /v1/user/unlink`를 **어드민 키**(`Authorization: KakaoAK {admin-key}`) + `target_id_type=user_id`, `target_id={kakaoId}`로 호출.
- `UserService.deleteMe`에서 S3 이미지 정리 직후, 계정 삭제 직전에 호출.
- 설정 `kakao.admin-key` 추가(기본값 빈 문자열). 운영/로컬은 gitignore된 `application-{prod,local}.yml`에 넣는다.

### 결정 · 트레이드오프
- **어드민 키 방식 채택.** 탈퇴 시점에는 사용자의 카카오 액세스 토큰이 없다(앱이 로그인 때만 보내고 서버는 보관하지 않음). 토큰을 보관하도록 바꾸면 저장·갱신·유출 리스크가 생기므로, 우리가 이미 가진 `kakaoId`를 `target_id`로 지정하는 어드민 키 방식이 단순하고 안전하다.
- **실패해도 탈퇴는 계속 진행.** 카카오 장애로 탈퇴가 막히면 "탈퇴는 언제나 가능해야 한다"는 스토어 요건을 못 지킨다. 기존 `imageS3Uploader.deleteIfOwned`와 같은 방침으로, 실패는 경고 로그만 남긴다.
- **어드민 키 미설정이면 건너뛴다.** CI·테스트 환경에 시크릿을 넣지 않아도 탈퇴가 정상 동작해야 하므로, `KakaoOAuthClient`의 `requireConfig`처럼 예외를 던지는 대신 경고 후 통과시킨다.

### 결과
- `UserServiceTest` 갱신: 탈퇴 시 `unlink(kakaoId)` 호출 검증 + 없는 유저면 호출하지 않음 검증. 전체 **103건 통과**.
- **이슈(별건): 한글 경로에서 로컬 테스트가 전부 실패.** 증상 — 모든 테스트 클래스가 `ClassNotFoundException`. `.class` 파일은 정상 생성되는데 Gradle 테스트 워커가 로드하지 못함. 원인 — 프로젝트 경로에 한글(`김진성`)이 포함되어 워커 JVM이 클래스패스를 못 읽음(`clean`·`-Dfile.encoding` 모두 무효). 확인 — 변경을 stash한 순수 develop에서도 동일하게 실패해 **기존 환경 문제**임을 확인했고, ASCII 경로로 clone해 실행하니 103건 전부 통과. 근본 해결(프로젝트를 ASCII 경로로 이동)은 별도 과제로 남김. CI(GitHub Actions)는 ASCII 경로라 영향 없음.
- 명세는 `docs/API_SPEC.md` + `/docs/` 갱신.

## 2026-08-10 — 이벤트 기간을 날짜 단위로 변경 + 백오피스 목록 버튼 정리

**유형:** 리팩토링 | 상태: ✅ 완료
**관련:** `feature/notice-date-and-detail`, `notice/`, `static/backoffice/index.html`

### 배경 / 문제
- 이벤트 기간(`startAt`·`endAt`)이 `LocalDateTime`이라 백오피스에서 **시·분까지 입력**해야 했다. 실제로는 "8월 1일 ~ 8월 31일"처럼 날짜 단위면 충분한데, 입력할 때마다 의미 없는 시각을 정해야 하는 마찰이 있었다.
- 목록의 버튼이 `수정`이었는데, 실제 동작은 상세를 불러와 폼에 채운 뒤 고쳐 저장하는 흐름이다. **상세 조회 + 수정**을 겸하므로 라벨과 동작이 어긋났다.

### 진행 / 해결
- `Notice` 엔티티·DTO 4종의 `startAt`·`endAt`을 `LocalDateTime` → **`LocalDate`**. 응답은 `yyyy-MM-dd`로 나간다.
- 백오피스: `<input type="datetime-local">` → `<input type="date">`, 목록의 기간 표시도 날짜만. 서버 `LocalDate`와 형식이 같아 **변환 함수(`toIso`·`toInput`)가 불필요해져 제거**했다.
- 목록 버튼 `수정` → **`상세`**(`openEdit` → `openDetail`), 폼 제목도 "게시물 수정" → "게시물 상세". 동작은 그대로(열어서 고치고 저장)이며 라벨이 실제 흐름과 맞게 정리됐다.
- 필드명은 `startAt`·`endAt` 유지 — 타입만 바뀌었고, 이름까지 바꾸면 명세·프론트 계약이 함께 흔들려 변경 범위가 커진다.

### 결과
- 테스트 103건 유지·통과.
- ⚠️ **운영 DB 수동 작업 필요** — `ddl-auto: update`는 기존 컬럼의 타입을 바꾸지 않는다. `notice.start_at`·`end_at`이 `datetime`으로 남아 있어도 MariaDB가 암묵 변환해 동작은 하지만, 스키마를 맞추려면 `ALTER TABLE notice MODIFY start_at DATE, MODIFY end_at DATE;`가 필요하다. 현재 게시물이 없어 데이터 손실 위험도 없다.

## 2026-08-06 — 공지·이벤트 대표 이미지 업로드

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/notice-image-upload`, `common/s3/ImageS3Uploader`, `POST /admin/notices/image`

### 배경 / 문제
공지·이벤트의 `imageUrl`이 **문자열 필드일 뿐**이라, 관리자가 이미지를 올릴 방법이 없었다. 백오피스 화면에도 URL 입력칸만 있어 "어딘가에 이미 올라간 이미지 주소"를 직접 붙여넣어야 했다. 백오피스 1차 구현 때 범위에서 뺐던 부분인데 실사용에서 바로 걸렸다.

### 결정 · 트레이드오프
- **기존 프로필 이미지 업로더를 일반화해 재사용** — `user/service/ProfileImageS3Uploader`를 `common/s3/ImageS3Uploader`로 옮기고 키 경로(`profile/{userId}` · `notice`)를 파라미터로 뺐다. 검증(jpg·png·webp)·교체 삭제·실패 처리가 이미 검증된 코드라 복제할 이유가 없었고, 두 도메인이 실제로 쓰므로 추측성 추상화도 아니다. 공용이 됐으니 위치도 `user/`가 아닌 `common/`이 맞다.
- **업로드를 게시물 저장과 분리** (`POST /admin/notices/image` → URL 반환) — 작성 중에도 이미지를 올려 미리보기를 볼 수 있고, 등록/수정 두 경로에 각각 멀티파트를 붙이지 않아도 된다. 대신 업로드 후 저장하지 않으면 S3에 고아 객체가 남는다.
- **게시물 삭제 시 이미지 자동 삭제 안 함** — 같은 URL을 다른 게시물이 참조할 수 있어 잘못 지우는 쪽이 더 위험하다. 고아 객체는 용량이 작아 수용.
- **대표 이미지 1장만** — 본문 중간 삽입(리치 텍스트)은 에디터·마크업 렌더링·앱 파서까지 필요해 범위에서 제외.

### 진행 / 해결
- `POST /admin/notices/image`(ADMIN, multipart) — S3 `notice/{uuid}.{ext}`에 저장하고 URL 반환.
- 백오피스 폼: URL 텍스트칸 → **파일 선택 + 미리보기 + 제거** 버튼으로 교체. 선택 즉시 업로드하고 hidden input의 URL을 원본으로 삼는다. 업로드 중 버튼 비활성화, 401/403은 기존 로그인 관문 처리로 연결.
- 멀티파트 요청은 `Content-Type`을 브라우저가 정해야 해서(boundary) 헤더를 직접 넣지 않는 별도 `apiUpload` 함수로 분리.

### 결과
- 테스트 **103건 통과**(업로드 1건 추가). 기존 프로필 이미지 테스트는 경로 파라미터 방식으로 이관.
- ⚠️ S3 버킷(`runimages`)은 읽기 공개 — 공지·이벤트 이미지는 앱에 공개 노출되는 성격이라 적합(회원 데이터가 들어가는 DB 백업 버킷과는 분리돼 있음).

## 2026-08-05 — 백오피스 카카오 로그인 오류 (SDK v2에는 팝업 로그인이 없음)

**유형:** 이슈 | 상태: ✅ 해결 (REST API 키 설정 후 사용 가능)
**관련:** `fix/kakao-web-oauth`, `KakaoOAuthClient`, `AuthController`, `static/backoffice/index.html`

### 증상
백오피스 화면에서 "카카오로 로그인"을 누르면 콘솔에
`Uncaught TypeError: Kakao.Auth.login is not a function` — 로그인 자체가 시작되지 않음.

### 원인
**카카오 JavaScript SDK v2에서 `Kakao.Auth.login()`이 제거**됐는데 v1 API를 그대로 쓴 것. SDK 파일(2.7.4)을 받아 확인해보니 `authorize`·`getAccessToken`·`setAccessToken`·`logout`만 있고 `login`은 없었다. v1의 팝업 로그인(success/fail 콜백)은 v2에서 **인가 코드 리다이렉트 방식으로 일원화**됐다.

### 진행 / 해결
인가 코드 방식은 코드→액세스 토큰 교환에 **REST API 키**가 필요하고, 이건 브라우저에 두면 안 되므로 서버 경로를 신설했다.

- `KakaoOAuthClient` — 인가 페이지 URL 생성 + 인가 코드를 액세스 토큰으로 교환(`kauth.kakao.com/oauth/token`). 다른 외부 클라이언트와 동일하게 연결 3초/읽기 5초 타임아웃, HTTP 에러는 `INVALID_KAKAO_TOKEN`, 네트워크 장애는 `EXTERNAL_API_ERROR`로 변환.
- `GET /auth/kakao/login-url` — 브라우저를 보낼 카카오 URL을 **서버가 생성**해 REST API 키가 프론트에 노출되지 않게 함.
- `POST /auth/kakao/web` — 인가 코드 → 토큰 → 유저 조회 → JWT. 앱용 `POST /auth/kakao`와 달리 **가입시키지 않고** 미가입이면 `NOT_A_MEMBER`(400).
- 화면: 카카오 SDK `<script>` 자체를 제거(외부 의존 감소). 로그인 → `login-url` 조회 → 리다이렉트 → 돌아온 `?code=` 를 잡아 교환. 인가 코드는 1회용이라 처리 직후 `history.replaceState`로 주소창에서 지워 새로고침 시 재사용 오류를 막았다.

### 결정 · 트레이드오프
- **인가 코드 교환을 서버에서** — 브라우저에서 직접 토큰 엔드포인트를 호출하는 방법도 있으나 REST API 키가 노출되고 CORS도 불안정. 서버 경유가 표준이고 안전하다.
- **설정이 비어 있어도 서버는 기동** — `@Value` 기본값을 빈 문자열로 두고, 실제로 웹 로그인을 시도할 때만 `KAKAO_WEB_LOGIN_NOT_CONFIGURED`(503)를 던진다. 키 설정 전에 배포해도 다른 API와 앱에 영향이 없다.
- 카카오 JavaScript 키는 더 이상 쓰지 않아 화면에서 제거 — 웹 로그인이 REST 키 기반으로 바뀌었기 때문.

### 결과
- `AuthServiceTest`에 2건 추가(가입 회원 JWT 발급 · 미가입 거부 시 `save` 미호출) — 전체 **102건 통과**.
- 남은 수동 설정: `application-prod.yml`의 `kakao.rest-api-key` 입력 + 카카오 콘솔에 **Redirect URI** `https://popo-run.ddns.net/backoffice/` 등록. 절차·증상별 원인은 `docs/OPS_GUIDE.md`.

## 2026-08-04 — 백오피스 웹 화면 (백엔드가 서빙하는 정적 HTML)

**유형:** 기능 | 상태: ✅ 완료 (카카오 콘솔 설정 후 사용 가능)
**관련:** `feature/backoffice-web`, `static/backoffice/index.html`, `WebConfig`, `SecurityConfig`

### 배경 / 문제
백오피스는 앱이 아니라 **웹으로만** 쓸 것이라, API만으로는 실사용이 어려움(매번 Swagger에서 JSON을 손으로 작성해야 함). 별도 웹 프로젝트를 만들지 않고 백엔드 서버만으로 화면을 제공할 수 있는지가 관건.

### 결정 · 트레이드오프
- **정적 HTML + 바닐라 JS를 Spring Boot가 서빙** — 이미 `/docs/` 명세 페이지가 같은 방식으로 돌고 있어 검증된 패턴. Thymeleaf 같은 템플릿 엔진은 의존성이 늘고 세션 인증이 필요해져 stateless JWT 구조와 충돌하므로 배제. 같은 오리진이라 CORS 문제도 없음.
- **화면 경로를 `/admin/`이 아니라 `/backoffice/`로 분리** — `/admin/**`은 `hasRole("ADMIN")`인데, 브라우저가 주소창으로 페이지를 열 때는 `Authorization` 헤더를 붙일 수 없어 HTML 자체가 401이 남. 화면(공개)과 데이터(ADMIN)를 경로로 분리해야 동작함. 페이지는 껍데기일 뿐이라 공개돼도 안전.
- **로그인은 카카오 JavaScript SDK** — 검토한 대안: (a)JWT 수동 붙여넣기 — 백엔드 변경 0이지만 `test-login` 제거 후 토큰을 앱에서 꺼내와야 해 번거로움, (b)관리자 ID/PW — 인증 경로가 하나 더 늘고 비밀번호 저장까지 필요해 과설계. 웹에서 자연스럽게 로그인되고 심사 시 보기에도 제대로 된 화면이 되는 (c)카카오 웹 로그인을 택함.
- **JavaScript 키는 HTML에 하드코딩** — 카카오 JS 키는 웹에 노출되는 것이 정상이고(모든 카카오 웹 로그인 페이지가 그러함), 보안은 콘솔에 등록한 **도메인 제한**으로 이뤄짐. 서버 설정으로 주입하려면 템플릿 엔진이 필요해져 배보다 배꼽이 큼.

### 진행 / 해결
- `static/backoffice/index.html` 단일 파일 — 로그인, 목록(분류 필터·게시/초안 표시), 등록/수정 폼, 삭제. `/docs/` 페이지의 CSS 변수·다크모드 대응을 재사용해 같은 제품처럼 보이게 함.
- `WebConfig`에 `/backoffice` → `index.html` 포워딩, `SecurityConfig`에 `/backoffice/**` permitAll 추가(`/docs`와 동일 패턴).
- **XSS 방지** — 게시물 제목·본문을 `innerHTML`이 아니라 `textContent`로 렌더링. 관리자가 입력한 값이라도 스크립트가 실행되지 않게.
- 401/403은 화면에서 자동으로 로그아웃 처리하고 원인을 안내 — "권한 부여 후 **재로그인**"을 놓쳐 계속 403이 나는 상황을 화면에서 바로 알 수 있게 함.
- 카카오 JS 키가 비어 있으면 "⚙️ 설정이 필요합니다" 카드와 함께 로그인 버튼을 비활성화 — 설정 누락 시 원인 모를 실패 대신 할 일을 알려줌.

### 결과
- 테스트 100건 유지·통과(화면은 정적 리소스라 테스트 대상 아님, 시큐리티 경로 변경으로 인한 회귀 없음 확인).
- **사용 전 카카오 콘솔 설정 2가지 필요**: JavaScript 키를 `KAKAO_JS_KEY`에 입력, 웹 플랫폼에 `https://popo-run.ddns.net` 도메인 등록. 절차는 `docs/OPS_GUIDE.md` "백오피스 접속" 참고.

## 2026-08-03 — 백오피스(공지·이벤트) + 관리자 권한(role) 도입

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/admin-notice`, `notice/` 신규 도메인, `user/entity/UserRole`, `auth/jwt/`, `config/SecurityConfig`

### 배경 / 문제
회의에서 나온 "백오피스(공지, 이벤트 등록 등)" 항목. 앱에 공지·이벤트를 노출하려면 등록 수단이 필요한데 관리자 개념 자체가 코드에 전혀 없었음(Role·공지 엔티티·어드민 인증 모두 0). 범위는 협의 결과 **관리자 API까지**(관리 화면은 별도).

### 결정 · 트레이드오프
- **공지와 이벤트를 한 엔티티(`notice`)로 통합하고 `type`(NOTICE/EVENT)으로 구분.** 제목·본문·게시여부·작성일이 전부 겹치고 목록 화면도 같은 모양이라, 두 도메인으로 쪼개면 컨트롤러·서비스·리포지토리가 통째로 복제됨. 이벤트만 쓰는 기간(`startAt`/`endAt`)·이미지(`imageUrl`)는 nullable로 둠.
- **관리자 인증은 `users.role` + JWT 클레임.** 별도 어드민 계정 시스템(ID/PW 로그인)은 이 규모에서 과설계라 배제. 관리자 지정은 DB에서 수동 UPDATE 1회.
  - 트레이드오프: role을 JWT에 담으면 **권한 변경이 토큰 만료 전까지 반영되지 않음**(재로그인 필요). 매 요청 DB 조회로 바꾸면 즉시 반영되지만 모든 인증 요청에 쿼리가 붙음. 관리자 지정이 사실상 1회뿐이라 클레임 방식을 택함.
  - `role` 컬럼은 **nullable** — `ddl-auto: update`로 운영 DB에 컬럼이 추가될 때 기존 행을 깨뜨리지 않기 위함. `getRole()`이 null을 USER로 취급.
- **초안(`published: false`) 개념 추가** — 미리 작성해두고 나중에 공개하는 흐름. 앱 상세에서 초안은 403이 아니라 **404**로 응답해 존재 자체를 숨김(러닝 기록에서 남의 기록을 404로 처리한 것과 같은 원칙).
- 이벤트 이미지 업로드 API는 이번 범위에서 제외 — `imageUrl` 문자열만 받음. 필요해지면 기존 S3 유틸 재사용.

### 진행 / 해결
- `notice/` 신규 도메인 — 앱용 `GET /notices`(게시분만, type 필터)·`GET /notices/{id}`, 관리자용 `/admin/notices` CRUD 4종(목록은 초안 포함).
- 목록은 요약만(본문 제외), 상세에서 `content` 반환 — 코스·러닝 기록에서 정착시킨 역할 분리를 처음부터 적용.
- **시큐리티**: `JwtProvider`가 `role` 클레임을 발급하고, `JwtAuthenticationFilter`가 이를 `ROLE_*` 권한으로 변환 → `SecurityConfig`에서 `/admin/**`은 `hasRole("ADMIN")`. 기존 `parseUserId`는 클레임 전체가 필요해져 `parseClaims`로 대체.
- 403 응답이 시큐리티 기본 빈 본문으로 나가던 것을 `accessDeniedHandler`로 공통 `ApiResponse` 형식에 맞춤(401 처리와 동일하게).

### 결과
- `NoticeServiceTest` 13건 + `AdminNoticeControllerTest` 5건(관리자 200 / 일반 유저 403 / 미인증 401 / 검증 400) 추가. **전체 100건 전부 통과**(실패 0).
- 명세는 `docs/API_SPEC.md`에 공지·이벤트/백오피스 섹션 + "인증 등급" 표를 추가하고 `/docs/` 페이지도 동일하게 갱신(ADMIN 칩 신설).

## 2026-08-03 — 약관 동의 이력 저장 (개인정보·위치기반)

**유형:** 기능 | 상태: ✅ 완료
**관련:** PR #40, `feature/consent-fields`, `user/entity/User`, `auth/dto/ConsentRequest`

### 배경 / 문제
회의 항목 "개인정보처리방침, 위치사용동의서(+백그라운드)" 대응. 방침 문서와 동의 화면은 앱/기획 몫이지만, **동의 증빙 보관은 서버 몫**임에도 `users`에 동의 관련 필드가 전혀 없었음. 개인정보보호법·위치정보법상 동의 이력은 보관이 원칙.

### 결정 · 트레이드오프
- **별도 테이블 대신 `users` 컬럼 4개** — 유저당 1행이고 조인할 일이 없어 테이블 분리는 과설계.
- **필수 3종을 하나로 합치지 않음** — 이용약관·개인정보·위치기반을 각각 저장. 항목별 동의가 법적 원칙이고, 특히 위치기반서비스 약관은 위치정보법상 별도 동의 대상이라 한 컬럼으로 뭉개면 심사·검수에서 지적받을 여지가 있음.
- **동의를 로그인 요청(`POST /auth/kakao`)에 포함** — 별도 엔드포인트(`POST /users/me/consents`)로 두면 "동의하지 않은 가입 유저"가 존재하는 구간이 생기고, 온보딩 중 이탈하면 그대로 남음. 동의 없이는 계정이 만들어지지 않는 쪽이 원칙에 맞음.
  - 다만 프론트 흐름을 강제하지 않도록, 신규 가입인데 `consents`가 없으면 전용 에러(`CONSENT_REQUIRED` 400)를 반환 → 앱은 "로그인 시도 → 400 → 동의 화면 → 재요청" 흐름도 쓸 수 있음.
- **마케팅 동의만 `PATCH /users/me`로 변경 가능** — 선택 동의는 언제든 철회할 수 있어야 하는 법적 요건. 필수 약관 철회는 곧 탈퇴이므로 `DELETE /users/me`로 안내.
- **백그라운드 위치는 백엔드 작업 없음** — OS 권한이라 서버가 기록할 대상이 아님. 다만 스토어 심사에서 사용 사유 명시가 필수라 앱 방침 문서에 "러닝 중 화면이 꺼져도 경로를 기록하기 위함"을 넣어야 함(프론트/기획 과제로 남김).

### 결과
- `AuthServiceTest`에 4건(동의 시각 기록·마케팅 동의/미동의·동의 누락 400·기존 회원 통과), `UserServiceTest`에 2건(마케팅 토글·미전송 시 유지) 추가. 전체 80건 통과.
- 운영 DB의 기존 회원은 동의 컬럼이 `null`로 남지만, 실사용자가 테스트 계정 수준이라 재동의 유도는 생략(협의 완료).
- 명세는 `docs/API_SPEC.md` + `/docs/` 갱신.

## 2026-07-29 — 회원 탈퇴 API (완전 삭제)

**유형:** 기능 | 상태: ✅ 완료 (로컬 실검증)
**관련:** `feature/user-withdrawal`, `user/`(UserController·UserService), `docs/API_SPEC.md`, `/docs/`

### 배경 / 문제
프론트 요청으로 회원 탈퇴 API가 필요. 앱스토어 정책·개인정보보호법상 탈퇴(개인정보 파기) 기능은 필수. 소프트 삭제(컬럼 표시) vs 완전 삭제를 검토.

### 결정 · 트레이드오프
- **완전 삭제(hard delete) 채택.** 탈퇴는 개인정보 파기가 원칙이고, 우리는 법정 보존 의무 데이터가 없음. 소프트 삭제는 (a)PII를 남기면 취지에 어긋나고 (b)`kakao_id` 유니크 제약 때문에 재가입 시 충돌 처리가 필요하며 (c)모든 조회에 `deleted_at IS NULL` 필터가 붙어 실수 여지가 큼. 공모전 규모에선 복구·통계·재가입방지 니즈도 없어 완전 삭제가 단순하고 정확.
- 카카오 unlink는 이번 범위에서 제외(선택) — 탈퇴 시점 카카오 토큰/어드민키가 필요하고, 우리 데이터 삭제만으로 기능상 충분(재로그인 시 신규 가입).

### 진행 / 해결
- `DELETE /users/me`(JWT) 신설. `UserService.deleteMe`가 한 트랜잭션에서 **자식 데이터 먼저** 삭제 후 계정 삭제: devices → course_favorite → running_record → (S3 프로필 이미지) → users.
- **삭제 순서 주의**: `devices`는 `@ManyToOne`+`@JoinColumn(user_id)`이라 users에 대한 실제 FK 제약이 있어 유저보다 먼저 지워야 함. 즐겨찾기·러닝 기록은 plain userId 컬럼이라 FK는 없지만 동일하게 먼저 정리.
- 프로필 이미지는 기존 `deleteIfOwned`(우리 S3 버킷 URL만 삭제, 외부/카카오 URL 무시) 재사용. 각 리포지토리에 `deleteByUserId` 파생 메서드 추가.

### 결과
- 단위 테스트: `UserServiceTest`(삭제 대상 전부 호출·없는 유저 404) + `UserControllerTest`(@WebMvcTest — 탈퇴 200, 미인증 401) 추가. 전체 70+건 터널 없이 통과.
- **로컬 실검증**(SSH 터널 + 로컬 서버): 테스트 계정(userId 11)에 device 1행을 심고 즐겨찾기·러닝 기록 추가 → `DELETE /users/me` → **FK 에러 없이 성공**, DB 직접 확인 결과 devices·favorites·runs·users 전부 0. 탈퇴 후 같은 토큰 조회는 404, 재로그인은 신규 가입(userId 21, isNewUser: true)으로 정상.
- 명세는 `docs/API_SPEC.md` 회원 섹션 + `/docs/` 갱신.

## 2026-07-23 — 테스트 DB 의존 제거(@WebMvcTest 전환) + CI(GitHub Actions) 도입

**유형:** 리팩토링 · 인프라 | 상태: ✅ 완료
**관련:** `feature/webmvc-test-ci`, `UserControllerTest`, `.github/workflows/ci.yml`, `docs/BACKLOG.md` 우선순위 4

### 배경 / 문제
`@SpringBootTest` 2개 클래스(`PopoRunApplicationTests`·`UserControllerTest`)가 앱 전체를 부팅하며 EC2 MariaDB(`localhost:3306`)에 접속을 시도 → **SSH 터널 없이는 전체 테스트를 못 돌림.** CI 러너에는 터널도 DB도 없어 CI 도입의 걸림돌이었음(우선순위 4).

### 진행 / 해결
- **H2/Testcontainers 대신 `@WebMvcTest` 전환**을 택함 — 논의 결과, 문제는 "DB 연결 실패"가 아니라 "테스트가 DB에 의존"하는 것이고, 인증 필터(`JwtAuthenticationFilter`)가 DB를 안 쓰므로 웹 계층만 띄우면 DB 자체가 불필요했음.
  - `UserControllerTest` → `@WebMvcTest(UserController)`로 재작성. `UserService`는 `@MockitoBean`으로 대체, JWT 인증/401·검증 400·응답 포맷은 실제 시큐리티 체인으로 그대로 검증. `ApiCallLogFilter`(@Service 의존)는 `excludeFilters`로 슬라이스에서 제외.
  - `PopoRunApplicationTests`(contextLoads) 삭제 — 가치 낮은 부트 기본 테스트라 웹 슬라이스 검증(위)으로 대체.
  - `src/test/resources/application.yml` 신설 — gitignore된 `application-local.yml`(jwt.secret 포함)에 의존하지 않도록 테스트용 jwt 설정 제공, 프로필 미활성으로 로컬 DB yml 미로드.
- **CI**: `.github/workflows/ci.yml` — develop/main push·PR 시 JDK 17 세팅 후 `./gradlew build` 자동 실행(gradle 캐시). DB 의존이 없어 러너에서 바로 통과.

### 결정 · 트레이드오프
- **@WebMvcTest vs Testcontainers**: 실제 DB에 대한 쿼리·제약 검증은 포기(현재도 사실상 미검증이었고 쿼리가 전부 Spring Data 파생 메서드라 위험 낮음). 로컬 Docker 불필요·속도·CI 단순성을 우선. 복잡한 `@Query`가 생기면 그때 Testcontainers 스모크 1건 추가로 확장.
- `@SpringBootTest`를 프로젝트에서 전면 제거 — 통합 부팅 검증은 잃지만, 매 배포마다 터널 열던 마찰이 사라지고 CI가 가능해지는 이득이 큼.

### 결과
`./gradlew test`가 **SSH 터널 없이 70건 전부 통과**(기존엔 6건이 DB 없으면 실패). `@SpringBootTest` 잔존 0. CI는 PR 생성 시 자동 실행되어 초록 확인 예정. 우선순위 4 두 항목 모두 완료 — 남은 건 우선순위 2(스탬프/순위·관광 API).

## 2026-07-23 — 외부 헬스체크 모니터링 (UptimeRobot)

**유형:** 인프라 | 상태: ✅ 완료 (Down/Up 알림 실검증)
**관련:** `docs/OPS_GUIDE.md` "외부 헬스체크 모니터링", `docs/BACKLOG.md` 우선순위 3

### 배경 / 문제
서버가 죽어도 외부에서 알아챌 방법이 없었음 — 심사 기간 무중단이 필요한데, 인스턴스가 통째로 죽으면 내부 모니터링도 같이 죽으므로 **외부 감시**가 필요(BACKLOG 우선순위 3).

### 진행 / 해결
- UptimeRobot 무료 플랜에 **Keyword 모니터** 생성 — `https://popo-run.ddns.net/health`를 5분마다 호출, 응답 본문에 `success`가 **없으면** 장애로 판정, 이메일 알림.
- 상태코드가 아닌 **본문 키워드**로 판정 → 200이지만 내용이 잘못된 경우까지 감지. 앱이 죽으면 Nginx가 502(본문에 success 없음)를 반환해 Down으로 잡힘.
- 코드·저장소 변경 없음(외부 SaaS 설정) → 설정값·검증 이력을 `OPS_GUIDE.md`에 문서화.

### 결정 · 트레이드오프
- 직접 cron+알림 스크립트 대신 외부 SaaS 선택 — 자체 감시 서버는 그 자체가 단일 장애점이 되고, EC2가 죽으면 같이 죽어 알림을 못 보냄. 외부 서비스라야 인스턴스 전체 장애를 감지.
- 키워드 조건은 "keyword doesn't exist"(없을 때 알림)로 설정 — "exists"로 두면 정상일 때 알림·장애 때 침묵으로 정반대 동작하는 함정이 있어 주의.

### 결과
`sudo systemctl stop popo-run`으로 실제 장애 재현 → **5분 5초 만에 Down 감지 + 이메일 도착**, 복구 후 Up 이메일까지 도착. 양방향 알림 정상. 우선순위 3(인프라) 항목 모두 완료 — 다음은 우선순위 2 스탬프/순위 또는 우선순위 4(테스트 DB 분리·CI).

## 2026-07-23 — DB 일일 백업 (mysqldump → 비공개 S3)

**유형:** 인프라 | 상태: ✅ 완료 (운영 반영·검증)
**관련:** PR #37, `scripts/db-backup.sh`, `docs/OPS_GUIDE.md`, `docs/BACKLOG.md` 우선순위 3

### 배경 / 문제
EC2 t2.micro 한 대에 앱+MariaDB가 같이 올라가 있어 백업이 전무했음 — 인스턴스 장애 시 회원·즐겨찾기·러닝 기록이 전부 유실. 러닝 기록 API가 배포되며 실데이터가 쌓이기 시작해 오프-인스턴스 백업이 시급해짐(BACKLOG 우선순위 3).

### 진행 / 해결
- `scripts/db-backup.sh` — `mysqldump --single-transaction`(InnoDB 무잠금 스냅샷) → gzip → 비공개 S3 버킷 업로드. root 크론 매일 04:00, 로컬 임시 덤프는 업로드 후 삭제.
- 보관 7일은 **S3 라이프사이클 규칙**으로 처리 → IAM은 `PutObject`만 추가(목록·삭제 권한 불필요, 최소 권한 유지).
- AWS 자격증명은 앱과 공용(`/etc/popo-run.env`) 재사용, DB 자격증명은 `/root/.my.cnf`(chmod 600)로 명령줄 노출 방지.

### 결정 · 트레이드오프
- **별도 비공개 버킷 `poporun-db-backup` 신설** — BACKLOG 초안은 "기존 S3 버킷 업로드"였으나, 기존 `runimages`는 프로필 이미지 읽기 공개 정책이라 DB 덤프를 두면 회원 이메일·러닝 기록이 인터넷에 노출됨. 성격이 정반대라 물리적으로 분리.
- 백업 IAM은 **쓰기(PutObject) 전용** — 앱 자격증명이 유출돼도 백업을 읽거나 지울 수 없게(defense in depth). 그래서 앱 키로는 백업 목록/다운로드 자체가 안 됨(복원은 관리자 자격증명으로).
- `.gitattributes`에 `*.sh eol=lf` 추가 — Windows 체크아웃 시 CRLF로 바뀌면 리눅스에서 shebang 깨짐 방지.

### 결과
운영 반영 완료 — AWS CLI 2.31 설치, 스크립트 배치, 크론 등록. 수동 1회 실행으로 검증: 1.9 MiB 덤프 생성→S3 업로드 성공, 덤프에 DB 12개 테이블 전부 포함(러닝 기록 포함) 확인. 다음: 외부 헬스체크 모니터링(BACKLOG 우선순위 3).

## 2026-07-21 — 러닝 기록 저장 응답을 runId만 반환하도록 축소

**유형:** 리팩토링 | 상태: ✅ 완료
**관련:** `run/` (RunController·RunService·RunCreateResponse), `docs/API_SPEC.md`, `/docs/`

### 배경 / 문제
`POST /runs`가 저장 직후 기록 전체(코스·거리·시간·페이스·경로 개수 등)를 응답으로 돌려주고 있었는데, 응답 필드 대부분이 **방금 클라이언트가 보낸 값의 에코**였음. 프론트와 러닝 앱의 실제 흐름을 확인 — 종료 시 요약 화면(코스/거리/시간)은 앱이 러닝 내내 들고 있던 값으로 그리지 서버 응답을 기다려 그리지 않음. 심박수·케이던스는 워치가 필요해 이번 범위에서 제외(스키마 변경 없음).

### 진행 / 해결
- `POST /runs` 응답을 **생성된 기록의 `runId`만** 반환하도록 축소(`RunCreateResponse`). 에코 필드 전부 제거하되, `runId`는 저장돼야 생기는 키라 클라이언트가 재현 불가 → 유지.
- 목록(`GET /runs`)·상세(`GET /runs/{runId}`)는 조회 API라 **그대로 전체 필드 유지**(페이스 서버 계산 포함). 저장 응답이 소스이던 명세 참조를 목록 기준으로 정리.
- 테스트: 저장 검증을 반환값 전체 확인 → `ArgumentCaptor`로 저장 엔티티 필드 검증 + `runId` 반환 확인으로 전환. 페이스 계산·거리 0 케이스는 목록 조회 테스트로 이동. 11건 유지·통과.

### 결정 · 트레이드오프
- 처음엔 `data: null`(성공 여부만)로 축소했으나, `runId`는 **저장돼야 생기는 그 기록의 키**라 저장 직후 상세 이동·삭제에 쓰이고 클라이언트가 만들 수 없는 유일한 값 → 성공 여부와 함께 주는 게 맞다고 판단해 `runId`만 남김.
- 나머지 에코 필드는 요약 화면이 로컬 값으로 그려지므로 불필요. 프론트가 아직 이 API에 붙기 전이라 스키마 축소 비용이 0.

### 결과
`RunServiceTest` 11건 통과, 로컬 실호출로 저장(`runId` 반환)→목록→상세→삭제 재검증. 명세(`API_SPEC.md`·`/docs/`) 동기화.

## 2026-07-20 — 러닝 기록 저장/조회 API (Phase 5 핵심 기능)

**유형:** 기능 | 상태: ✅ 완료
**관련:** `run/` 신규 도메인, `docs/API_SPEC.md`, `docs/BACKLOG.md` 우선순위 2

### 배경 / 문제
제안서 핵심 기능인 러닝 기록(앱 GPS 데이터 저장)이 미구현 상태였고, 다음 단계인 스탬프·순위가 전부 이 데이터 위에서 동작하는 선행 조건이라 백로그 우선순위 2 중 가장 먼저 착수. 러닝 트래킹(실시간 GPS 추적·코스 이탈 알림)은 프론트 담당이고, 백엔드는 **러닝 종료 후 결과 저장/조회**를 담당.

### 진행 / 해결
- `run/` 도메인 신규 — `running_record` 테이블(유저 인덱스, 경로는 `CourseTrack`과 같은 LONGTEXT JSON 방식), API 4종: `POST /runs`(저장), `GET /runs`(목록), `GET /runs/{runId}`(상세), `DELETE /runs/{runId}`.
- **구간 러닝과 자유 러닝 모두 지원** — `sectionId`가 있으면 구간 존재 검증(없으면 404) 후 연결, 생략하면 자유 러닝. 응답의 코스 정보는 중첩 객체(`course`)로 분리해 자유 러닝이면 null.
- **역할 분리** — 목록은 요약만(경로 제외), 상세에서 `track` 반환. 코스 API에서 겪은 "무거운 좌표를 어디서 주느냐" 교훈을 반영해 처음부터 분리.
- 평균 페이스(초/km)는 서버가 계산해 응답에 포함(거리 0이면 null — 0 나눗셈 방지). `durationSeconds`는 일시정지 제외 값이라 종료-시작 시각과 별도로 수신.
- 검증: `@Valid`(필수값·음수·`endedAt > startedAt`·좌표 최대 5만 개), 남의 기록 조회/삭제는 404(존재 여부 노출 방지).

### 결정 · 트레이드오프
- **GPS 경로 저장** — 마이페이지 "내가 달린 경로" 표시(러닝앱 표준 UX)와 제안서의 '코스 이용 패턴 분석' 근거를 위해 저장하기로 결정. 요청이 커지는 부담은 좌표 상한(5만 개)과 gzip으로 수용. `track`은 선택 필드라 프론트가 안 보내도 동작.
- **자유 러닝 처음부터 허용** — 구간 전용으로 시작하는 안과 비교. 나중에 풀 때 DB 제약 완화(수동 ALTER)가 필요한 점을 감안해 처음부터 nullable로 설계. 순위·스탬프는 구간 있는 기록만 집계하면 되므로 영향 없음.
- 삭제는 즐겨찾기(멱등)와 달리 **404 응답** — 특정 리소스 ID 대상 삭제라 대상이 없으면 에러가 표준이고, 남의 기록 삭제 시도를 구분 없이 404로 처리해 존재 여부를 숨김.

### 결과
- `RunServiceTest` 11건(구간/자유 러닝 저장, 페이스 계산·거리 0, 경로 JSON 저장, 없는 구간 404, 목록 코스 join, 상세 경로 포함·빈 배열, 남의 기록 404, 삭제) 통과. 전체 테스트 회귀 없음(실패 6건은 기존 로컬 DB 의존 테스트).
- 로컬 실호출 검증(SSH 터널 + test-login JWT): 저장→목록→상세→삭제 왕복, 자유 러닝(course·pace null), 없는 구간 404, 기간 역전 400, 삭제 후 404 전부 정상. 테스트 데이터는 삭제 API로 정리.
- 명세는 `docs/API_SPEC.md` 러닝 기록 섹션 + `/docs/` 페이지 갱신.

## 2026-07-15 — 백로그 우선순위 1: 카카오 API 타임아웃 + 500 에러 로그 기록

**유형:** 이슈 | 상태: ✅ 완료
**관련:** 커밋 9d94bcd·851aa4f, `docs/BACKLOG.md` 우선순위 1, `auth/service/KakaoApiClient.java`, `common/exception/GlobalExceptionHandler.java`

### 배경 / 문제
2026-07-14 프로젝트 점검(BACKLOG)에서 나온 코드 결함 2건:
1. **KakaoApiClient만 타임아웃이 없음** — 카카오 장애 시 로그인 요청이 무한 대기. 또한 `RestClientResponseException`만 잡고 있어 네트워크 장애(연결 실패·타임아웃)는 잡히지 않고 500으로 노출.
2. **catch-all 500 응답이 스택트레이스를 로그에 안 남김** — 운영에서 500이 나도 원인 추적 불가.

### 진행 / 해결
- `KakaoApiClient`에 다른 외부 API 클라이언트(웰니스·맛집 등)와 동일한 기준으로 **연결 3초/읽기 5초 타임아웃** 적용. HTTP 에러 응답(`RestClientResponseException`)은 기존대로 `INVALID_KAKAO_TOKEN`(401), 그 외 네트워크 예외(`RestClientException`)는 `EXTERNAL_API_ERROR`(503)로 변환 — 카카오 장애가 우리 500으로 보이지 않게 함.
- `GlobalExceptionHandler` catch-all에 `log.error` 추가 — 응답은 기존처럼 일반 메시지(`서버 오류가 발생했습니다`)만 유지하고 스택트레이스는 서버 로그(journalctl)에서 확인 가능.
- 명세 갱신: `API_SPEC.md`·`/docs/` 페이지의 `POST /auth/kakao` 에러 목록에 503 추가.

### 결과
`./gradlew test` — 실패 6건은 기존과 동일한 로컬 DB 의존 테스트(BACKLOG 우선순위 4)로 무관, 단위 테스트 전체 통과. API 클라이언트 8종 전부 타임아웃·에러 변환 일관성 확보.

## 2026-07-15 — 서비스명 부기런(Boogi-Run) → 포포런(Popo-Run) 전면 리네이밍

**유형:** 리팩토링 | 상태: ✅ 완료 (코드 + 인프라 전환)
**관련:** PR #34, 전체 소스·문서, EC2 인프라

### 배경 / 문제
앱 마스코트로 쓰던 '부기'가 부산시 캐릭터라 사용 허가가 필요한 상황 → 자체 캐릭터 '포포'를 만들고 서비스명을 **포포런(Popo-Run)** 으로 변경하기로 결정. 백엔드도 심사 시 노출되는 저장소·Swagger·명세 페이지까지 일관되게 전면 리네이밍.

### 진행 / 해결
- **코드**: Java 패키지 `com.boogirun.boogi_run` → `com.poporun.popo_run`(소스·테스트 125개 파일), `PopoRunApplication` 클래스명, gradle `group`·`rootProject.name`·jar명(`popo-run.jar`), Swagger 제목, 예시 닉네임(부기러너 → 포포러너) 변경.
- **문서**: README·CLAUDE.md·docs 전체·`/docs/` 명세 페이지의 명칭·도메인(`popo-run.ddns.net`)·DB명(`poporun`) 갱신.
- **제외**: EC2 키페어 파일명(`boogi-run-key.pem`)은 AWS 키페어 실체가 그대로라 유지. S3 버킷(`runimages`)은 중립 명칭이라 변경 불필요. *(후속: 2026-07-15 로컬 키 파일명만 `popo-run-key.pem`으로 변경 — 키 내용은 동일, AWS 콘솔 등록명은 `boogi-run-key` 유지. IAM 사용자도 `boogi-run-s3` → `popo-run-s3` 리네임 — 액세스 키가 유지되어 서버 설정 변경 없음)*

### 인프라 전환 (2026-07-15 완료)
- **도메인**: no-ip 무료 플랜이 호스트네임 1개 제한이라 구 호스트네임 삭제 후 `popo-run.ddns.net` A 레코드 신규 생성 → certbot 인증서 발급(만료 2026-10-13, 자동 갱신) + Nginx 설정 교체.
- **이슈**: 전환 직후 새 도메인에서 Tomcat 400 → 원인은 Nginx 설정 생성 시 이스케이프 오류로 `proxy_set_header Host \$host`처럼 백슬래시가 파일에 박혀 잘못된 Host 헤더가 전달된 것. 설정 파일 재작성으로 해결.
- **DB**: `poporun` DB·계정 신설 후 구 서비스 **중지 상태에서 최종 덤프/복원**(전 테이블 행 수 검증) — 데이터 유실 0. 구 DB(`boogirun`)는 백업 대용으로 당분간 보존.
- **systemd**: `popo-run.service` + `/etc/popo-run.env` 전환, 부팅 자동시작 등록. 구 jar·Nginx 설정·유닛·인증서 정리.
- **GitHub**: 저장소 `jinseong-93/Popo-Run`으로 rename (구 URL 자동 리다이렉트).

### 결과
`./gradlew test` 61건 중 55건 통과 — 실패 6건은 기존과 동일한 로컬 DB 의존 테스트(BACKLOG 기록)로 리네이밍과 무관. 운영 전환 후 `https://popo-run.ddns.net`에서 health·Swagger·`/docs/`·DB 조회 API 전부 정상 확인. **프론트 Base URL 변경 공유 필요.**

## 2026-07-14 — 프론트 개발용 테스트 로그인 API (카카오 없이 JWT 발급)

**유형:** 기능 | 상태: ✅ 완료
**관련:** PR #33, `auth/` (AuthController·AuthService), `docs/API_SPEC.md`, `docs/DEV_PLAN.md`

### 배경 / 문제
프론트가 "테스트 계정"을 요청했는데 로그인 수단이 카카오뿐이라 계정을 발급해줄 방법이 없었음. 후보로 ① 카카오 팀원 등록(코드 변경 0) ② JWT 수동 발급 후 토큰 전달 ③ 테스트 로그인 API를 비교 — 프론트의 니즈가 "카카오 없이 빠르게 들어갈 계정"이라 ③으로 확정.

### 진행 / 해결
- `POST /auth/test-login` 신설 — 본문 없이 호출하면 고정 테스트 계정으로 JWT 발급. 응답은 `POST /auth/kakao`와 동일한 `LoginResponse` 스키마라 프론트는 분기 없이 기존 로그인 처리 코드를 재사용.
- 테스트 유저는 `kakaoId = -1` 고정 계정(최초 호출 시 자동 생성) — 실제 카카오 회원번호는 양수라 충돌 불가.

### 결정 · 트레이드오프
- 처음엔 시크릿 코드 검증을 넣었으나(Swagger·`/docs/`가 공개라 엔드포인트가 노출되고, 발급 JWT로 S3 업로드까지 가능한 점 때문), **"개발 단계 리스크는 감수하고 단순하게"** 방향으로 시크릿 없이 가기로 결정. 대신 **운영(공모전 제출) 전 엔드포인트 제거**를 `DEV_PLAN.md` Phase 6 보안 체크리스트에 명시해 잊지 않도록 함.
- 발급 JWT는 일반 토큰과 동일한 만료(30일) — 특별 취급을 두지 않아 인증 파이프라인 분기 없음.

### 결과
`AuthServiceTest` 2건 추가(계정 자동 생성·JWT 발급, 기존 계정 재사용) — 단위 테스트 전체 통과. 프론트는 개발 빌드에서 버튼 하나로 `POST /auth/test-login` 호출하면 됨.

## 2026-07-13 — /docs 접속 시 500 — 없는 경로가 404가 아니라 500으로 응답되던 문제

**유형:** 이슈 | 상태: ✅ 완료
**관련:** `config/WebConfig.java` 신규, `common/exception/GlobalExceptionHandler.java`

### 증상 → 원인 → 해결
**증상**: 명세 페이지 배포 후 `/docs/index.html`은 정상인데 `/docs/`·`/docs`는 500(`서버 오류가 발생했습니다`).
**원인**: 두 가지가 겹침. ① Spring은 디렉토리 경로(`/docs/`)를 정적 리소스 `index.html`로 자동 매칭하지 않음(웰컴 페이지는 루트 `/`만). ② 매칭 실패 시 Spring 6가 던지는 `NoResourceFoundException`을 `GlobalExceptionHandler`의 catch-all(`Exception`)이 잡아 **모든 없는 경로가 404 대신 500**으로 응답되고 있었음 — 이번 이슈로 드러난 기존 결함.
**해결**: ① `WebConfig` 신설 — `/docs`·`/docs/`를 `forward:/docs/index.html`로 포워딩. ② `GlobalExceptionHandler`에 `NoResourceFoundException` 핸들러 추가 — 없는 경로는 404 반환.

### 결과
`/docs`·`/docs/` 모두 명세 페이지 정상 표시, 존재하지 않는 아무 경로(`/asdf`)는 500 → 404로 정상화.

## 2026-07-13 — 프론트용 API 명세 웹페이지를 서버에서 직접 서빙

**유형:** 문서 | 상태: ✅ 완료
**관련:** `src/main/resources/static/docs/index.html`, `config/SecurityConfig.java`, `docs/API_SPEC.md`

### 배경 / 문제
프론트에 API 명세를 공유해야 하는데 `API_SPEC.md` 원시 마크다운은 읽기 불편하고, Swagger UI는 호출 테스트용이라 "어떤 API가 있고 요청/응답이 무엇인지"를 훑어보는 용도로는 부적합.

### 진행 / 해결
- `API_SPEC.md` 전체(17개 엔드포인트, 공통 규칙, 공유 객체)를 정리한 단일 HTML 페이지를 제작 — 사이드바 내비게이션(경로 검색 필터·스크롤 하이라이트), 메서드 배지, 인증 칩(공개/JWT/JWT 선택), 필드 표, 예시 JSON, 라이트/다크 테마.
- `static/docs/index.html`로 두어 Swagger처럼 서버가 직접 서빙 — `{Base URL}/docs/`. `SecurityConfig`에 `/docs/**` permitAll 추가.
- 역할 분담: Swagger UI = 브라우저 호출 테스트, `/docs/` = 읽기용 명세. 소스 오브 트루스는 계속 `API_SPEC.md`이며, **API 변경 시 `/docs/` 페이지도 함께 갱신**해야 함 (API_SPEC 개요 표에 명시).

### 결과
운영 배포 후 `https://popo-run.ddns.net/docs/`를 프론트에 공유하면 됨. 외부 의존성 없는 단일 정적 파일이라 서버 부담 없음.

## 2026-07-13 — 갈맷길 구간 즐겨찾기 API

**유형:** 기능 | 상태: ✅ 완료
**관련:** `favorite/` 신규 도메인, `docs/API_SPEC.md`

### 배경 / 문제
마이페이지·코스 화면에서 자주 뛰는 구간을 즐겨찾기하는 기능 필요. 즐겨찾기 단위를 코스(9개)로 할지 구간(23개)으로 할지 검토 — 앱의 상세화면·러닝·편의시설·웰니스 등 모든 기존 API가 구간(sectionId) 단위라 **구간 단위로 확정**.

### 진행 / 해결
- `course_favorite` 테이블 신설 — `user_id`+`section_id` 유니크 제약으로 중복 등록 차단, `ddl-auto: update` 자동 생성.
- API 3종: `GET /favorites`(최신 등록순, 코스 정보 join), `POST /favorites/{sectionId}`, `DELETE /favorites/{sectionId}`.
- 등록/해제 모두 **멱등 처리** — 이미 등록/이미 해제 상태여도 성공 응답. 프론트 토글 연타·재시도에 에러 분기가 필요 없음. 동시 요청으로 유니크 제약에 걸리는 경우도 성공 처리.
- `GET /courses` 목록에 `favorite` 필드 추가 — JWT를 담아 호출하면 사용자의 즐겨찾기 여부가 표시되고, 없으면(비로그인) 전부 false. 기존 `JwtAuthenticationFilter`가 모든 요청에서 토큰이 있으면 인증을 세팅해주는 구조라, permitAll인 공개 API에서도 `@AuthenticationPrincipal`이 "로그인 시 userId / 비로그인 시 null"로 동작해 별도 시큐리티 변경 없이 선택적 인증이 구현됨.

### 결정 · 트레이드오프
- 경로를 `/courses/{sectionId}/favorite`이 아닌 **`/favorites`로 분리** — `SecurityConfig`에서 `/courses/**`가 메서드 무관 `permitAll`이라 그 밑에 두면 인증 없이 호출 가능해짐. 별도 경로는 `anyRequest().authenticated()`에 자동으로 걸려 SecurityConfig 수정 없이 JWT가 강제됨.
- 코스 목록의 즐겨찾기 표시는 처음엔 "프론트가 `GET /favorites`로 클라이언트 매칭" 방식으로 설계했으나, 프론트 처리 단순화를 위해 **`GET /courses`가 JWT 유무에 따라 `favorite`을 채워주는 선택적 인증 방식**으로 변경. 응답 스키마는 로그인 여부와 무관하게 동일(필드 항상 존재)해 프론트 분기가 없음.
- 토글 API 대신 등록/해제 분리 — 클라·서버 상태 불일치 시 토글이 반대로 동작하는 위험 제거.

### 결과
`FavoriteServiceTest` 6건(등록, 중복 멱등, 없는 구간 404, 해제, 목록 join·정렬, 빈 목록) + `CourseServiceTest`에 즐겨찾기 표시 검증(비로그인 전부 false, 로그인 시 해당 구간만 true) 추가 — 통과.

## 2026-07-10 — 프로필 이미지 업로드 API (S3 저장)

**유형:** 기능 | 상태: ✅ 완료 (PR #29)
**관련:** `user/` (ProfileImageS3Uploader·UserService·UserController), `config/S3Config.java`, `docs/API_SPEC.md`, `docs/DEPLOY_GUIDE.md`

### 배경 / 문제
프로필 이미지는 카카오 URL을 초기값으로 저장하고 있었지만, 사용자가 앱에서 직접 올리는 이미지를 저장할 곳이 없었음. 저장 위치 후보로 ① DB BLOB ② EC2 로컬 디스크 + Nginx ③ S3(백엔드 경유) ④ S3(presigned URL)를 비교.

### 결정 · 트레이드오프
- **S3 + 백엔드 경유(multipart) 업로드** 채택. EC2 t2.micro에는 이미 MariaDB까지 올라가 있어 로컬 디스크 저장은 용량·유실 부담이 있고, S3는 프리티어(5GB)로 비용이 사실상 0. presigned URL은 프론트 작업이 늘어 프로필 이미지 규모(작은 파일·낮은 빈도)에는 과하다고 판단.
- 자격증명은 `DefaultCredentialsProvider`(환경변수 `AWS_ACCESS_KEY_ID`/`AWS_SECRET_ACCESS_KEY`)로 읽음 — 코드·yml에 키를 넣지 않음. IAM은 해당 버킷 `PutObject`/`DeleteObject`만 허용하는 최소 권한.
- 확장자는 파일명이 아니라 **Content-Type 기준**으로 결정 (jpg·png·webp 화이트리스트, 그 외 400). 크기는 `spring.servlet.multipart` 5MB 제한 + `MaxUploadSizeExceededException` 핸들러로 400 응답.

### 진행 / 해결
- `POST /users/me/profile-image` (JWT, multipart `image` 필드) 신설 — S3 키 `profile/{userId}/{uuid}.{ext}`로 업로드 후 `users.profileImage` URL 교체, 응답은 `GET /users/me`와 동일 스키마.
- 교체 시 기존 이미지가 **우리 버킷 URL이면 삭제**(고아 객체 방지), 카카오 CDN 등 외부 URL은 무시. 삭제 실패는 로그만 남기고 진행(새 이미지 반영이 우선).
- S3 업로드 실패는 503 `IMAGE_UPLOAD_FAILED`로 응답 (`ApiResponse.error`).
- 버킷 생성·IAM 정책·systemd `EnvironmentFile` 주입 절차는 `docs/DEPLOY_GUIDE.md` 10단계로 문서화.

### 결과
`ProfileImageS3UploaderTest` 5건(정상 업로드 URL/키 형식, 비허용 타입, 빈 파일, 자체 버킷 삭제, 외부 URL 무시) + `UserServiceTest` 2건(URL 교체·기존 이미지 삭제 시도, NOT_FOUND) 추가 — 단위 테스트 전체 통과. `UserControllerTest`(@SpringBootTest)는 기존과 동일하게 로컬 DB 연결 시 실행.

2026-07-13 운영 반영 완료 — S3 버킷 `runimages` 생성(읽기 공개 정책), IAM 사용자 `popo-run-s3` 최소 권한 키 발급, EC2 `/etc/popo-run.env` + systemd `EnvironmentFile` 주입 후 배포. 헬스체크 및 프로세스 환경변수 주입 확인.

## 2026-07-07 — 브라우저에서 인증 API 호출 시 CORS preflight 401 (Failed to fetch)

**유형:** 이슈 | 상태: ✅ 완료
**관련:** `config/SecurityConfig.java`

### 배경 / 문제
카카오 로그인 테스트용 웹페이지에서 `PATCH /users/me` 호출 시 `Failed to fetch`. 카카오 로그인 → `POST /auth/kakao`(DB 가입)까지는 정상인데 인증이 필요한 API만 실패.

### 증상 → 원인 → 해결
**증상**: 브라우저에서 JWT를 담아 `PATCH /users/me` 호출 시 네트워크 에러. curl로 preflight를 재현하니 `OPTIONS /users/me` → `401 인증이 필요합니다`.
**원인**: 브라우저는 `Authorization` 헤더나 PATCH 메서드가 있으면 본요청 전에 **preflight(OPTIONS)** 를 보내는데, preflight에는 JWT가 실리지 않음. `CorsConfig`(WebMvcConfigurer)의 CORS 설정은 DispatcherServlet 단계라 **Spring Security 필터가 먼저 OPTIONS를 401로 차단** — `SecurityConfig`에 `.cors()`가 빠져 있었음. `/auth/kakao`는 permitAll이라 preflight가 통과해 겉보기엔 로그인만 되는 것처럼 보였음.
**해결**: `SecurityConfig`에 `.cors(Customizer.withDefaults())` 추가 — 시큐리티 필터 체인 맨 앞에서 CORS를 처리하며, 별도 `CorsConfigurationSource` 빈이 없으면 기존 MVC 설정(`CorsConfig`)을 그대로 사용하므로 설정 중복 없음.

### 결과
운영 배포 후 `OPTIONS /users/me` preflight가 200 + `Access-Control-Allow-*` 헤더로 응답, 웹페이지에서 `PATCH /users/me` 정상 동작. React Native 앱은 CORS 미적용이라 영향 없음(웹 테스트 환경 전용 이슈).

## 2026-07-07 — 회원 기본정보(이름·이메일) 온보딩/마이페이지 수정 API

**유형:** 기능 | 상태: ✅ 완료
**관련:** `user/` (User·UserService·UserController·UserUpdateRequest·UserMeResponse), `auth/` (KakaoUserResponse·AuthService), `docs/API_SPEC.md`, `docs/KAKAO_AUTH.md`

### 배경 / 문제
카카오 로그인은 **본인확인 용도**로만 쓰고, 로그인 성공(=자동 가입) 직후 앱이 온보딩 화면에서 이름·이메일·닉네임을 입력받는 흐름으로 결정. 카카오가 주는 값(닉네임·이메일)은 초기값으로 미리 채우고 사용자가 수정 가능해야 하며, 마이페이지에서도 같은 정보를 수정할 수 있어야 함. 기존 `users` 테이블에는 닉네임·프로필 이미지만 있어 이름·이메일을 담을 곳이 없었음.

### 진행 / 해결
- `User` 엔티티에 `name`·`email` 컬럼 추가 (온보딩 전엔 비어 있을 수 있어 둘 다 nullable, `ddl-auto: update`로 자동 반영).
- `KakaoUserResponse`에 `kakao_account.email` 파싱 추가 → 신규 가입 시 카카오 이메일을 초기값으로 저장 (이메일 동의항목 미설정이면 null로 시작, 코드상 무방).
- **`PATCH /users/me` 신설** — 이름·이메일·닉네임 중 **보낸 필드만 갱신**(null·빈 문자열 무시), `@Email`·`@Size` 검증. 온보딩 제출과 마이페이지 수정을 같은 API로 처리.
- `GET /users/me` 응답에 `name`·`email` 추가 — 온보딩 화면 초기값 조회용.

### 결정 · 트레이드오프
- 세 필드 **전부 선택 입력**(완전 부분 수정 PATCH)으로 확정 — 온보딩을 건너뛰어도 서비스 이용에 지장 없게. 온보딩 진입 여부 판단은 프론트가 처리하기로 해 별도 `profileCompleted` 플래그는 두지 않음(기존 `isNewUser`로 충분).
- 이메일은 로그인 식별자가 아니므로(식별은 `kakao_id`) 중복 체크 없음.
- 온보딩용/마이페이지용 API를 분리하지 않음 — 둘 다 "내 정보 수정"이라 동일 API로 충분.

### 결과
- `UserServiceTest` 신규 4건(전체 갱신, 부분 갱신, 빈 문자열 무시, NOT_FOUND) + `AuthServiceTest`에 가입 시 이메일 저장 검증 추가 — 단위 테스트 전체 통과.
- `UserControllerTest`에 PATCH 성공/이메일 형식 400 통합 테스트 추가 (`@SpringBootTest`는 로컬 DB 연결 시 실행).
- 명세는 `docs/API_SPEC.md` 회원 섹션, 전체 흐름은 `docs/KAKAO_AUTH.md` 갱신.

## 2026-07-03 — 웰니스·맛집 부산 전역 폴백 제거, 기본 반경 2km로 통일

**유형:** 결정 | 상태: ✅ 완료 (PR #27, 커밋 40695e3)
**관련:** `wellness/service/`, `restaurant/service/`, `docs/API_SPEC.md`

### 배경 / 문제
웰니스·맛집 API는 출발/종료 반경 내 결과가 없으면 부산 전역(`areaBasedList`)에서 가까운 순으로 대체 안내하는 폴백을 갖고 있었음. 그런데 이 두 API는 **코스 상세화면에서 지도 핀으로 표시하는 용도** — 반경 밖 먼 곳(이론상 부산 어디든)을 "이 코스 근처"인 것처럼 핀 찍는 건 오히려 UX상 오해를 줄 수 있다는 지적이 나옴.

### 결정 · 트레이드오프
- 폴백을 제거하고 반경 내 없으면 **빈 배열**을 그대로 반환하기로 결정. 희소한 카테고리(웰니스)는 빈 결과가 나올 수 있지만, "그럴듯하지만 실제로는 먼 핀"보다 정직한 빈 화면이 상세화면 맥락에 더 맞다고 판단.
- 프론트와 협의된 기본 반경은 2km — 맛집은 이미 2000m였고, 웰니스도 기존 10000m에서 2000m로 통일.
- `WellnessApiClient`/`RestaurantApiClient`의 `busanAll()`(areaBasedList 호출) 메서드는 더 이상 쓰이지 않아 삭제.

### 결과
`WellnessServiceTest`/`RestaurantServiceTest`의 폴백 테스트를 "빈 배열 반환" 테스트로 교체, 통과. 응답 스키마(필드)는 변경 없음 — 반경 내 없을 때의 동작만 바뀜.

## 2026-07-03 — 맛집(Restaurant) API 추가 (한국관광공사 국문 관광정보 서비스)

**유형:** 기능 | 상태: ✅ 완료 (PR #26, 커밋 b99c664)
**관련:** `restaurant/` 신규 도메인, `config/SecurityConfig.java`, `docs/API_SPEC.md`, `docs/RESTAURANT_API_RESEARCH.md`

### 배경 / 문제
공모전 핵심 규정("한국관광공사 OpenAPI 필수 활용") 강화 + 제안서의 "러닝 후 관광공사 인증 맛집 정보 제공" 구현. 후보로 한국관광공사 `KorService2`(국문 관광정보 서비스)와 `TarRlteTarService1`(관광지별 연관관광지 정보) 두 개를 검토.

### 진행 / 해결
- `TarRlteTarService1`은 좌표기반 조회가 없고(시군구/관광지명 검색만) 갱신주기도 월 1회라 제외. `KorService2`의 `locationBasedList2`(좌표+반경+거리순, `contentTypeId=39`=음식점)를 채택.
- 방금 완료한 웰니스의 **출발/종료 지점 양쪽 기준** 구조(`docs/DEV_LOG.md` 07-03 웰니스 항목)를 그대로 재사용해 `restaurant` 도메인 신규 구현. `RestaurantApiClient`/`RestaurantService`/`RestaurantController` 3종 + 목록/상세 DTO.
- 기본 반경 2000m로 설정(맛집은 온천/스파보다 밀도가 높을 것으로 예상해 웰니스 10000m보다 좁게).

### 이슈: 로컬 실호출 검증 중 401 발견 → 원인은 우리 앱의 SecurityConfig

**증상**: 로컬에서 SSH 터널 + 서버 기동 후 `GET /restaurants/courses/2-2` 호출 시 KTO 응답이 아니라 `401 인증이 필요합니다`.
**원인**: `SecurityConfig`의 permitAll 목록에 `/restaurants`, `/restaurants/**`를 추가하는 걸 빠뜨림 — 요청이 KTO API까지 가지도 못하고 우리 Spring Security 필터에서 막힘. (참고: 검증 과정에서 curl로 KTO API를 직접 두드릴 때도 원인 모를 401을 겪었는데, 이는 셸에서 서비스키를 추출하는 방식의 문제였고 별개 이슈였음 — 최종적으로는 무관한 것으로 확인.)
**해결**: 웰니스와 동일하게 `.requestMatchers("/restaurants", "/restaurants/**").permitAll()` 추가.

### 결과
- 로컬 실호출로 최종 검증: `GET /restaurants/courses/2-2?radius=2000` → 200 OK, 24건(거리순 306m~1959m, 실제 부산 맛집 데이터). `GET /restaurants/{contentId}` → 개요·대표메뉴·영업시간·주차·쉬는날 정상.
- `RestaurantServiceTest` 3건(병합/중복제거, 거리 정렬, 부산 전역 폴백) + 전체 테스트 회귀 없음.
- API 명세는 `docs/API_SPEC.md`(맛집) 참고.

## 2026-07-03 — 웰니스 기준점을 구간 종료점 → 출발/종료 양쪽으로 변경

**유형:** 기능 | 상태: ✅ 완료 (PR #25, 커밋 ecfb23d)
**관련:** `wellness/service/WellnessService.java`, `wellness/controller/WellnessController.java`, `docs/API_SPEC.md`

### 배경 / 문제
웰니스(`GET /wellness/courses/{sectionId}`)가 구간 **종료 지점 1개**만 기준으로 인근 스팟을 찾고 있었음. 그런데 갈맷길 구간은 GPX상 "출발/종료" 라벨이 있을 뿐, 러너가 실제로 어느 방향으로 뛸지는 정해져 있지 않음 — 반대 방향으로 뛰면 실제 도착 지점(=GPX상 출발점) 근처의 웰니스 스팟이 응답에서 빠지는 문제가 있었음.

### 진행 / 해결
- 다음 맛집(KorService2) API 설계를 논의하며 편의시설(주차장)이 이미 **출발+도착 양쪽 2km 매칭**을 쓰고 있다는 걸 다시 확인, 웰니스도 같은 원칙으로 통일하기로 결정.
- `locationBasedList`를 출발점·종료점 양쪽에 대해 각각 호출 → `contentId` 기준 병합·중복제거 → 정렬 거리는 두 지점 중 **더 가까운 쪽(min)**으로 계산.
- 양쪽 반경 내 결과가 없을 때 부산 전역으로 폴백하는 기존 안전판은 그대로 유지.
- 응답 스키마(JSON 필드)는 변경 없음 — 내부 계산 로직만 변경. Swagger 설명·`API_SPEC.md`만 갱신.

### 결정 · 트레이드오프
- 요청 1건당 외부 API 호출이 1회 → 2회로 늘어남(오퍼레이션별 1,000건/일 쿼터 절반 소모). 공모전 시연 규모에선 문제 없다고 판단.
- "반경을 넓혀서 재조회"가 아니라 "출발/종료 양쪽을 각각 반경 조회 후 병합"하는 방식을 택함 — 코스 방향과 무관하게 커버되는 게 목적이라 반경 확대보다 목적에 더 부합.

### 결과
`WellnessServiceTest` 신규 3건(병합/중복제거, 거리 정렬, 부산 전역 폴백) 통과. `./gradlew test` 전체 회귀 없음. 다음 단계인 맛집(KorService2, `contentTypeId=39`) 구현도 이 구조를 그대로 따를 예정(`docs/RESTAURANT_API_RESEARCH.md`).

## 2026-07-01 — 코스 경로에 대각선 직선이 그어지는 문제 (GPX 웨이포인트 혼입)

**유형:** 이슈 | 상태: ✅ 완료
**관련:** `course/service/GpxParser.java`, `course/service/TrackDataLoader.java`

### 배경 / 문제
목록 API를 원본 전체 좌표로 바꿔 배포한 뒤, 일부 구간(1-2·3-3·5-3) 지도에 **경로와 무관한 긴 대각선 직선**이 그어짐. 해안 경로는 정상인데 화면을 가로지르는 직선이 하나 더 보임.

### 원인
- 트랙 좌표 간 거리를 점검하니 해당 구간 **끝부분에서 3~7km 점프**가 발생(정상 점 간격은 ~20~40m).
- 원본 GPX는 `</trk>` 뒤에 **`<wpt>`(코스 인증대 위치 등 웨이포인트)** 를 별도로 두는데, `GpxParser`의 정규식이 `lat="..." lon="..."`만 보고 있어 **`<trkpt`뿐 아니라 `<wpt`까지 트랙 점으로 흡수**함.
- 그 결과 트랙 끝에 멀리 떨어진 인증대 좌표가 붙어, 끝점→인증대→… 를 직선으로 이으며 지도를 가로지름. (1-2=인증대 2개, 3-3·5-3=5개)
- 이전엔 좌표 솎기가 이 점들을 우연히 지워 가려졌다가, 전체 좌표 서빙으로 바꾸며 드러남.

### 해결
- `GpxParser` 정규식을 **`<trkpt`로 한정**(`<trkpt\s+lat="..."\s+lon="..."`)해 `<wpt>` 제외.
- 원본 GPX 23개로 검증: 이상 3구간의 최대 점프가 7254→26m, 3209→39m, 4906→36m로 정상화, 나머지 20구간은 점 개수·간격 불변(부작용 없음).
- `TrackDataLoader`는 `course_track`이 비어 있을 때만 적재하므로, 배포 후 **테이블을 비우고 재시작해 재적재**해야 반영됨.
- 검증: `GpxParserTest`에 wpt 제외 케이스 추가, `./gradlew test` 통과.

## 2026-06-30 ~ 07-01 — 코스 경로 확대 시 길 이탈 → 코스 API 역할 분리

**유형:** 이슈 | 상태: ✅ 완료 (PR #24 develop 머지, 커밋 fbb5c54)
**관련:** `feature/course-track-resolution`, `course/service/CourseService.java`, `course/dto/CourseTrackResponse.java`, `course/dto/CourseDetailResponse.java`, `docs/API_SPEC.md`

### 배경 / 문제
프론트에서 갈맷길 코스를 지도에 그리면, **확대 시 경로 선이 각진 직선으로 길을 가로질러 이탈**(바다·건물 관통)하는 현상 보고.

### 원인
- 원본 GPX는 구간당 약 1,000~1,700개의 촘촘한 좌표(DB `course_track`에 풀해상도 저장).
- 그런데 응답 직전 `TrackSimplifier`가 **곡률을 무시한 균등 샘플링(단순 N분의 1)으로 무조건 200개**까지 깎음.
- 굽은 해안선에서 필요한 점이 버려져 점 사이를 직선으로 이으면 코너를 가로지름(현 오차). 줌아웃에선 1px 미만이라 안 보이지만 확대 시 도드라짐.
- 정밀 좌표 전용 엔드포인트(`/courses/track`)도 이전에 제거돼, 클라이언트가 정밀 경로를 받을 방법이 없는 상태.

### 결정 · 트레이드오프
- (검토) Douglas-Peucker(허용오차 기반) 솎기로 곡선을 살리는 안 → 목록 8m·단일 구간 1m로 구현했으나, 프론트가 **상세 지도를 목록(`/courses`) 데이터로 그리고 있어** 단일 구간 정밀도가 화면에 반영되지 않았고, 목록 8m도 확대 시 미세하게 각져 보임.
- (채택) 프론트와 협의해 **API 역할을 분리.** 프론트는 목록 조회만으로 지도를 그리므로: **① 목록 `/courses` = 최소 정보 + 원본 전체 좌표**(솎기 완전 제거 → 확대해도 정확), **② 상세 `/courses/{sectionId}` = 좌표 없이 코스 정보만**(설명 패널용). 좌표 전송을 목록 한 곳으로 일원화.
- 트레이드오프: 목록 응답이 커짐(솎기 없이 23구간 전체 좌표). 지도 1회 로드용이고 gzip이 잘 먹는 좌표 JSON이라 수용. 이 결정으로 `TrackSimplifier`(+테스트)는 불필요해져 삭제.
- 도로 스냅/지도매칭(OSRM)은 원인이 자체 다운샘플링이라 불필요(과설계)로 판단.

### 결과
- **최종 계약(프론트 합의):** 좌표는 목록에서, 코스 설명은 상세에서.
  - `GET /courses` (목록, 배열) — `sectionId·courseName·courseType·sectionName·difficulty` + `track`(**원본 전체 좌표**, 솎기 없음). 지도 폴리라인용.
  - `GET /courses/{sectionId}` (상세, 단일 객체) — `route·routeDetail·imageUrl` 포함 코스 정보. **`track` 없음.** 설명 패널용.
- `CourseService` 분리, DTO를 용도별 2개(`CourseTrackResponse`·`CourseDetailResponse`)로 분리, 기존 `CourseResponse`·`TrackSimplifier`(+테스트) 제거.
- 검증: `CourseServiceTest` 재작성(목록=전체좌표, 상세=좌표없이 정보), `./gradlew test` 통과(단, `@SpringBootTest` 컨텍스트 테스트는 로컬 DB 필요 → 단위 테스트로 검증).
- ⚠️ **응답 스키마 변경(breaking)** — 프론트는 지도 좌표를 목록 `track`, 구간 설명을 상세 응답에서 받도록 전환 합의됨. 상세 명세는 `docs/API_SPEC.md` 코스 섹션.

---

> 🗂 **이하 항목은 git 커밋·PR 이력과 문서를 근거로 사후 복원한 기록입니다** (2026-06-09 ~ 06-30). 커밋/문서에 남은 사실만 정리했고, 기록에 없는 트러블슈팅은 포함하지 않았습니다.

## 2026-06-30 — API 명세서 필드 표 보강 및 문서 현행화

**유형:** 문서 | 상태: ✅ 완료 | 🗂 git 이력 기반 복원
**관련:** 커밋 566ef3a, `docs/API_SPEC.md`, `CLAUDE.md`

### 진행 / 결과
- Swagger UI가 보기 어렵다는 의견에 따라, 전 API에 **요청/응답 필드별 한글 설명 표**(필드·타입·필수·설명)를 추가해 프론트 연동용 명세로 보강.
- `CLAUDE.md` 디렉토리 구조에 누락된 도메인(facility/wellness/weather/apilog/batch) 반영, 연구 문서(WEATHER/WELLNESS)를 구현 완료 상태로 현행화.

## 2026-06-30 — 코스별 현재 날씨/미세먼지 API (기상청 + 에어코리아)

**유형:** 기능 | 상태: ✅ 완료 | 🗂 git 이력 기반 복원
**관련:** PR #23, 커밋 139f882·c274572·48c1cea·f85db9c, `weather/`, `batch/WeatherBatch`

### 배경 / 문제
코스 상세에 "지금 날씨 + 미세먼지"를 제공. 동적 데이터라 실시간성과 외부 API 장애 내성을 동시에 확보해야 함.

### 진행 / 해결
- 위경도 → 기상청 격자(nx,ny) 변환 유틸 `GridConverter` 구현(Lambert 투영 포팅, 단위테스트 통과).
- 공공 API 3종(기상청 단기예보, 에어코리아 대기오염/측정소정보) 조합: 실황+예보로 날씨 완성, 실시간+측정소목록을 측정소명으로 합쳐 좌표 포함.
- **시간당 배치로 DB 적재 → 요청 시 DB만 조회**(외부호출 0). 출발점 격자/최근접 측정소 매핑.

### 결정 · 트레이드오프
- KTO 외 공공데이터라 DB 적재 무방. 갱신주기 ~1시간이라 시간당 배치 = 실시간과 신선도 차이 거의 없음 + 외부 장애에 강함.

### 결과
`GET /weather/courses/{sectionId}` → `{ weather, airQuality }`. 상세는 `docs/WEATHER_IMPLEMENTATION.md`.

## 2026-06-29 — 주차장 구간 매칭 개선 (2km + 다중 구간)

**유형:** 리팩토링 | 상태: ✅ 완료 | 🗂 git 이력 기반 복원
**관련:** PR #21, 커밋 8bf9264, `facility/`

### 진행 / 결과
주차장-구간 매칭을 **출발/도착점 2km 이내** 기준으로 변경하고, 한 주차장이 여러 구간에 걸치면 각 구간에 중복 노출(`sectionIds`에 모두 포함)되도록 개선.

## 2026-06-29 — 미사용 `GET /courses/track` 제거

**유형:** 리팩토링 | 상태: ✅ 완료 | 🗂 git 이력 기반 복원
**관련:** PR #20, 커밋 a1faadc

### 진행 / 결과
사용되지 않던 구간 정밀 경로 엔드포인트 제거. (※ 이후 2026-06-30 트랙 확대 이탈 이슈에서, 정밀 경로 제공 수단이 사라진 점이 원인 분석에 영향)

## 2026-06-25 — 웰니스 API (한국관광공사 웰니스 관광정보)

**유형:** 기능 | 상태: ✅ 완료 | 🗂 git 이력 기반 복원
**관련:** PR #16·#18, 커밋 0d45285·95e8163, `wellness/`

### 배경 / 문제
공모전 핵심 규정 **"한국관광공사 OpenAPI 필수 활용"** 충족. 기존 외부 API는 전부 부산시 데이터라 KTO API가 0개였음. "갈맷길 러닝 후 회복" 컨셉으로 온천·스파 등 안내.

### 진행 / 해결 · 결정
- KTO 웰니스 관광정보를 **실시간 호출**(DB 미저장 — "데이터 활용"을 심사에 드러내기 유리).
- 코스 **종료 지점** 기준 반경 내 거리순, 반경 내 없으면 부산 전역 폴백. 회복 3종 필터를 빼고 **전체 테마 반환 → 프론트 필터**로 확정.

### 결과
`GET /wellness/courses/{sectionId}`, `GET /wellness/{contentId}`. 조사·설계는 `docs/WELLNESS_API_RESEARCH.md`.

## 2026-06-25 — 코스별 편의시설 묶음 API + 주차장 구간 매칭

**유형:** 기능 | 상태: ✅ 완료 | 🗂 git 이력 기반 복원
**관련:** PR #17, 커밋 0bbf21e, `facility/`

### 진행 / 결과
구간의 화장실+주차장을 한 번에 타입별로 묶어 반환하는 `GET /facilities/courses/{sectionId}` 추가(프론트 1회 호출로 필터). 주차장 구간 매칭 로직 도입.

## 2026-06-25 — 부산 공영주차장 DB 적재

**유형:** 기능 | 상태: ✅ 완료 | 🗂 git 이력 기반 복원
**관련:** PR #15, 커밋 d5f68ea, `facility/`

### 진행 / 결과
부산 공영주차장 정보를 DB에 적재(정적 공공데이터 → DB 저장 원칙). 매일 배치 갱신 대상에 포함.

## 2026-06-23 — 코스/화장실 DB 저장 + 일일 배치 전환

**유형:** 리팩토링 | 상태: ✅ 완료 | 🗂 git 이력 기반 복원
**관련:** PR #14, 커밋 65c2287·378fcf1·8d598e0, `course/`·`facility/`·`batch/PublicDataBatch`

### 배경 / 결정
정적 편의시설·POI 공공데이터는 매 요청마다 외부 API를 호출하면 비효율. **데이터 소스 원칙**을 정리(KTO=실시간, 정적 공공데이터=DB 적재, 동적=시간당, 자체=DB)하고 코스/화장실을 DB 저장 + 일일 배치 갱신으로 전환.

### 결과
요청 시 외부호출 제거(빠름·장애 내성). 응답/요청 DTO에 Swagger `@Schema` 한글 설명·예시 추가.

## 2026-06-22 — 갈맷길 화장실 편의시설 API

**유형:** 기능 | 상태: ✅ 완료 | 🗂 git 이력 기반 복원
**관련:** 커밋 2c2a91e, `facility/`

### 진행 / 결과
갈맷길 주변 화장실 목록 API 추가(`GET /facilities/restrooms`, 구간 필터 지원). 편의시설 도메인 시작.

## 2026-06-18 — API 호출 이력 DB 로깅

**유형:** 기능 | 상태: ✅ 완료 | 🗂 git 이력 기반 복원
**관련:** 커밋 5d523fb, `apilog/`

### 진행 / 결과
요청을 필터로 가로채 호출 이력을 **비동기로 DB 저장**(로깅 실패가 응답에 영향 주지 않도록 격리). 운영 모니터링 기반.

## 2026-06-17~18 — Swagger UI 도입 + 한글 주석 + HTTPS 프록시 인식

**유형:** 기능 | 상태: ✅ 완료 | 🗂 git 이력 기반 복원
**관련:** PR #10·#12·#13, 커밋 2c87ce5·1507e43·63da567, `config/OpenApiConfig`

### 진행 / 해결
- SpringDoc 기반 Swagger UI 추가, `@Tag`/`@Operation` 한글 주석으로 문서화.
- **이슈 해결:** 리버스 프록시(Nginx) 뒤에서 Swagger가 HTTP로 인식되던 문제 → 프록시 헤더 기반 HTTPS 인식 수정.

## 2026-06-16~18 — 갈맷길 코스 API (목록/트랙/단일 구간)

**유형:** 기능 | 상태: ✅ 완료 | 🗂 git 이력 기반 복원
**관련:** PR #7·#8·#9, 커밋 a04ef33·9f28927·ba043d3·15a0002, `course/`

### 진행 / 결과
- 갈맷길 코스 목록 `GET /courses`, 지도용 솎은 트랙 포함, 단일 구간 `GET /courses/{sectionId}` 추가.
- GPX 파싱 → DB 적재, 표시용 좌표 솎기(`TrackSimplifier`) 도입. (※ 이 균등 솎기가 후일 확대 이탈 이슈의 원인이 됨 — 06-30 항목 참고)
- API_SPEC를 도메인(auth/user/course)별로 정리.

## 2026-06-11~12 — 인증: Spring Security + JWT + 카카오 로그인

**유형:** 기능 | 상태: ✅ 완료 | 🗂 git 이력 기반 복원
**관련:** PR #6, 커밋 8d37369·56d74e7·554433e·d329098·ce4d6c3, `auth/`·`user/`

### 배경 / 결정
React Native 앱 전용(웹 없음). 카카오 OAuth는 프론트에서 처리하고 **백엔드는 토큰 검증 + JWT 발급**만 담당.

### 진행 / 결과
Spring Security 기반 설정, `JwtProvider`(발급/검증), User·Device 엔티티, `POST /auth/kakao`(가입/로그인 통합), JWT 필터 + `GET /users/me`. 전체 흐름은 `docs/KAKAO_AUTH.md`.

## 2026-06-09~11 — 프로젝트 셋업 (문서·배포·로컬 환경)

**유형:** 인프라 | 상태: ✅ 완료 | 🗂 git 이력 기반 복원
**관련:** PR #1~#5, 커밋 c073eb2(초기) ~ 33cf642

### 진행 / 결과
- 프로젝트 초기화, `docs/` 구조 정비(배포/DB/로컬 개발/Git 가이드), `application-local.yml` git 추적 제외.
- SSH 터널 기반 로컬 개발 환경, 카카오 로그인 설계 문서, **하이브리드 Git 플로우**(작은 작업 develop 직접 / 기능 feature→PR) 채택.
