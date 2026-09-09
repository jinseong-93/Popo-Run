# Popo-Run API 명세서

> 백엔드 API 명세. 기능 추가 시 해당 도메인 섹션에 함께 갱신합니다.
> 도메인 구분은 코드 패키지(`auth`·`user`·`course`…)와 일치시킵니다.

## 개요

| 항목 | 값 |
|------|-----|
| Base URL (운영) | `https://popo-run.ddns.net` |
| Base URL (로컬) | `http://localhost:8080` |
| 응답 형식 | 공통 래퍼 `ApiResponse` (아래) |
| 인증 | JWT (`Authorization: Bearer {token}`) — 카카오 로그인으로 발급 |
| 인코딩 | UTF-8 |
| 인터랙티브 문서 | `{Base URL}/swagger-ui.html` (Swagger UI — 브라우저에서 호출 테스트) |
| 읽기용 명세 페이지 | `{Base URL}/docs/` (이 문서를 웹 페이지로 정리한 프론트 공유용 — `static/docs/index.html`, **API 변경 시 함께 갱신**) |

> 이 마크다운은 프론트가 바로 보고 연동할 수 있게 **API URL · 요청값 · 응답값 · 필드별 한글 설명**을 표로 정리한 명세서입니다. (Swagger UI는 브라우저 호출 테스트용으로 병행 사용)

> **필드 표 보는 법** — `필수` 열: `✓`=필수, `-`=선택/응답필드. `타입`은 JSON 기준(string/int/double/boolean/object/array). 좌표는 모두 위도(`lat`)·경도(`lng`) double.

## 공통 응답 형식

```json
// 성공
{ "success": true, "message": "ok", "data": { ... } }

// 실패
{ "success": false, "message": "에러 사유", "data": null }
```

## 인증 방식

1. `POST /auth/kakao`로 로그인 → 응답의 `accessToken`(JWT) 저장
2. 인증이 필요한 API는 헤더에 `Authorization: Bearer {JWT}` 첨부
3. 토큰 없음/만료/위조 시 `401`

## 에러 코드

| HTTP | message | 발생 상황 |
|------|---------|-----------|
| 400 | 잘못된 입력입니다. / (필드 메시지) | 유효성 검증 실패, 잘못된 본문 |
| 401 | 인증이 필요합니다. | 토큰 없음/만료/위조 |
| 401 | 유효하지 않은 카카오 토큰입니다. | 카카오 토큰 검증 실패 |
| 400 | 필수 약관에 동의해야 가입할 수 있습니다. | 신규 가입인데 `consents` 누락 |
| 400 | 가입된 회원이 아닙니다. 앱에서 먼저 가입해주세요. | 백오피스 웹 로그인인데 미가입 계정 |
| 403 | 권한이 없습니다. | 권한 부족 |
| 404 | 리소스를 찾을 수 없습니다. | 대상 없음 |
| 409 | 이미 사용 중인 닉네임입니다. | `PATCH /users/me`로 남이 쓰는 닉네임 저장 시도 |
| 500 | 서버 오류가 발생했습니다. | 내부 오류 |
| 503 | 외부 데이터를 불러올 수 없습니다. 잠시 후 다시 시도해주세요. | 공공 API 호출 실패/타임아웃 |

## API 목록 (도메인별)

### 🔐 인증 (Auth)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `POST /auth/kakao` | 카카오 로그인 (가입/로그인 통합) — **앱용**, SDK 액세스 토큰 전달 | 공개 |
| `POST /auth/kakao/check` | 카카오 가입 여부 확인 — **가입도 로그인도 하지 않음** | 공개 |
| `GET /auth/kakao/login-url` | 카카오 인가 페이지 URL — **웹용** (`purpose`로 백오피스/탈퇴 구분) | 공개 |
| `POST /auth/kakao/web` | 카카오 웹 로그인 (인가 코드 교환) — **웹용(백오피스·탈퇴), 가입 안 됨** | 공개 |
| `POST /auth/test-login` | 테스트 로그인 (개발용 — 운영 전 제거 예정) | 공개 |

### 🔔 알림 (Notification)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /notifications/unread` | 안 읽은 알림 전체 (홈 알림 아이콘 빨간 표시 판단용) | JWT |
| `GET /notifications` | 전체 알림 — 커서 기반 무한 스크롤 (기본 20개) | JWT |
| `PATCH /notifications/{notificationId}/read` | 알림 하나 읽음 처리 | JWT |
| `PATCH /notifications/read-all` | 알림 모두 읽음 처리 | JWT |

### 👤 회원 (User)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /users/me` | 내 정보 조회 | JWT |
| `PATCH /users/me` | 내 정보 수정 (온보딩 기본정보 입력 · 마이페이지 수정 공용) | JWT |
| `POST /users/me/profile-image` | 프로필 이미지 업로드 (S3 저장 후 URL 교체) | JWT |
| `PUT /users/me/device` | 푸시용 디바이스 정보 등록/갱신 (upsert) | JWT |
| `GET /users/nickname/check` | 닉네임 중복 확인 | JWT |
| `GET /users/withdrawal-reasons` | 탈퇴 사유 목록 (코드 + 화면 문구) | JWT |
| `DELETE /users/me` | 회원 탈퇴 (계정·관련 데이터 완전 삭제, **사유 필수**) | JWT |

### 🥾 코스 (Course)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /courses` | 갈맷길 코스 목록 (최소 정보 + 전체 경로 좌표, JWT 있으면 즐겨찾기 표시) | 공개 |
| `GET /courses/{sectionId}` | 단일 구간 상세 정보 (경로 좌표 제외) | 공개 |

### 🏠 홈 코스 카드 (Course Guide)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /course-guides` | 홈 화면 코스 카드 1~9 목록 | 공개 |
| `GET /course-guides/{courseNo}` | 코스 카드 상세 (소개 문구·설명 포함) | 공개 |

### ⭐ 즐겨찾기 (Favorite)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /favorites` | 내 즐겨찾기 구간 목록 (최신 등록순, 코스 정보 포함) | JWT |
| `POST /favorites/{sectionId}` | 구간 즐겨찾기 등록 (멱등) | JWT |
| `DELETE /favorites/{sectionId}` | 구간 즐겨찾기 해제 (멱등) | JWT |

### 🏃 러닝 기록 (Run)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `POST /runs` | 러닝 기록 저장 (구간 러닝 또는 자유 러닝, GPS 경로 선택) | JWT |
| `GET /runs` | 내 러닝 기록 목록 — 커서 기반 무한 스크롤(기본 20개) + 연/월/기간 필터 | JWT |
| `GET /runs/{runId}` | 러닝 기록 상세 (경로 좌표 포함) | JWT |
| `DELETE /runs/{runId}` | 러닝 기록 삭제 | JWT |

### 🏅 스탬프 (Stamp)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /stamps` | 스탬프 목록 (전체 + 내 획득 여부) | JWT |

### 🚻 편의시설 (Facility)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /facilities/restrooms` | 갈맷길 화장실 목록 (구간 필터 가능) | 공개 |
| `GET /facilities/courses/{sectionId}` | 구간별 편의시설 묶음 (화장실 + 주차장) | 공개 |

### 💊 약국 (Pharmacy)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /pharmacies/courses/{sectionId}` | 구간 출발/도착점 2km 이내 약국 (요일별 영업시간 포함) | 공개 |

### 🛁 목욕장 (Bath)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /baths/courses/{sectionId}` | 구간 출발/도착점 2km 이내 목욕탕·찜질방·사우나 | 공개 |

### 💆 웰니스 (Wellness)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /wellness/courses/{sectionId}` | 구간 출발/종료 지점 양쪽 인근 웰니스 스팟 (전체 테마, 가까운 쪽 거리순) | 공개 |
| `GET /wellness/{contentId}` | 웰니스 스팟 상세 | 공개 |

### 🍽 맛집 (Restaurant)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /restaurants/courses/{sectionId}` | 구간 출발/종료 지점 양쪽 인근 음식점 (가까운 쪽 거리순) | 공개 |
| `GET /restaurants/{contentId}` | 음식점 상세 | 공개 |

### 🗺 관광지 (Attraction)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /attractions` | 부산 관광지 전체 | 공개 |
| `GET /attractions/courses/{sectionId}` | 구간 **경로 전체** 반경 내 관광지 (가까운 순) | 공개 |
| `GET /attractions/{contentId}` | 관광지 상세 (개요·이용시간·주차·문의처) | 공개 |

### 🌤 날씨 (Weather)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /weather/courses/{sectionId}` | 구간 출발점 기준 현재 날씨 + 미세먼지 | 공개 |

### 📢 공지·이벤트 (Notice)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /notices` | 공지·이벤트 목록 (최신순, 본문 제외). `limit`으로 개수 제한 | 공개 |
| `GET /notices/{noticeId}` | 공지·이벤트 상세 (본문 포함) | 공개 |

### 🛠 백오피스 (Admin)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /admin/notices` | 공지·이벤트 목록 | ADMIN |
| `GET /admin/notices/{noticeId}` | 공지·이벤트 상세 | ADMIN |
| `POST /admin/notices` | 공지·이벤트 등록 | ADMIN |
| `POST /admin/notices/image` | 대표 이미지 업로드 (S3 저장 후 URL 반환) | ADMIN |
| `PATCH /admin/notices/{noticeId}` | 공지·이벤트 수정 (보낸 필드만) | ADMIN |
| `DELETE /admin/notices/{noticeId}` | 공지·이벤트 삭제 | ADMIN |

### ⚙️ 공통 (Common)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /health` | 서버 상태 체크 | 공개 |

### 추가 예정 (Phase 5)
| 도메인 | 예정 API |
|--------|----------|
| 🗺️ 관광 (Tour) | 명소·혼잡도 |
| 🏆 랭킹 (Rank) | 순위 |

## 인증 등급

| 등급 | 의미 |
|------|------|
| 공개 | 토큰 불필요 |
| JWT | 로그인한 회원 (`Authorization: Bearer {JWT}`) |
| ADMIN | 관리자 권한을 가진 회원. JWT의 `role` 클레임이 `ADMIN`이어야 하며, 아니면 `403` |

> 관리자 지정은 별도 가입 절차 없이 **DB에서 직접 부여**합니다 — `UPDATE users SET role = 'ADMIN' WHERE id = {회원ID};`
> 권한은 로그인 시점에 JWT에 담기므로, 권한을 바꾼 뒤에는 **재로그인해야** 반영됩니다.

## 데이터 소스 / 갱신

| 도메인 | 데이터 소스 | 제공 방식 |
|--------|------------|-----------|
| 코스 | 부산 갈맷길 공공데이터 | DB 적재 · 매일 배치 갱신 |
| 화장실 | 부산 갈맷길편의시설 OpenAPI | DB 적재 · 매일 배치 갱신 (구간 정보 원본 제공) |
| 주차장 | 부산광역시 공영주차장 정보 | DB 적재 · 매일 배치 갱신 (구간 출발/도착점 2km 매칭, 중복 가능) |
| 약국 | 국립중앙의료원 전국 약국정보 조회서비스 | DB 적재 · 매일 배치 갱신 (부산만, 구간 출발/도착점 2km 매칭, 중복 가능) |
| 목욕장 | 행정안전부 생활_목욕장업 | DB 적재 · 매일 배치 갱신 (부산 영업중만, 좌표를 EPSG:5174 → WGS84 변환 후 저장, 2km 매칭) |
| 웰니스 | 한국관광공사 웰니스 관광정보 | 실시간 호출 (DB 미저장) |
| 맛집 | 한국관광공사 국문 관광정보 서비스(음식점) | 실시간 호출 (DB 미저장) |
| 관광지 | 한국관광공사 국문 관광정보 서비스(관광지) | 실시간 호출 (DB 미저장, 부산 140곳, **구간 경로 전체** 2km 매칭) |
| 날씨 | 기상청 단기예보 | DB 적재 · **시간당** 배치 갱신 (출발점 격자) |
| 미세먼지 | 에어코리아 대기오염정보/측정소정보 | DB 적재 · **시간당** 배치 갱신 (출발점 최근접 측정소) |
| 러닝 기록 | 자체 (앱 GPS 데이터) | DB 저장 |

> 공공데이터는 백엔드가 호출하고 프론트는 우리 API만 호출합니다. 데이터 소스 원칙은 `docs/DEV_PLAN.md` 참고.

---

## 🔐 인증 (Auth)

### POST /auth/kakao

| 항목 | 값 |
|------|-----|
| URL | `POST /auth/kakao` |
| 인증 | 공개 |
| 설명 | 카카오 액세스 토큰을 검증하고 우리 서버 JWT를 발급. 신규면 가입, 기존이면 로그인 |

**요청 (Body)**

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `accessToken` | string | ✓ | 카카오에서 발급받은 액세스 토큰 |
| `consents` | object | △ | 약관 동의. **신규 가입 시 필수**, 기존 회원이면 무시 |
| `deviceToken` | string | - | 푸시 디바이스 토큰. `deviceOs`와 **함께** 보내면 `devices`에 등록/갱신(없으면 insert, 있으면 update) |
| `deviceOs` | string | - | `ANDROID` \| `IOS`. `deviceToken`과 함께 |

> 📌 **디바이스 토큰은 재발급될 때마다 [`PUT /users/me/device`](#put-usersmedevice)로 갱신**하는 게 기본입니다. 로그인의 `deviceToken`은 **최초 등록 편의용** — 둘 다 같은 upsert이고, 로그인만으로는 토큰 변경을 못 따라가므로 앱은 `PUT /users/me/device`도 함께 써야 합니다.

**`consents` 객체**

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `terms` | boolean | ✓ | 서비스 이용약관 동의 (`true`가 아니면 400) |
| `privacy` | boolean | ✓ | 개인정보 수집·이용 동의 (`true`가 아니면 400) |
| `location` | boolean | ✓ | 위치기반서비스 이용약관 동의 (`true`가 아니면 400) |
| `marketing` | boolean | - | 마케팅 정보 수신 동의 (선택). 가입 후 `PATCH /users/me`로 변경 가능 |

```json
{ "accessToken": "카카오 액세스 토큰",
  "consents": { "terms": true, "privacy": true, "location": true, "marketing": false },
  "deviceToken": "fcm-device-token", "deviceOs": "ANDROID" }
```

> **동의 흐름** — 앱은 두 가지 방식 중 편한 쪽을 쓰면 됩니다.
> 1. 로그인 전에 동의 화면을 띄우고 `consents`를 함께 전송 (권장 — 왕복 1회)
> 2. `consents` 없이 호출 → 신규 가입이면 `400`(`필수 약관에 동의해야 가입할 수 있습니다.`) → 동의 화면을 띄우고 `consents`를 담아 재요청
>
> 기존 회원은 `consents` 없이 호출해도 정상 로그인됩니다. 동의 시각은 서버에 기록됩니다(필수 3종 + 마케팅).

**응답 (`data`)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `accessToken` | string | 우리 서버 JWT. 이후 `Authorization: Bearer {값}`으로 사용 |
| `userId` | long | 회원 ID |
| `nickname` | string | 닉네임 |
| `isNewUser` | boolean | 신규 가입 여부 (true=이번 로그인에 신규 가입, 프론트 온보딩 분기용) |

> 신규 가입 시 카카오가 제공하는 닉네임·이메일(동의 시)을 초기값으로 저장합니다. 온보딩 화면의 초기값은 `GET /users/me`로 조회하고, 입력 결과는 `PATCH /users/me`로 저장하면 됩니다.

```json
{ "success": true, "message": "ok",
  "data": { "accessToken": "eyJhbGciOiJIUzI1NiJ9...", "userId": 1, "nickname": "포포러너", "isNewUser": true } }
```

- 에러: `401`(유효하지 않은 카카오 토큰), `400`(accessToken 누락 · 신규 가입인데 `consents` 누락 · 필수 약관 미동의 · **탈퇴 후 7일 미경과**), `503`(카카오 API 장애·타임아웃)

> **재가입 제한** — 탈퇴한 계정은 **7일이 지나야 다시 가입**할 수 있습니다. 제한 중에 이 API로 가입을 시도하면
> `400 탈퇴 후 7일이 지나야 다시 가입할 수 있습니다.`가 반환됩니다. 약관 동의를 받기 전에
> `POST /auth/kakao/check`로 미리 확인하면 사용자가 동의 화면을 거친 뒤 거부당하는 일을 막을 수 있습니다.
> (제한 검사는 약관 검사보다 먼저 수행됩니다.)
> ⚠️ **현재 임시 해제 (2026-08-28)** — 테스트 배포 기간 동안 재가입 제한이 **동작하지 않습니다**. 탈퇴 직후 같은 카카오 계정으로 바로 다시 가입됩니다(`rejoinableAt`도 내려오지 않음). 운영 배포 전 7일로 되돌립니다.

### POST /auth/kakao/check

| 항목 | 값 |
|------|-----|
| URL | `POST /auth/kakao/check` |
| 인증 | 공개 |
| 설명 | 카카오 액세스 토큰으로 **이미 가입된 회원인지만 확인**. 가입도 로그인도 하지 않음 |

> 약관 동의 화면을 띄울지 미리 판단할 때 씁니다. 이 API는 **계정을 만들지 않고 `lastLoginAt`도 건드리지 않습니다.**
> 실제 로그인/가입은 그대로 `POST /auth/kakao`가 담당합니다.

**요청 (Body)**

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `accessToken` | string | ✓ | 카카오 SDK가 발급한 액세스 토큰 |

```json
{ "accessToken": "kakao-access-token" }
```

**응답 (`data`)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `registered` | boolean | `true`=이미 가입된 회원, `false`=미가입 |
| `rejoinableAt` | string | **탈퇴 후 재가입 제한 중일 때만 내려옵니다.** 이 시각 이후에 가입 가능. 값이 있으면 약관 화면 대신 안내 화면을 띄우세요 |

```json
{ "success": true, "message": "ok", "data": { "registered": false } }
```

재가입 제한 중이면:

```json
{ "success": true, "message": "ok",
  "data": { "registered": false, "rejoinableAt": "2026-09-03T14:22:10" } }
```

**권장 흐름**

```
카카오 SDK 로그인 → accessToken 획득
   └─ POST /auth/kakao/check
        ├─ registered=true                    → POST /auth/kakao { accessToken }   → 로그인
        ├─ registered=false + rejoinableAt 있음 → 재가입 제한 안내 (가입 불가)
        └─ registered=false                    → 약관 동의 화면
                                               → POST /auth/kakao { accessToken, consents } → 가입
```

> 이 API 없이도 `POST /auth/kakao`를 `consents` 없이 호출해 `400`이 오면 미가입으로 판단할 수 있습니다.
> 다만 정상 분기를 에러로 처리하게 되고 기존 회원은 그 호출로 로그인까지 되어버리므로, 화면 분기 목적이면 이 API를 쓰세요.

- 에러: `400`(accessToken 누락), `401`(유효하지 않은 카카오 토큰), `503`(카카오 API 장애·타임아웃)

### GET /auth/kakao/login-url

| 항목 | 값 |
|------|-----|
| URL | `GET /auth/kakao/login-url?purpose={BACKOFFICE\|WITHDRAW}` |
| 인증 | 공개 |
| 설명 | **웹 전용.** 브라우저를 보낼 카카오 인가 페이지 URL을 반환. REST API 키가 프론트에 노출되지 않도록 서버가 생성 |

**요청 (Query)**

| 파라미터 | 타입 | 필수 | 설명 |
|----------|------|------|------|
| `purpose` | string | - | 로그인 용도. `BACKOFFICE`(기본) \| `WITHDRAW`. 용도마다 로그인 후 돌아올 `redirect_uri`가 다름 |

**응답**: `data`는 URL 문자열

```json
{ "success": true, "message": "ok",
  "data": "https://kauth.kakao.com/oauth/authorize?client_id=...&redirect_uri=...&response_type=code" }
```

- 에러: `503`(서버에 `kakao.rest-api-key` 또는 해당 용도의 `redirect-uri` 미설정)

### POST /auth/kakao/web

| 항목 | 값 |
|------|-----|
| URL | `POST /auth/kakao/web` |
| 인증 | 공개 |
| 설명 | **웹 전용(백오피스 · 회원 탈퇴 페이지).** 카카오가 `redirect_uri`로 돌려준 인가 코드를 액세스 토큰으로 교환해 JWT 발급 |

> 앱용 `POST /auth/kakao`와 달리 **가입시키지 않습니다.** 백오피스는 관리 도구이지 가입 창구가 아니고,
> 탈퇴 페이지는 미가입자면 지울 계정 자체가 없으므로, `users`에 없는 계정이면 `400`으로 거부합니다.
> 가입은 앱에서만 이뤄집니다.
>
> 카카오 JavaScript SDK v2는 팝업 로그인(`Kakao.Auth.login()`)을 제공하지 않고 인가 코드 리다이렉트만 지원하며,
> 코드→토큰 교환은 REST API 키가 필요해 서버에서 처리합니다.

**요청 (Body)**

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `code` | string | ✓ | 카카오 인가 코드 (`redirect_uri`의 `code` 파라미터). **1회용** |
| `purpose` | string | - | `BACKOFFICE`(기본) \| `WITHDRAW`. **인가 페이지 주소를 받을 때와 같은 값**이어야 함 |

```json
{ "code": "aBcD1234...", "purpose": "WITHDRAW" }
```

**응답 (`data`)** — `POST /auth/kakao`와 동일 스키마. `isNewUser`는 항상 `false`(가입하지 않으므로)

- 에러: `400`(가입된 회원이 아님 · code 누락), `401`(인가 코드 만료·재사용·redirect_uri 불일치), `503`(설정 누락 · 카카오 장애)

### POST /auth/test-login

| 항목 | 값 |
|------|-----|
| URL | `POST /auth/test-login` |
| 인증 | 공개 |
| 설명 | **프론트 개발용** — 카카오 없이 고정 테스트 계정으로 JWT를 발급. 응답 스키마는 `POST /auth/kakao`와 동일하므로 기존 로그인 처리 코드를 그대로 사용 |

**요청**: 본문 없음

**응답 (`data`)** — `POST /auth/kakao`와 동일 (`accessToken`·`userId`·`nickname`·`isNewUser`)

```json
{ "success": true, "message": "ok",
  "data": { "accessToken": "eyJhbGciOiJIUzI1NiJ9...", "userId": 99, "nickname": "테스트러너", "isNewUser": false } }
```

> 모든 호출이 **같은 테스트 계정 하나**로 로그인됩니다 (최초 호출 시 자동 생성). 발급된 JWT의 만료·사용법은 일반 로그인과 동일합니다. 개발 빌드에서만 노출하세요.
>
> ⚠️ **개발 단계 전용 — 운영(공모전 제출) 전 제거됩니다** (`DEV_PLAN.md` Phase 6 체크리스트). 이 API에 의존하는 코드는 개발 빌드로 한정하세요.

---

## 👤 회원 (User)

### GET /users/me

| 항목 | 값 |
|------|-----|
| URL | `GET /users/me` |
| 인증 | JWT (`Authorization: Bearer {JWT}`) |
| 설명 | 토큰의 사용자 정보를 반환 |

**요청**: 파라미터 없음 (헤더의 JWT로 사용자 식별)

**응답 (`data`)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `userId` | long | 회원 ID |
| `nickname` | string | 닉네임 |
| `name` | string | 이름 (온보딩 입력 전이면 `null`) |
| `email` | string | 이메일 (카카오 동의 시 가입 때 초기값, 미입력이면 `null`) |
| `profileImage` | string | 프로필 이미지 URL |
| `marketingAgreed` | boolean | 마케팅 정보 수신 동의 여부 (선택 약관, 마이페이지 토글용) |
| `courseDeviationAlert` | boolean | 코스 이탈 알림 on/off (기본 `true`, 설정 화면 토글용) |

```json
{ "success": true, "message": "ok",
  "data": { "userId": 1, "nickname": "포포러너", "name": "홍길동", "email": "runner@example.com",
            "profileImage": "https://k.kakaocdn.net/.../profile.jpg", "marketingAgreed": false,
            "courseDeviationAlert": true } }
```

- 에러: `401`(미인증), `404`(유저 없음)

### PATCH /users/me

| 항목 | 값 |
|------|-----|
| URL | `PATCH /users/me` |
| 인증 | JWT (`Authorization: Bearer {JWT}`) |
| 설명 | 이름·이메일·닉네임·마케팅 동의 중 **보낸 필드만 갱신** (null·빈 문자열은 무시). 온보딩 기본정보 입력과 마이페이지 수정 모두 이 API 사용 |

**요청 (Body)** — 모든 필드 선택

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `name` | string | - | 이름 (최대 50자) |
| `email` | string | - | 이메일 (형식 검증, 최대 100자) |
| `nickname` | string | - | 닉네임 (최대 50자). **중복이면 409** — 앞뒤 공백은 제거되고 대소문자는 구분하지 않음 |
| `marketingAgreed` | boolean | - | 마케팅 정보 수신 동의/철회. 보내지 않으면 기존 상태 유지 |
| `courseDeviationAlert` | boolean | - | **코스 이탈 알림 on/off.** 보내지 않으면 기존 상태 유지 |

```json
{ "name": "홍길동", "email": "runner@example.com", "nickname": "포포러너",
  "marketingAgreed": true, "courseDeviationAlert": false }
```

> **코스 이탈 알림은 서버가 보내지 않습니다.** 러닝 중 이탈 감지와 알림 표시는 앱이 직접 합니다
> (서버는 러닝 중 위치를 실시간으로 받지 않습니다 — 기록은 러닝이 끝난 뒤 한 번에 저장됩니다).
> 이 값은 **기기를 바꾸거나 앱을 다시 깔아도 설정이 유지되도록 서버가 보관**하는 용도입니다.
> 기본값은 `true`이며, `GET /users/me`로 함께 조회됩니다.

> 필수 약관(이용약관·개인정보·위치기반)은 가입 시점에 확정되며 이 API로 철회할 수 없습니다. 철회를 원하면 회원 탈퇴(`DELETE /users/me`)를 안내하세요.

**응답 (`data`)** — 수정 후의 내 정보 (`GET /users/me`와 동일 스키마)

```json
{ "success": true, "message": "ok",
  "data": { "userId": 1, "nickname": "포포러너", "name": "홍길동", "email": "runner@example.com",
            "profileImage": "https://k.kakaocdn.net/.../profile.jpg", "marketingAgreed": true,
            "courseDeviationAlert": false } }
```

- 에러: `400`(이메일 형식·길이 검증 실패), `401`(미인증), **`409`(이미 사용 중인 닉네임)**, `404`(유저 없음)

### GET /users/nickname/check

| 항목 | 값 |
|------|-----|
| URL | `GET /users/nickname/check?nickname={닉네임}` |
| 인증 | JWT (`Authorization: Bearer {JWT}`) |
| 설명 | 닉네임을 쓸 수 있는지 확인 (온보딩·프로필 수정 화면의 중복 확인 버튼용) |

**요청 (Query)**

| 파라미터 | 타입 | 필수 | 설명 |
|---------|------|------|------|
| `nickname` | string | ✓ | 확인할 닉네임. 공백만 보내면 400 |

**응답 (`data`)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `nickname` | string | 확인한 닉네임 — **앞뒤 공백을 제거한 값**(실제 저장될 형태) |
| `available` | boolean | 사용 가능하면 `true` |

```json
{ "success": true, "message": "ok", "data": { "nickname": "포포러너", "available": true } }
```

> **닉네임 규칙**
> - **대소문자를 구분하지 않습니다** — `Runner`와 `runner`는 같은 닉네임으로 봅니다.
> - **앞뒤 공백은 제거**되어 저장됩니다 — `" 러너 "`와 `"러너"`는 같습니다.
> - **지금 내가 쓰는 닉네임은 `available: true`** 입니다 (수정 화면에서 닉네임을 안 바꾸고 확인을 눌러도 통과).
>
> ⚠️ **이 결과는 참고용입니다.** 확인과 저장 사이에 다른 사람이 그 닉네임을 가져갈 수 있어서, `PATCH /users/me`가 **409로 실패할 수 있습니다.** 확인을 통과했더라도 저장 실패를 화면에서 처리해 주세요.
>
> 참고: 가입(`POST /auth/kakao`) 시에는 카카오 닉네임이 이미 쓰이고 있으면 **숫자를 붙여 자동으로 비켜갑니다**(예: `홍길동` → `홍길동3847`). 가입은 실패하지 않으며, 온보딩에서 사용자가 바꾸면 됩니다.

- 에러: `400`(닉네임 미입력·공백), `401`(미인증)

### PUT /users/me/device

| 항목 | 값 |
|------|-----|
| URL | `PUT /users/me/device` |
| 인증 | JWT (`Authorization: Bearer {JWT}`) |
| 설명 | 푸시 알림용 디바이스 토큰을 저장. **없으면 등록하고 있으면 갱신**(upsert) |

**요청 (Body)**

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `deviceToken` | string | ✓ | 푸시 디바이스 토큰(FCM 등), 최대 255자 |
| `deviceOs` | string | ✓ | 디바이스 OS — `ANDROID` \| `IOS` |

```json
{ "deviceToken": "fcm-device-token", "deviceOs": "ANDROID" }
```

**응답 (`data`)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `deviceOs` | string | 저장된 디바이스 OS |
| `created` | boolean | 이번 요청으로 **새로 등록**됐으면 `true`, 기존 정보를 갱신했으면 `false` |

```json
{ "success": true, "message": "ok", "data": { "deviceOs": "ANDROID", "created": true } }
```

> **언제 호출해야 하나** — FCM 토큰은 **앱 재설치·앱 데이터 삭제·장기 미사용**으로 수시로 바뀝니다. **토큰이 재발급될 때마다 이 API를 호출**해 주세요. 로그인 시에만 갱신하면 JWT가 살아 있는 동안 토큰이 바뀌어도 서버가 모르게 되어, 죽은 토큰으로 푸시를 보내게 됩니다.
>
> **회원당 한 대만 보관합니다.** 마지막으로 등록한 기기가 푸시 대상이 되며, 다른 기기에서 등록하면 이전 기기는 대상에서 빠집니다.
>
> **푸시 발송 범위** — 현재 서버는 **이벤트 등록 시에만** 폰 푸시를 보냅니다(카카오 푸시 경유). 대상은 **이 API로 토큰을 등록한 모든 회원**입니다. 수신 거부는 기기의 OS 알림 설정에서 처리하므로 서버는 별도 수신 동의를 두지 않습니다. 공지·스탬프·가입 등 나머지 알림은 인앱 조회(`GET /notifications`)로만 제공됩니다.
>
> 응답에 **토큰을 되돌려주지 않습니다** — 앱이 이미 가진 값이라 노출할 이유가 없습니다.

- 에러: `400`(`deviceToken`·`deviceOs` 누락), `401`(미인증), `404`(유저 없음)

### POST /users/me/profile-image

| 항목 | 값 |
|------|-----|
| URL | `POST /users/me/profile-image` |
| 인증 | JWT (`Authorization: Bearer {JWT}`) |
| 설명 | 프로필 이미지를 S3에 업로드하고 회원의 `profileImage` URL을 교체 |

**요청** — `multipart/form-data`

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `image` | file | ✅ | 이미지 파일 (jpg·png·webp, 최대 5MB) |

> 기존 이미지가 직접 업로드한 것(우리 S3 버킷 URL)이면 삭제 후 교체됩니다. 카카오 프로필 URL 등 외부 이미지는 그대로 두고 URL만 교체합니다.

**응답 (`data`)** — 수정 후의 내 정보 (`GET /users/me`와 동일 스키마)

```json
{ "success": true, "message": "ok",
  "data": { "userId": 1, "nickname": "포포러너", "name": "홍길동", "email": "runner@example.com",
            "profileImage": "https://runimages.s3.ap-northeast-2.amazonaws.com/profile/1/uuid.jpg" } }
```

- 에러: `400`(파일 누락·형식·크기 초과), `401`(미인증), `404`(유저 없음), `503`(S3 업로드 실패)

### GET /users/withdrawal-reasons

| 항목 | 값 |
|------|-----|
| URL | `GET /users/withdrawal-reasons` |
| 인증 | JWT |
| 설명 | 탈퇴 화면에 표시할 사유 목록을 **화면 문구까지 함께** 반환. **배열 순서가 곧 노출 순서** |

**응답 (`data`)** — 사유 객체 배열

| 필드 | 타입 | 설명 |
|------|------|------|
| `code` | string | 탈퇴 요청의 `reason`에 **그대로** 넣을 코드 |
| `label` | string | 화면에 표시할 문구 |
| `detailInput` | boolean | `true`면 **직접 입력칸을 띄우고** 그 값을 `detail`에 담아 보냅니다 |

```json
{ "success": true, "message": "ok",
  "data": [
    { "code": "NOT_USING_OFTEN",     "label": "앱을 자주 사용하지 않아요",       "detailInput": false },
    { "code": "MISSING_FEATURE",     "label": "원하는 기능이 없어요",           "detailInput": false },
    { "code": "INACCURATE_TRACKING", "label": "GPS·기록 측정이 부정확해요",     "detailInput": false },
    { "code": "USING_OTHER_APP",     "label": "다른 러닝 앱을 사용하게 됐어요", "detailInput": false },
    { "code": "TOO_MANY_BUGS",       "label": "앱 오류·버그가 자주 발생해요",   "detailInput": false },
    { "code": "OTHER",               "label": "기타 (직접 입력)",              "detailInput": true }
  ] }
```

> **문구를 앱에 하드코딩하지 마세요.** 오타를 고치거나 문구를 다듬을 때 앱을 다시 심사받아야 합니다.
> 이 API를 쓰면 서버만 고쳐도 앱·웹 탈퇴 페이지에 함께 반영됩니다.

> **`detailInput`으로 분기하세요** — 코드를 `OTHER`와 비교하지 않아도 됩니다. 나중에 직접 입력이 필요한 항목이 늘어도 앱은 그대로입니다.

- 에러: `401`(미인증)

### DELETE /users/me

| 항목 | 값 |
|------|-----|
| URL | `DELETE /users/me` |
| 인증 | JWT (`Authorization: Bearer {JWT}`) |
| 설명 | **회원 탈퇴** — 계정과 관련 데이터(디바이스·즐겨찾기·러닝 기록·알림·프로필 이미지)를 **완전 삭제**하고 카카오 연결도 끊음. 복구 불가 |

**요청 (Body)** — ⚠️ **탈퇴 사유는 필수입니다** (사용자 식별은 헤더의 JWT)

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `reason` | string | ✓ | 탈퇴 사유 코드 (아래 표) |
| `detail` | string | - | 직접 입력 (**최대 100자**). `OTHER`일 때만 저장되고, 다른 사유면 무시됩니다 |

```json
{ "reason": "OTHER", "detail": "코스가 부산에만 있어요" }
```

> **사유 코드와 화면 문구는 `GET /users/withdrawal-reasons`로 받으세요** (바로 위 항목).
> 문구를 앱에 하드코딩하면 오타 하나 고치는 데도 스토어 심사를 다시 받아야 합니다.

> **`detail` 100자는 바이트가 아니라 글자 수**입니다. 한글 100자도 그대로 들어갑니다.
> `OTHER`를 골랐는데 `detail`이 비어 있어도 탈퇴는 진행되며, 통계에서 "기타(미기재)"로 잡힙니다.

> **사유는 개인 식별자 없이 저장됩니다.** 별도 테이블에 `reason`·`detail`·`탈퇴시각`만 남고 `userId`·`kakaoId`는 기록하지 않으므로, 특정 개인과 연결되지 않습니다. 서비스 개선 통계용입니다.

**응답**: `data` 없음

```json
{ "success": true, "message": "ok", "data": null }
```

> 개인정보 파기 원칙에 따라 소프트 삭제가 아닌 **완전 삭제**입니다. 프론트는 탈퇴 성공 후 저장된 JWT를 폐기하세요 — 삭제된 계정의 토큰으로 인증 API를 호출하면 `404`가 반환됩니다.

> **탈퇴 후 7일간 재가입할 수 없습니다.** 이를 위해 서버가 **카카오 회원번호와 탈퇴 시각만** 별도로 보관하며(닉네임·이메일·기록은 남기지 않음), 7일이 지나면 그 이력도 일일 배치가 삭제합니다. 7일이 지난 뒤 같은 카카오 계정으로 로그인하면 **신규 회원으로 가입**됩니다(`isNewUser: true`).
> ⚠️ **현재 임시 해제 (2026-08-28)** — 테스트 배포 기간 동안 재가입 제한이 **동작하지 않습니다**. 탈퇴 직후 같은 카카오 계정으로 바로 다시 가입됩니다(`rejoinableAt`도 내려오지 않음). 운영 배포 전 7일로 되돌립니다.

> 탈퇴 시 서버가 **카카오 연결 끊기**(`/v1/user/unlink`)도 호출해 카카오 '연결된 서비스' 목록에서 앱을 제거합니다. 카카오 장애 등으로 연결 끊기가 실패해도 **탈퇴는 정상 처리**되며(서버 로그에만 경고 기록), 응답은 동일하게 성공입니다.

> **웹 탈퇴 페이지도 있습니다** — `https://popo-run.ddns.net/withdraw/`
> 앱 설치 없이 계정을 삭제할 수 있는 URL을 요구하는 스토어(Google Play) 요건 때문에 만든 페이지로,
> 카카오 로그인 → 확인 → 이 API 호출까지 스스로 처리합니다. **Play Console 데이터 안전 섹션에 제출할 주소**입니다.
> 앱 내 탈퇴 화면은 이 페이지를 WebView로 감싸지 말고 **네이티브로** 만들어 주세요 — 앱은 이미 JWT가 있어
> 이 API를 바로 호출하면 되고, WebView는 앱의 로그인 상태를 물려받지 못해 재로그인이 필요합니다.

- 에러: `400`(**사유 누락** · `detail` 100자 초과 · 없는 사유 코드), `401`(미인증), `404`(유저 없음)

---

## 🥾 코스 (Course)

> 두 API는 **역할이 다릅니다.** 목록은 **지도에 경로를 그리기 위한 좌표**를, 상세는 **구간 설명 정보**를 담당합니다. 프론트는 목록으로 지도를 그리고, 구간을 선택하면 상세로 설명을 채웁니다.

---

### GET /courses

| 항목 | 값 |
|------|-----|
| URL | `GET /courses` |
| 인증 | 공개 (JWT를 담아 호출하면 `favorite`에 즐겨찾기 여부 표시) |
| 설명 | 9개 코스 23개 구간의 최소 정보 + **전체 경로 좌표**를 반환. 한 번 호출로 전체 갈맷길을 지도에 그림 |

**요청**: 파라미터 없음. `Authorization: Bearer {JWT}` 헤더는 **선택** — 있으면 즐겨찾기 여부가 반영되고, 없으면(비로그인) `favorite`이 전부 `false`

**응답 (`data` = 배열, 항목 필드)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `sectionId` | string | 코스-구간 식별자 (예: `1-1`). 상세 조회의 파라미터로 사용 |
| `courseName` | string | 코스명 (예: `1코스`) |
| `courseType` | string | 코스 타입 (예: `1`) |
| `sectionName` | string | 구간명 (예: `1-1 구간`) |
| `difficulty` | string | 난이도 (`하` \| `중` \| `상`) |
| `favorite` | boolean | 즐겨찾기 여부 (JWT 없이 호출하면 항상 `false`) |
| `distanceKm` | double | 구간 **총 거리**(km). 경로 좌표로 계산한 실측값 (소수 둘째 자리) |
| `estimatedMinutes` | int | **예상 소요시간**(분). `distanceKm` × 조깅 페이스 7분30초/km |
| `track` | array | 지도 표시용 **전체 경로 좌표** 배열 (polyline용, 원본 해상도) |
| `track[].lat` | double | 위도 |
| `track[].lng` | double | 경도 |

```json
{ "success": true, "message": "ok",
  "data": [
    { "sectionId": "1-1", "courseName": "1코스", "courseType": "1", "sectionName": "1-1 구간",
      "difficulty": "하", "favorite": true, "distanceKm": 11.36, "estimatedMinutes": 85,
      "track": [ { "lat": 35.315959, "lng": 129.262139 }, "..." ] }
  ] }
```

- `track`은 DB의 원본 좌표를 **솎지 않고 그대로** 반환 (확대해도 경로가 길을 벗어나지 않음)
- `distanceKm`은 `track` 좌표를 이어 계산한 값이다. `routeDetail`의 구간별 거리는 공공데이터 반올림값이라 합계가 실측과 최대 2km 어긋나므로, **총 거리는 `distanceKm`을 쓴다**
- `estimatedMinutes`는 시속 8km(7분30초/km) 조깅 기준으로 환산한 값이다. `routeDetail`의 시간은 갈맷길이 제공하는 **도보 기준**(≈20분/km)이라 러닝 앱에는 맞지 않으므로, **예상 소요시간은 `estimatedMinutes`를 쓴다**
- 에러: `503`(공공 API 호출 실패)

### GET /courses/{sectionId}

| 항목 | 값 |
|------|-----|
| URL | `GET /courses/{sectionId}` |
| 인증 | 공개 |
| 설명 | 특정 구간의 **상세 정보**를 반환 (경로 좌표는 제외 — 지도는 목록의 `track` 사용) |

**요청 (Path)**

| 파라미터 | 타입 | 필수 | 설명 |
|----------|------|------|------|
| `sectionId` | string | ✓ | 코스-구간 식별자 (예: `1-1`) |

**응답 (`data`)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `sectionId` | string | 코스-구간 식별자 (예: `1-1`) |
| `courseName` | string | 코스명 (예: `1코스`) |
| `courseType` | string | 코스 타입 (예: `1`) |
| `sectionName` | string | 구간명 (예: `1-1 구간`) |
| `route` | string | 전체 경유지 (예: `임랑해수욕장 ~ 칠암항 ~ 일광해수욕장`) |
| `routeDetail` | string | 구간 상세 (경유지별 거리/시간 체인, 예: `임랑해수욕장 - (2.5km / 50분) - 칠암항 - ...`) |
| `distanceKm` | double | 구간 **총 거리**(km). 경로 좌표로 계산한 실측값 (소수 둘째 자리) |
| `estimatedMinutes` | int | **예상 소요시간**(분). `distanceKm` × 조깅 페이스 7분30초/km |
| `difficulty` | string | 난이도 (`하` \| `중` \| `상`) |
| `imageUrl` | string | 코스 대표 이미지 URL |

```json
{ "success": true, "message": "ok",
  "data": {
    "sectionId": "1-1", "courseName": "1코스", "courseType": "1", "sectionName": "1-1 구간",
    "route": "임랑해수욕장 ~ 칠암항 ~ 일광해수욕장",
    "routeDetail": "임랑해수욕장 - (2.5km / 50분) - 칠암항 - (2.0km / 40분) - 부경대학교수산과학연구소",
    "distanceKm": 11.36, "estimatedMinutes": 85,
    "difficulty": "하", "imageUrl": "https://www.busan.go.kr/galmaetgil/tour0101" } }
```

- `routeDetail`의 거리·시간은 갈맷길 공공데이터 원문(도보 기준)이다. 총 거리·예상시간은 `distanceKm`·`estimatedMinutes`를 쓴다
- 에러: `404`(없는 구간)

---

## 🏠 홈 코스 카드 (Course Guide)

> 홈 화면 "어디로 달려볼까요?"에 뿌리는 **갈맷길 1~9코스 소개 카드**. `GET /courses`(구간 단위, 공공데이터)와 별개인 편집용 콘텐츠로, 서버에 고정 9건이 내장돼 있다(별도 적재·수정 불필요, 문구 변경 시 재배포).

### GET /course-guides

| 항목 | 값 |
|------|-----|
| URL | `GET /course-guides` |
| 인증 | 공개 |
| 설명 | 1~9코스 카드를 번호 순으로 반환 |

**응답 (`data[]`)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `courseNo` | int | 코스 번호 (1~9) |
| `name` | string | 코스명 (예: `갈맷길 1코스`) |
| `route` | string | 출발 → 도착 (예: `임랑 → 송정`) |
| `distanceKm` | double | 총 거리(km) |
| `durationHours` | int | 예상 소요시간(시간, 도보 기준) |
| `terrain` | string | 지형 구분 (`해안길` \| `도심길` \| `강변·해안길` \| `강변·숲길` \| `숲길`) |
| `imageUrl` | string | 카드 이미지 URL (앱 서버가 정적 서빙) |

```json
{ "success": true, "message": "ok",
  "data": [
    { "courseNo": 1, "name": "갈맷길 1코스", "route": "임랑 → 송정",
      "distanceKm": 27.5, "durationHours": 9, "terrain": "해안길",
      "imageUrl": "https://runimages.s3.ap-northeast-2.amazonaws.com/course-guide/course-01.jpg" }
  ] }
```

### GET /course-guides/{courseNo}

| 항목 | 값 |
|------|-----|
| URL | `GET /course-guides/{courseNo}` |
| 인증 | 공개 |
| 설명 | 코스 카드 상세 — 목록 필드 + 소개 문구·설명 |

**요청 (Path)**

| 파라미터 | 타입 | 필수 | 설명 |
|----------|------|------|------|
| `courseNo` | int | ✓ | 코스 번호 (1~9). 범위 밖이면 404 |

**응답 (`data`)** — 목록 필드 전부 + 아래

| 필드 | 타입 | 설명 |
|------|------|------|
| `catchphrase` | string | 한 줄 소개 (예: `동해에서 시작하는 첫 러닝`) |
| `description` | string | 코스 설명 (2~3문장) |

```json
{ "success": true, "message": "ok",
  "data": {
    "courseNo": 1, "name": "갈맷길 1코스", "route": "임랑 → 송정",
    "distanceKm": 27.5, "durationHours": 9, "terrain": "해안길",
    "catchphrase": "동해에서 시작하는 첫 러닝",
    "description": "임랑부터 송정까지 해수욕장을 잇는 부산 갈맷길의 출발점. 일출과 파도 소리를 벗 삼아 달리는 평탄한 해안 코스예요.",
    "imageUrl": "https://runimages.s3.ap-northeast-2.amazonaws.com/course-guide/course-01.jpg" } }
```

- 에러: `404`(코스 번호 1~9 밖)

---

## ⭐ 즐겨찾기 (Favorite)

> 회원이 갈맷길 **구간 단위**로 즐겨찾기를 등록/해제합니다. 코스 목록(`GET /courses`)을 JWT와 함께 호출하면 각 구간의 `favorite` 필드에 즐겨찾기 여부가 표시됩니다 (비로그인 호출은 전부 `false`).

### GET /favorites

| 항목 | 값 |
|------|-----|
| URL | `GET /favorites` |
| 인증 | JWT (`Authorization: Bearer {JWT}`) |
| 설명 | 내가 즐겨찾기한 구간 목록을 **최신 등록순**으로 반환 (구간의 코스 정보 포함) |

**요청**: 파라미터 없음 (헤더의 JWT로 사용자 식별)

**응답 (`data` = 배열, 항목 필드)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `sectionId` | string | 코스-구간 식별자 (예: `1-1`) |
| `courseName` | string | 코스명 (예: `1코스`) |
| `sectionName` | string | 구간명 (예: `1-1 구간`) |
| `routeDetail` | string | 구간 상세 (거리/시간 포함) |
| `difficulty` | string | 난이도 (`하` \| `중` \| `상`) |
| `imageUrl` | string | 코스 대표 이미지 URL |
| `createdAt` | string | 즐겨찾기 등록 시각 (ISO-8601) |

```json
{ "success": true, "message": "ok",
  "data": [
    { "sectionId": "1-1", "courseName": "1코스", "sectionName": "1-1 구간",
      "routeDetail": "임랑 - (2.5km/50분) - 칠암", "difficulty": "하",
      "imageUrl": "https://www.busan.go.kr/galmaetgil/tour0101",
      "createdAt": "2026-07-13T14:00:00" } ] }
```

- 에러: `401`(미인증)

### POST /favorites/{sectionId}

| 항목 | 값 |
|------|-----|
| URL | `POST /favorites/{sectionId}` |
| 인증 | JWT (`Authorization: Bearer {JWT}`) |
| 설명 | 구간을 즐겨찾기에 등록. **이미 등록된 구간이면 에러 없이 성공** (멱등 — 프론트 토글 연타·재시도 안전) |

**요청 (Path)**

| 파라미터 | 타입 | 필수 | 설명 |
|----------|------|------|------|
| `sectionId` | string | ✓ | 코스-구간 식별자 (예: `1-1`) |

**응답**: `data` 없음

```json
{ "success": true, "message": "ok", "data": null }
```

- 에러: `401`(미인증), `404`(없는 구간)

### DELETE /favorites/{sectionId}

| 항목 | 값 |
|------|-----|
| URL | `DELETE /favorites/{sectionId}` |
| 인증 | JWT (`Authorization: Bearer {JWT}`) |
| 설명 | 구간을 즐겨찾기에서 해제. **등록되어 있지 않아도 에러 없이 성공** (멱등) |

**요청 (Path)**: `POST`와 동일

**응답**: `data` 없음

```json
{ "success": true, "message": "ok", "data": null }
```

- 에러: `401`(미인증)

---

## 🏃 러닝 기록 (Run)

> 러닝 종료 시 앱이 결과(요약 + 실제 달린 GPS 경로)를 저장하고, 마이페이지에서 조회합니다.
> `sectionId`를 보내면 **갈맷길 구간 러닝**, 생략하면 **자유 러닝**으로 저장됩니다.
> 모든 API는 JWT 필요 — **본인 기록만** 조회/삭제할 수 있으며, 남의 기록은 404로 응답합니다.

### POST /runs

| 항목 | 값 |
|------|-----|
| URL | `POST /runs` |
| 인증 | JWT (`Authorization: Bearer {JWT}`) |
| 설명 | 러닝 종료 시 결과 저장. 요약 수치는 앱이 러닝 중 가지고 있던 값으로 그리므로 되돌려주지 않고, **`runId`와 이 러닝으로 획득한 스탬프(`acquiredStamps`)**만 반환 |

**요청 (Body)**

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `sectionId` | string | - | 달린 갈맷길 구간 (예: `2-2`). **생략하면 자유 러닝**. 없는 구간이면 404 |
| `startedAt` | string | ✓ | 러닝 시작 시각 (ISO-8601, 예: `2026-07-20T07:30:00`) |
| `endedAt` | string | ✓ | 러닝 종료 시각 — `startedAt` 이후여야 함 |
| `distanceMeters` | int | ✓ | 총 거리(m), 0 이상 |
| `durationSeconds` | int | ✓ | 운동 시간(초), 1 이상 — 일시정지 제외 값이라 종료-시작 시각과 다를 수 있음 |
| `cadenceSpm` | int | - | 평균 케이던스(spm, 분당 걸음 수), 1 이상. **생략 가능** — 측정하지 못했으면 안 보내면 된다 |
| `splitPaces` | array | - | km별 페이스(초/km) 정수 배열, 최대 200개. **생략 가능** (아래 규칙 참고) |
| `completed` | boolean | - | 구간을 끝까지 완주했는지. `true`면 **해당 구간의 완주 스탬프가 지급**된다. 생략하면 미완주 |
| `track` | array | - | 실제 달린 GPS 경로 `[{lat, lng}, ...]` (최대 50,000개). 생략 가능 |

```json
{ "sectionId": "2-2",
  "startedAt": "2026-07-20T07:30:00", "endedAt": "2026-07-20T08:10:00",
  "distanceMeters": 5200, "durationSeconds": 2130, "cadenceSpm": 168,
  "splitPaces": [418, 405, 409, 412, 404, 410],
  "completed": true,
  "track": [ { "lat": 35.1537, "lng": 129.1185 }, { "lat": 35.1540, "lng": 129.1190 } ] }
```

> **`completed` 규칙** — 서버는 거리로 완주를 추측하지 않습니다. GPS 오차·일시정지 때문에 실측 거리와 코스 거리는 늘 어긋나서, 임계값으로 가르면 실제로 완주한 사람이 스탬프를 못 받는 일이 생깁니다. 코스 진행도를 아는 **앱이 판단해서 보냅니다**. `sectionId`가 없는 자유 러닝이면 무시되고, 같은 구간을 다시 완주해도 스탬프는 한 번만 지급됩니다(획득 시 `STAMP` 알림 1건 생성).

> **`splitPaces` 규칙** — 각 값은 **그 1km 구간의 페이스**입니다(누적 평균 아님). 배열 길이는 `ceil(distanceMeters / 1000)`이고, `distanceMeters`가 1km로 나누어떨어지지 않으면 **마지막 항목은 자투리 구간**의 환산 페이스입니다 (예: 5,200m → 6개, 마지막은 0.2km 구간). 시간 기준은 `durationSeconds`와 동일하게 **일시정지를 제외**합니다. 서버는 합계를 검증하지 않고 받은 값을 그대로 저장합니다.

**응답 (`data`)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `runId` | long | 저장된 기록 ID (상세 조회·삭제에 사용) |
| `acquiredStamps` | array | 이 러닝으로 **획득한** 스탬프 — 획득한 게 없으면 **빈 배열**(`null` 아님). 항목 구조는 [`GET /stamps`](#get-stamps)와 동일 |

```json
{ "success": true, "message": "ok",
  "data": {
    "runId": 1,
    "acquiredStamps": [
      { "stampId": 5, "type": "COMPLETION", "sectionId": "2-2", "name": "2-2 구간 완주",
        "description": "2코스", "imageUrl": null, "acquired": true,
        "count": 5, "acquiredAt": "2026-08-31T09:12:00" }
    ] } }
```

> **완주할 때마다 획득합니다.** 같은 구간을 다시 완주해도 스탬프를 또 받으며, 이때 **`count`(획득 횟수)가 올라가고 `acquiredAt`이 최신으로 갱신**됩니다. 응답의 `count`는 **이번 획득까지 반영된 값**이라, 완료 화면에서 "2-2 구간 완주 · 5회"로 바로 보여줄 수 있습니다.
>
> 지금은 완주 스탬프뿐이라 최대 1개지만, 다른 종류가 추가되면 한 러닝에서 여러 개가 나올 수 있어 배열입니다.

- 에러: `400`(필수값 누락·음수·종료가 시작보다 이르면·좌표 5만 개 초과), `401`(미인증), `404`(없는 구간)

### GET /runs

| 항목 | 값 |
|------|-----|
| URL | `GET /runs?period={기간}&cursor={runId}&size=20` |
| 인증 | JWT (`Authorization: Bearer {JWT}`) |
| 설명 | 내 러닝 기록 목록을 **최신 시작 시각순**으로 반환. **커서 기반 무한 스크롤(기본 20개)**, 기간 필터 지원. 목록은 가볍게 **경로 좌표 제외** (경로는 상세에서) |

> ⚠️ **응답 구조가 배열 → 객체로 바뀌었습니다.** 기존 `data[]`를 바로 순회하던 코드는 `data.runs[]`로 바꿔야 합니다.

**요청 (Query)**

| 파라미터 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `period` | string | - | 기간 필터. **생략하면 전체**. `2026`(연) · `202608`(월) · `20260823~20260830`(기간, **양끝 날짜 포함**) |
| `cursor` | long | - | 직전 응답의 `nextCursor`. **첫 호출은 생략** |
| `size` | int | - | 한 번에 가져올 개수 (기본 `20`) |

- `totalCount`·`totalDistanceMeters`는 **그 기간 전체**의 집계다. 스크롤로 페이지를 넘겨도 값이 바뀌지 않아, "8월 35회 · 128.4km"처럼 화면 상단에 고정 표시하는 용도다
- 기간은 **러닝 시작 시각(`startedAt`) 기준**으로 거른다
- 형식이 맞지 않거나 없는 날짜(`202613`, `20260231`)면 `400`
- 끝나는 날 당일 기록이 빠지지 않도록 **종료일 다음 날 0시 직전까지** 포함한다

**응답 (`data`)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `runs` | array | 러닝 기록 목록 (최신 시작 시각순) |
| `nextCursor` | long | 다음 페이지 요청 시 `cursor`로 넘길 값. **더 없으면 null** |
| `hasNext` | boolean | 더 불러올 기록이 있는지 |
| `totalCount` | long | **조회 기간 전체**의 기록 수 — 페이지와 무관 |
| `totalDistanceMeters` | long | **조회 기간 전체**의 총 거리(m) — 페이지와 무관 |

**`runs[]` 항목 필드**

| 필드 | 타입 | 설명 |
|------|------|------|
| `runId` | long | 기록 ID (상세·삭제에 사용) |
| `course` | object | 달린 구간의 코스 정보 — **자유 러닝이면 null** |
| `course.sectionId` | string | 코스-구간 식별자 (예: `2-2`) |
| `course.courseName` | string | 코스명 (예: `2코스`) |
| `course.sectionName` | string | 구간명 (예: `2-2 구간`) |
| `startedAt` / `endedAt` | string | 러닝 시작/종료 시각 |
| `distanceMeters` | int | 총 거리(m) |
| `durationSeconds` | int | 운동 시간(초) |
| `paceSecondsPerKm` | int | 평균 페이스(초/km, 서버 계산) — **거리가 0이면 null** |
| `cadenceSpm` | int | 평균 케이던스(spm) — **앱이 보내지 않았으면 null** |
| `pointCount` | int | 저장된 경로 좌표 개수 (경로 미전송 시 0) |
| `createdAt` | string | 기록 저장 시각 |

```json
{ "success": true, "message": "ok",
  "data": {
    "runs": [
      { "runId": 2, "course": null,
        "startedAt": "2026-07-21T07:00:00", "endedAt": "2026-07-21T07:35:00",
        "distanceMeters": 4100, "durationSeconds": 2050, "paceSecondsPerKm": 500, "cadenceSpm": null,
        "pointCount": 980, "createdAt": "2026-07-21T07:35:03" },
      { "runId": 1,
        "course": { "sectionId": "2-2", "courseName": "2코스", "sectionName": "2-2 구간" },
        "startedAt": "2026-07-20T07:30:00", "endedAt": "2026-07-20T08:10:00",
        "distanceMeters": 5200, "durationSeconds": 2130, "paceSecondsPerKm": 410, "cadenceSpm": 168,
        "pointCount": 1240, "createdAt": "2026-07-20T08:10:05" } ],
    "nextCursor": 1,
    "hasNext": true,
    "totalCount": 35,
    "totalDistanceMeters": 128400 } }
```

**호출 예시**

```
GET /runs                              전체, 최신 20개
GET /runs?cursor=1                     이어서 다음 20개
GET /runs?period=202608                2026년 8월 기록
GET /runs?period=2026                  2026년 기록
GET /runs?period=20260823~20260830     그 주 기록 (8/23~8/30 포함)
GET /runs?period=202608&cursor=1       필터를 유지한 채 다음 묶음
```

- 에러: `400`(period 형식 오류), `401`(미인증), `404`(cursor가 내 기록이 아니거나 없음)

### GET /runs/{runId}

| 항목 | 값 |
|------|-----|
| URL | `GET /runs/{runId}` |
| 인증 | JWT (`Authorization: Bearer {JWT}`) |
| 설명 | 기록 상세 — 목록과 동일한 요약 + **실제 달린 경로 좌표(`track`)** 포함. "내가 달린 경로" 지도 표시용 |

**요청 (Path)**

| 파라미터 | 타입 | 필수 | 설명 |
|----------|------|------|------|
| `runId` | long | ✓ | 기록 ID |

**응답 (`data`)** — `GET /runs` 항목 필드 + `track`

| 필드 | 타입 | 설명 |
|------|------|------|
| `splitPaces` | array | km별 페이스(초/km) — **앱이 보내지 않았으면 `null`**. 1km를 못 채운 러닝은 빈 배열이 아니라 1개짜리 배열 |
| `track` | array | 실제 달린 GPS 경로 `[{lat, lng}, ...]` — 저장하지 않았으면 빈 배열 |

```json
{ "success": true, "message": "ok",
  "data": { "runId": 1,
    "course": { "sectionId": "2-2", "courseName": "2코스", "sectionName": "2-2 구간" },
    "startedAt": "2026-07-20T07:30:00", "endedAt": "2026-07-20T08:10:00",
    "distanceMeters": 5200, "durationSeconds": 2130, "paceSecondsPerKm": 410, "cadenceSpm": 168,
    "splitPaces": [418, 405, 409, 412, 404, 410],
    "pointCount": 2, "track": [ { "lat": 35.1537, "lng": 129.1185 }, { "lat": 35.1540, "lng": 129.1190 } ],
    "createdAt": "2026-07-20T08:10:05" } }
```

- 에러: `401`(미인증), `404`(없는 기록이거나 남의 기록)

### DELETE /runs/{runId}

| 항목 | 값 |
|------|-----|
| URL | `DELETE /runs/{runId}` |
| 인증 | JWT (`Authorization: Bearer {JWT}`) |
| 설명 | 기록 삭제 (오입력 정리용) |

**요청 (Path)**: `GET /runs/{runId}`와 동일

**응답**: `data` 없음

```json
{ "success": true, "message": "ok", "data": null }
```

- 에러: `401`(미인증), `404`(없는 기록이거나 남의 기록)

---

## 🏅 스탬프 (Stamp)

> 갈맷길 구간을 완주하면 그 구간의 **완주 스탬프**를 받습니다. 스탬프는 **러닝 저장(`POST /runs`)의 `completed: true`로 지급**되며, 이 도메인은 조회만 담당합니다.
>
> 구간마다 완주 스탬프가 1개씩 있고(구간 수만큼), **완주할 때마다 다시 획득**합니다. 재획득하면 새 스탬프가 생기는 게 아니라 **`count`(획득 횟수)가 올라가고 `acquiredAt`이 최신으로 갱신**됩니다 — 스탬프북을 `1-1 구간 완주 · 5회 · 2026. 8. 30.` 형태로 그리기 위한 구조입니다. 획득할 때마다 `STAMP` 알림이 1건 생깁니다.
>
> 스탬프 종류(`type`)는 지금 `COMPLETION`(구간 완주) 하나입니다. 다른 기준의 스탬프가 추가되면 `type`이 늘어나므로, 앱은 **모르는 `type`을 만나도 깨지지 않게** 처리해 주세요.

### GET /stamps

| 항목 | 값 |
|------|-----|
| URL | `GET /stamps` |
| 인증 | JWT (`Authorization: Bearer {JWT}`) |
| 설명 | 전체 스탬프를 내 획득 여부와 함께 반환. **미획득 스탬프도 포함**되므로 스탬프북 화면을 그대로 그릴 수 있음 |

**응답 (`data`: 배열)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `stampId` | long | 스탬프 ID |
| `type` | string | 스탬프 종류 — 현재 `COMPLETION`(구간 완주) |
| `sectionId` | string | 묶인 갈맷길 구간 (예: `1-1`). 구간과 무관한 스탬프면 `null` |
| `name` | string | 이름 (예: `1-1 구간 완주`) |
| `description` | string | 설명 (완주 스탬프는 코스명, 없으면 `null`) |
| `imageUrl` | string | 뱃지 이미지 URL — **아직 없어서 `null`** |
| `acquired` | boolean | 내가 획득했는지 |
| `count` | int | **획득 횟수** — 미획득이면 `0`. 같은 구간을 다시 완주하면 올라감 |
| `acquiredAt` | string | **가장 최근** 획득 시각 — 미획득이면 `null` |

```json
{ "success": true, "message": "ok",
  "data": [
    { "stampId": 1, "type": "COMPLETION", "sectionId": "1-1", "name": "1-1 구간 완주",
      "description": "1코스", "imageUrl": null, "acquired": true,
      "count": 5, "acquiredAt": "2026-08-30T09:12:00" },
    { "stampId": 2, "type": "COMPLETION", "sectionId": "1-2", "name": "1-2 구간 완주",
      "description": "1코스", "imageUrl": null, "acquired": false,
      "count": 0, "acquiredAt": null }
  ] }
```

> `acquiredAt`은 **최초가 아니라 최근** 획득 시각입니다. 개별 획득 시점은 따로 저장하지 않습니다 — 필요해지면 러닝 기록(`GET /runs`)으로 되짚을 수 있습니다.

- 에러: `401`(미인증)

---

## 🚻 편의시설 (Facility)

> 두 API가 공유하는 항목 구조 — **화장실 객체**와 **주차장 객체**를 먼저 정의합니다.

**화장실 객체 필드**

| 필드 | 타입 | 설명 |
|------|------|------|
| `name` | string | 화장실 이름 |
| `type` | string | 구분 (예: `공중화장실`) |
| `roadAddress` | string | 도로명주소 |
| `jibunAddress` | string | 지번주소 |
| `unisex` | boolean | 남녀공용 여부 |
| `openTime` | string | 이용가능시간 (예: `24시`) |
| `alarmBell` | string | 비상벨 설치 여부/위치 (예: `여자`) |
| `sectionId` | string | 속한 코스-구간 (없으면 `null`) |
| `lat` | double | 위도 |
| `lng` | double | 경도 |

**주차장 객체 필드**

| 필드 | 타입 | 설명 |
|------|------|------|
| `name` | string | 주차장명 |
| `type` | string | 유형 (`노상` \| `노외`) |
| `roadAddress` | string | 도로명주소 |
| `jibunAddress` | string | 지번주소 |
| `capacity` | int | 주차구획수 |
| `sectionIds` | array(string) | 출발/도착점 2km 이내로 매칭된 코스-구간들 (여러 구간에 걸칠 수 있음) |
| `lat` | double | 위도 |
| `lng` | double | 경도 |

---

### GET /facilities/restrooms

| 항목 | 값 |
|------|-----|
| URL | `GET /facilities/restrooms` |
| 인증 | 공개 |
| 설명 | 갈맷길 주변 화장실 목록. `section`으로 구간 필터 가능 |

**요청 (Query)**

| 파라미터 | 타입 | 필수 | 설명 |
|----------|------|------|------|
| `section` | string | - | 코스-구간으로 필터 (예: `2-2`). 미지정 시 전체 반환 |

**응답**: `data`는 위 **화장실 객체** 배열

```json
{ "success": true, "message": "ok",
  "data": [
    { "name": "광안리해수욕장 생활문화센터(지하) 공중화장실", "type": "공중화장실",
      "roadAddress": "부산광역시 수영구 광안해변로 219", "jibunAddress": "부산광역시 수영구 광안동 192-20",
      "unisex": false, "tel": "051-610-4445", "openTime": "24시", "alarmBell": "여자",
      "sectionId": "2-2", "lat": 35.15377436, "lng": 129.118533 }
  ] }
```

### GET /facilities/courses/{sectionId}

| 항목 | 값 |
|------|-----|
| URL | `GET /facilities/courses/{sectionId}` |
| 인증 | 공개 |
| 설명 | 특정 구간의 화장실+주차장을 **타입별로 묶어** 한 번에 반환. 프론트가 한 번 호출로 받아 타입별로 표시 |

- **화장실**: 갈맷길 데이터의 공식 구간 매핑 그대로
- **주차장**: 부산 공영주차장을 구간 출발/도착점 2km 이내로 매칭. 한 주차장이 여러 구간에 걸치면 각 구간에 중복 노출되며 `sectionIds`에 모두 담김

**요청 (Path)**

| 파라미터 | 타입 | 필수 | 설명 |
|----------|------|------|------|
| `sectionId` | string | ✓ | 코스-구간 식별자 (예: `2-2`) |

**응답 (`data`)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `restrooms` | array | 해당 구간 화장실 목록 (**화장실 객체** 배열). 없으면 `[]` |
| `parkings` | array | 해당 구간 주차장 목록 (**주차장 객체** 배열). 없으면 `[]` |

```json
{ "success": true, "message": "ok",
  "data": {
    "restrooms": [
      { "name": "광안리해수욕장 ... 공중화장실", "type": "공중화장실", "sectionId": "2-2", "lat": 35.1537, "lng": 129.1185 }
    ],
    "parkings": [
      { "name": "광안리해수욕장공영주차장", "type": "노외", "capacity": 54, "sectionIds": ["2-1", "2-2"], "lat": 35.155, "lng": 129.116 }
    ] } }
```

- 웰니스(회복 스팟)는 성격이 달라 별도 API(`GET /wellness/courses/{sectionId}`)로 제공

---

## 💊 약국 (Pharmacy)

> 국립중앙의료원 전국 약국정보 조회서비스에서 **부산 약국을 DB에 적재**해 서빙합니다 (매일 배치 갱신). 원본이 WGS84 위경도를 그대로 주므로 좌표 변환이 없습니다.
>
> 구간 매칭 기준은 **주차장과 동일** — 구간 출발점·도착점 중 **가까운 쪽이 2km 이내**면 그 구간에 포함됩니다. 러너가 어느 방향으로 뛰든 커버하기 위함이며, 한 약국이 여러 구간에 중복 매칭될 수 있습니다.

### GET /pharmacies/courses/{sectionId}

| 항목 | 값 |
|------|-----|
| URL | `GET /pharmacies/courses/{sectionId}` |
| 인증 | 공개 |
| 설명 | 해당 구간 출발/도착점 2km 이내 약국을 반환. 매칭된 약국이 없으면 빈 배열 |

**요청 (Path)**

| 파라미터 | 타입 | 필수 | 설명 |
|---------|------|------|------|
| `sectionId` | string | ✓ | 코스-구간 (예: `2-2`) |

**응답 (`data`: 배열)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `name` | string | 약국명 |
| `address` | string | 주소 |
| `tel` | string | 전화번호 (없으면 `null`) |
| `direction` | string | 길 안내 (없으면 `null`, 예: `1호선 토성역 8번출구`) |
| `sectionIds` | array(string) | 2km 이내로 매칭된 코스-구간들 (여러 구간에 걸칠 수 있음) |
| `businessHours` | object | 요일별 영업시간 — 키는 `mon`·`tue`·`wed`·`thu`·`fri`·`sat`·`sun`·`holiday`, 값은 `{start, end}` 4자리 시각(`HHmm`) |
| `lat` / `lng` | double | 위도 / 경도 (WGS84) |

```json
{ "success": true, "message": "ok",
  "data": [
    { "name": "123약국", "address": "부산광역시 서구 까치고개로 216-1 (아미동1가)",
      "tel": "051-241-0123", "direction": "1호선 토성역 8번출구",
      "sectionIds": ["3-2"],
      "businessHours": {
        "mon": { "start": "0900", "end": "1800" },
        "sat": { "start": "0900", "end": "1300" }
      },
      "lat": 35.0996, "lng": 129.0195 }
  ] }
```

> ⚠️ **`businessHours`에 없는 요일은 "휴무"가 아니라 "정보 없음"입니다.** 원본이 휴무를 명시하지 않고 필드를 그냥 비워 보내기 때문에 둘을 구분할 수 없습니다. 화면에는 "정보 없음"으로 표시하고 "영업 안 함"으로 단정하지 마세요 — 실제로 여는 약국인데 닫혔다고 안내하면 헛걸음이 됩니다.
>
> 참고: 부산 1,709곳 중 평일 시간 보유율은 99%, 토요일 94%지만 **일요일 19% · 공휴일 24%**입니다.

- 에러 없음 — 없는 구간을 넣어도 404가 아니라 **빈 배열**입니다 (편의시설과 동일. 적재된 매칭 결과를 그대로 읽는 구조라 구간 존재를 따로 검증하지 않습니다)

---

## 🛁 목욕장 (Bath)

> 행정안전부 생활_목욕장업(대중목욕탕·찜질방·사우나)에서 **부산 영업중 업소를 DB에 적재**해 서빙합니다 (매일 배치 갱신). "러닝 후 회복" 용도입니다.
>
> 원본 좌표가 **EPSG:5174**(Bessel 중부원점TM)라 적재할 때 WGS84로 변환해 저장합니다. 부산 약국 318곳을 두 기관 데이터로 대조해 **오차 중앙값 4.2m**로 검증했습니다.
>
> 구간 매칭 기준은 약국·주차장과 동일 — 출발점·도착점 중 **가까운 쪽이 2km 이내**.

### GET /baths/courses/{sectionId}

| 항목 | 값 |
|------|-----|
| URL | `GET /baths/courses/{sectionId}` |
| 인증 | 공개 |
| 설명 | 해당 구간 2km 이내 목욕탕·찜질방·사우나. 매칭된 업소가 없으면 빈 배열 |

**응답 (`data`: 배열)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `name` | string | 사업장명 |
| `roadAddress` | string | 도로명주소 |
| `jibunAddress` | string | 지번주소 (없으면 `null`) |
| `tel` | string | 전화번호 (없으면 `null`) |
| `businessType` | string | 업태 — `공동탕업`·`찜질시설서비스영업`·`한증막업`·`목욕장업 기타` 등 (없으면 `null`) |
| `sweatRoom` | boolean | **찜질시설 보유 여부** (원본 `SWEATRM_YN`) |
| `sectionIds` | array(string) | 2km 이내로 매칭된 코스-구간들 |
| `lat` / `lng` | double | 위도 / 경도 (WGS84로 변환된 값) |

```json
{ "success": true, "message": "ok",
  "data": [
    { "name": "해운대온천사우나", "roadAddress": "부산광역시 해운대구 ...", "jibunAddress": "부산광역시 해운대구 ...",
      "tel": "051-000-0000", "businessType": "공동탕업", "sweatRoom": true,
      "sectionIds": ["2-1"], "lat": 35.1828, "lng": 129.0705 }
  ] }
```

> ⚠️ **영업시간 정보가 없습니다.** 인허가 데이터라 영업상태(영업/폐업)만 있고 몇 시에 열고 닫는지는 원본에 없습니다. 화면에서 영업시간을 표시할 수 없으며, **방문 전 전화 확인을 안내**하는 편이 좋습니다.
>
> 적재 대상은 **영업중 업소만**입니다(폐업 제외). 부산 640곳이 적재되며 구간당 평균 26곳, 최대 63곳(3-2)입니다.

- 에러 없음 — 없는 구간을 넣어도 **빈 배열**입니다

---

## 💆 웰니스 (Wellness)

> 한국관광공사 웰니스 관광정보를 **실시간 호출**합니다 (DB 저장 안 함). "갈맷길 러닝 후 회복" 컨셉으로 온천·찜질방·스파·힐링 등 웰니스 스팟을 안내합니다.

### GET /wellness/courses/{sectionId}

| 항목 | 값 |
|------|-----|
| URL | `GET /wellness/courses/{sectionId}` |
| 인증 | 공개 |
| 설명 | 구간 **출발·종료 지점 양쪽 기준** 반경 내 웰니스 스팟을 더 가까운 쪽 거리순 반환. 반경 내 없으면 빈 배열 반환 |

**요청 (Path)**

| 파라미터 | 타입 | 필수 | 설명 |
|----------|------|------|------|
| `sectionId` | string | ✓ | 코스-구간 식별자 (예: `2-2`) |

**요청 (Query)**

| 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|----------|------|------|--------|------|
| `radius` | int | - | `2000` | 검색 반경(m) |

**응답 (`data` = 배열, 항목 필드)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `contentId` | string | 콘텐츠 ID (상세 조회 키) |
| `title` | string | 이름 |
| `address` | string | 주소 |
| `lat` | double | 위도 |
| `lng` | double | 경도 |
| `distanceM` | int | 구간 출발/종료 지점 중 더 가까운 쪽까지의 거리(m) |
| `thumbImage` | string | 썸네일 이미지 URL (없으면 `null`) |
| `theme` | string | 웰니스 테마 코드 (예: `EX050100`) |
| `themeName` | string | 웰니스 테마 한글명 (예: `온천/사우나/스파`). 프론트에서 종류 필터에 사용 |

```json
{ "success": true, "message": "ok",
  "data": [
    { "contentId": "126108", "title": "해운대온천센터", "address": "부산광역시 해운대구 중동2로 16",
      "lat": 35.1634406103, "lng": 129.1645768542, "distanceM": 728,
      "thumbImage": "http://tong.visitkorea.or.kr/...", "theme": "EX050100", "themeName": "온천/사우나/스파" }
  ] }
```

- 에러: `404`(없는 구간), `503`(공공 API 호출 실패)

### GET /wellness/{contentId}

| 항목 | 값 |
|------|-----|
| URL | `GET /wellness/{contentId}` |
| 인증 | 공개 |
| 설명 | 콘텐츠 ID로 개요·이용시간·주차·쉬는날 등 상세 정보 반환 (공통정보+소개정보 병합) |

**요청 (Path)**

| 파라미터 | 타입 | 필수 | 설명 |
|----------|------|------|------|
| `contentId` | string | ✓ | 목록 응답의 `contentId` (예: `126108`) |

**응답 (`data`)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `contentId` | string | 콘텐츠 ID |
| `title` | string | 이름 |
| `theme` | string | 웰니스 테마 코드 |
| `themeName` | string | 웰니스 테마 한글명 |
| `address` | string | 주소 |
| `lat` | double | 위도 |
| `lng` | double | 경도 |
| `overview` | string | 개요 |
| `homepage` | string | 홈페이지 (HTML `<a>` 링크 형태) |
| `image` | string | 이미지 URL |
| `infocenter` | string | 문의/안내 전화 |
| `parking` | string | 주차 가능 여부 (예: `가능`) |
| `usetime` | string | 이용시간 |
| `restdate` | string | 쉬는날 |

> 소개정보(`infocenter`/`parking`/`usetime`/`restdate`)는 원본에 없으면 `null`일 수 있습니다.

```json
{ "success": true, "message": "ok",
  "data": {
    "contentId": "126108", "title": "해운대온천센터", "theme": "EX050100", "themeName": "온천/사우나/스파",
    "address": "부산광역시 해운대구 중동2로 16", "lat": 35.1634406103, "lng": 129.1645768542,
    "overview": "해운대 온천센터는 ...", "homepage": "<a href=\"http://www.haeundaespa.com/\">...</a>",
    "image": "http://tong.visitkorea.or.kr/...", "infocenter": "051-740-7000", "parking": "가능",
    "usetime": "- 평일 04:00~23:59 ...", "restdate": "매주 수요일" } }
```

- 에러: `404`(없는 콘텐츠), `503`(공공 API 호출 실패)

---

## 🗺 관광지 (Attraction)

> 한국관광공사 **국문 관광정보 서비스**(관광지, `contentTypeId=12`)를 **실시간 호출**합니다 (DB 저장 안 함).
> 공모전 취지상 한국관광공사 데이터는 적재하지 않고 매 요청마다 원본을 호출합니다. 부산 관광지는 **140곳**입니다(2026-09 기준).

### GET /attractions

| 항목 | 값 |
|------|-----|
| URL | `GET /attractions` |
| 인증 | 없음 |
| 설명 | 부산 지역 관광지 **전체**를 반환. 거리 기준점이 없으므로 `distanceM`은 `null` |

**요청**: 파라미터 없음

**응답 (`data` = 배열, 항목 필드)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `contentId` | string | 콘텐츠 ID |
| `title` | string | 이름 |
| `address` | string | 주소 |
| `lat` / `lng` | double | 위도 / 경도 (WGS84) |
| `distanceM` | int | 코스 경로에서의 최단 거리(m) — **전체 조회에서는 `null`** |
| `thumbImage` | string | 썸네일 이미지 URL (없으면 `null`) |

```json
{ "success": true, "message": "ok",
  "data": [
    { "contentId": "126508", "title": "해운대해수욕장",
      "address": "부산광역시 해운대구 해운대해변로 264",
      "lat": 35.1587, "lng": 129.1604,
      "distanceM": null, "thumbImage": "http://tong.visitkorea.or.kr/..." } ] }
```

- 에러: `503`(공공 API 호출 실패)

### GET /attractions/courses/{sectionId}

| 항목 | 값 |
|------|-----|
| URL | `GET /attractions/courses/{sectionId}?radius=2000` |
| 인증 | 없음 |
| 설명 | 구간의 **경로 전체**에서 반경 내에 있는 관광지를 **가까운 순**으로 반환 |

> **다른 도메인과 매칭 기준이 다릅니다.** 약국·주차장·목욕장·맛집은 구간 **출발/도착점** 기준인데, 관광지는 **달리는 길 전체**가 기준입니다. 관광지는 러닝 중 지나치는 곳이라 경로 중간에 있는 경우가 대부분이기 때문입니다 — 출발/도착점 기준이면 부산 140곳 중 34%만 걸리고, 경로 기준이면 82%가 걸립니다.

**요청 (Path·Query)**

| 파라미터 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `sectionId` | string | ✓ | 갈맷길 구간 (예: `2-2`). 없는 구간이면 404 |
| `radius` | int | - | 경로에서의 반경(m). 기본 `2000` |

**응답 (`data` = 배열)** — `GET /attractions`와 같은 필드. `distanceM`은 **경로에서의 최단 거리**

```json
{ "success": true, "message": "ok",
  "data": [
    { "contentId": "126508", "title": "해운대해수욕장",
      "address": "부산광역시 해운대구 해운대해변로 264",
      "lat": 35.1587, "lng": 129.1604,
      "distanceM": 340, "thumbImage": "http://tong.visitkorea.or.kr/..." } ] }
```

- 반경 내에 없으면 빈 배열
- 좌표가 없는 관광지는 거리 판정이 불가능해 목록에서 제외
- 에러: `404`(없는 구간), `503`(공공 API 호출 실패)

### GET /attractions/{contentId}

| 항목 | 값 |
|------|-----|
| URL | `GET /attractions/{contentId}` |
| 인증 | 없음 |
| 설명 | 콘텐츠 ID로 상세 정보를 반환. **목록에 없는 정보**(개요·이용시간·주차·문의처)를 담당 |

**응답 (`data`)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `contentId` | string | 콘텐츠 ID |
| `title` | string | 이름 |
| `address` | string | 주소 |
| `lat` / `lng` | double | 위도 / 경도 |
| `overview` | string | 개요 |
| `homepage` | string | 홈페이지 (HTML `<a>` 링크 형태) |
| `image` | string | 이미지 URL (원본 우선) |
| `useTime` | string | 이용시간 (예: `상시 개방`) |
| `restDate` | string | 쉬는날 (예: `연중무휴`) |
| `parking` | string | 주차 (예: `가능<br>요금 (무료)`) |
| `infoCenter` | string | 문의·안내 전화 (예: `051-971-9710`) |

```json
{ "success": true, "message": "ok",
  "data": {
    "contentId": "129156", "title": "가덕도 등대",
    "address": "부산광역시 강서구 외양포로 10",
    "lat": 35.0006471157, "lng": 128.8295937487,
    "overview": "조선 말기에 건설된 유인등대 중 하나로서 1909년 12월에 점등을 시작했으며...",
    "homepage": "<a href=\"https://www.bsgangseo.go.kr/...\">...</a>",
    "image": "http://tong.visitkorea.or.kr/cms/resource/81/3342781_image2_1.jpg",
    "useTime": "상시 개방", "restDate": "연중무휴",
    "parking": "가능<br>요금 (무료)", "infoCenter": "051-971-9710" } }
```

- 소개정보가 없는 관광지는 `useTime`·`restDate`·`parking`·`infoCenter`가 `null`
- 에러: `404`(없는 콘텐츠), `503`(공공 API 호출 실패)

---

## 🍽 맛집 (Restaurant)

> 한국관광공사 **국문 관광정보 서비스**(음식점, `contentTypeId=39`)를 **실시간 호출**합니다 (DB 저장 안 함). "갈맷길 러닝 후 식사" 컨셉.

### GET /restaurants/courses/{sectionId}

| 항목 | 값 |
|------|-----|
| URL | `GET /restaurants/courses/{sectionId}` |
| 인증 | 공개 |
| 설명 | 구간 **출발·종료 지점 양쪽 기준** 반경 내 음식점을 더 가까운 쪽 거리순 반환. 반경 내 없으면 빈 배열 반환 |

**요청 (Path)**

| 파라미터 | 타입 | 필수 | 설명 |
|----------|------|------|------|
| `sectionId` | string | ✓ | 코스-구간 식별자 (예: `2-2`) |

**요청 (Query)**

| 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|----------|------|------|--------|------|
| `radius` | int | - | `2000` | 검색 반경(m) |

**응답 (`data` = 배열, 항목 필드)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `contentId` | string | 콘텐츠 ID (상세 조회 키) |
| `title` | string | 이름 |
| `address` | string | 주소 |
| `lat` | double | 위도 |
| `lng` | double | 경도 |
| `distanceM` | int | 구간 출발/종료 지점 중 더 가까운 쪽까지의 거리(m) |
| `thumbImage` | string | 썸네일 이미지 URL (없으면 `null`) |

```json
{ "success": true, "message": "ok",
  "data": [
    { "contentId": "3094599", "title": "동원집", "address": "서울특별시 중구 퇴계로27길 48 (초동)",
      "lat": 37.5633937314, "lng": 126.9913616044, "distanceM": 676,
      "thumbImage": "http://tong.visitkorea.or.kr/cms/resource/97/3094597_image2_1.JPG" }
  ] }
```

- 에러: `404`(없는 구간), `503`(공공 API 호출 실패)

### GET /restaurants/{contentId}

| 항목 | 값 |
|------|-----|
| URL | `GET /restaurants/{contentId}` |
| 인증 | 공개 |
| 설명 | 콘텐츠 ID로 개요·대표메뉴·영업시간·주차·쉬는날 등 상세 정보 반환 (공통정보+소개정보 병합) |

**요청 (Path)**

| 파라미터 | 타입 | 필수 | 설명 |
|----------|------|------|------|
| `contentId` | string | ✓ | 목록 응답의 `contentId` (예: `3094599`) |

**응답 (`data`)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `contentId` | string | 콘텐츠 ID |
| `title` | string | 이름 |
| `address` | string | 주소 |
| `lat` | double | 위도 |
| `lng` | double | 경도 |
| `overview` | string | 개요 |
| `homepage` | string | 홈페이지 (HTML `<a>` 링크 형태) |
| `image` | string | 이미지 URL |
| `firstMenu` | string | 대표메뉴 |
| `openTime` | string | 영업시간 |
| `restDate` | string | 쉬는날 |
| `parking` | string | 주차 가능 여부 |

> 소개정보(`firstMenu`/`openTime`/`restDate`/`parking`)는 원본에 없으면 `null`일 수 있습니다.

```json
{ "success": true, "message": "ok",
  "data": {
    "contentId": "3094599", "title": "동원집", "address": "서울특별시 중구 퇴계로27길 48 (초동)",
    "lat": 37.5633937314, "lng": 126.9913616044,
    "overview": "...", "homepage": "<a href=\"...\">...</a>",
    "image": "http://tong.visitkorea.or.kr/cms/resource/97/3094597_image2_1.JPG",
    "firstMenu": "설렁탕", "openTime": "09:00~21:00", "restDate": "연중무휴", "parking": "가능" } }
```

- 에러: `404`(없는 콘텐츠), `503`(공공 API 호출 실패)

---

## 🌤 날씨 (Weather)

> 기상청 단기예보 + 에어코리아 미세먼지를 **시간당 배치로 DB에 적재**하고, 요청 시 DB만 조회합니다(외부 API 호출 X → 빠름·장애에 강함). 기준점은 **구간 출발점**.

### GET /weather/courses/{sectionId}

| 항목 | 값 |
|------|-----|
| URL | `GET /weather/courses/{sectionId}` |
| 인증 | 공개 |
| 설명 | 구간 출발점 기준 현재 날씨(격자)와 미세먼지(최근접 측정소)를 반환. DB의 시간당 갱신값 조회 |

**요청 (Path)**

| 파라미터 | 타입 | 필수 | 설명 |
|----------|------|------|------|
| `sectionId` | string | ✓ | 코스-구간 식별자 (예: `2-2`) |

**응답 (`data`)** — `weather`(날씨)와 `airQuality`(미세먼지) 두 객체

`weather` 필드

| 필드 | 타입 | 설명 |
|------|------|------|
| `temp` | double | 기온(℃) |
| `sky` | string | 하늘상태 (`맑음` \| `구름많음` \| `흐림`) |
| `precipitation` | string | 강수형태 (`없음` \| `비` \| `비/눈` \| `눈` \| `소나기` \| `빗방울` \| `빗방울눈날림` \| `눈날림`) |
| `humidity` | int | 습도(%) |
| `windSpeed` | double | 풍속(m/s) |
| `windBearing` | string | 풍향 (16방위, 예: `ENE`) |
| `rain1h` | double | 1시간 강수량(mm) |

`airQuality` 필드

| 필드 | 타입 | 설명 |
|------|------|------|
| `station` | string | 최근접 측정소명 (예: `우동`) |
| `pm10` | int | 미세먼지(PM10) 농도(㎍/㎥) |
| `pm10Grade` | string | PM10 등급 (`좋음` \| `보통` \| `나쁨` \| `매우나쁨`) |
| `pm25` | int | 초미세먼지(PM2.5) 농도(㎍/㎥) |
| `pm25Grade` | string | PM2.5 등급 (등급 체계 동일) |
| `khai` | int | 통합대기환경지수 |
| `khaiGrade` | string | 통합대기 등급 (등급 체계 동일) |
| `measuredAt` | string | 측정시각 (예: `2026-06-30 11:00`) |

```json
{ "success": true, "message": "ok",
  "data": {
    "weather": { "temp": 23.9, "sky": "구름많음", "precipitation": "없음",
                 "humidity": 79, "windSpeed": 3.6, "windBearing": "ENE", "rain1h": 0.0 },
    "airQuality": { "station": "우동", "pm10": 20, "pm10Grade": "좋음", "pm25": 10, "pm25Grade": "좋음",
                    "khai": 61, "khaiGrade": "보통", "measuredAt": "2026-06-30 11:00" } } }
```

- 해당 격자/측정소 데이터가 없으면 `weather`/`airQuality`가 `null`일 수 있음
- 에러: `404`(없는 구간)

---

## 📢 공지·이벤트 (Notice)

> 공지사항과 이벤트는 **하나의 게시물 테이블**을 `type`으로 구분합니다. 필드가 거의 같아 앱에서도 같은 목록/상세 화면을 재사용할 수 있습니다.
> 이벤트만 기간(`startAt`·`endAt`)과 대표 이미지(`imageUrl`)를 갖고, 공지는 보통 `null`입니다.

**게시물 요약 객체** (목록 응답)

| 필드 | 타입 | 설명 |
|------|------|------|
| `noticeId` | long | 게시물 ID |
| `type` | string | 분류 (`NOTICE` \| `EVENT`) |
| `title` | string | 제목 |
| `imageUrl` | string | 대표 이미지 URL (없으면 `null`) |
| `startAt` | date | 이벤트 시작일 `yyyy-MM-dd` (공지면 `null`) |
| `endAt` | date | 이벤트 종료일 `yyyy-MM-dd` (공지면 `null`) |
| `createdAt` | datetime | 등록 일시 |

**게시물 상세 객체** — 위 요약 객체 + `content`(string, 본문)

---

## 🔔 알림 (Notification)

공지·이벤트 등록, 회원가입 완료, 스탬프 획득 같은 **시스템 알림**입니다.
러닝 중 알림(코스 이탈·1km 남음 등)은 앱이 직접 띄우므로 여기에 포함되지 않습니다.

**알림 객체**

| 필드 | 타입 | 설명 |
|------|------|------|
| `notificationId` | int | 알림 ID (읽음 처리·커서에 사용) |
| `type` | string | `NOTICE` \| `EVENT` \| `STAMP` \| `SIGNUP` |
| `title` | string | 제목 (예: `새 공지가 등록되었습니다`) |
| `body` | string | 본문 요약 (없으면 null) |
| `targetId` | int | 공지·이벤트면 `noticeId` — 탭 시 상세로 이동. 개인 알림이면 null |
| `read` | boolean | 읽음 여부 |
| `createdAt` | string | 생성 시각 |

> **알림이 만들어지는 시점**
> - 공지·이벤트를 **등록할 때** 그 시점의 전 회원에게 1건씩. 수정해도 다시 만들지 않고, 게시물을 삭제하면 그 알림도 함께 지웁니다.
> - **가입 완료 시** 본인에게 1건.
> - 이후 가입자는 **과거 공지의 알림을 받지 않습니다** (가입하자마자 수십 건이 쌓이는 것을 막기 위함).
> - 탈퇴하면 알림도 함께 삭제됩니다.

> **폰 푸시** — 위 인앱 알림 중 **이벤트 게시**만 폰 푸시로도 나갑니다(카카오 푸시 경유). 대상은 **`PUT /users/me/device`로 토큰을 등록한 모든 회원**(수신 거부는 기기 OS 알림 설정에서). 나머지 알림은 인앱 알림함으로만 제공됩니다.

### GET /notifications/unread

| 항목 | 값 |
|------|-----|
| URL | `GET /notifications/unread` |
| 인증 | JWT |
| 설명 | 읽지 않은 알림을 최신순으로 **전부** 반환 (페이징 없음) |

> **홈 상단 알림 아이콘의 빨간 표시는 이 응답이 비었는지로 판단**하면 됩니다. 별도 개수 API는 없습니다.

**응답**: `data`는 알림 객체 배열 (없으면 `[]`)

```json
{ "success": true, "message": "ok",
  "data": [
    { "notificationId": 12, "type": "NOTICE", "title": "새 공지가 등록되었습니다",
      "body": "9월 이벤트 안내", "targetId": 3, "read": false,
      "createdAt": "2026-08-27T14:22:10" },
    { "notificationId": 1, "type": "SIGNUP", "title": "포포런 가입을 환영합니다",
      "body": "포포러너님, 부산 갈맷길을 함께 달려요!", "targetId": null, "read": false,
      "createdAt": "2026-08-20T09:10:00" }
  ] }
```

- 에러: `401`(미인증)

### GET /notifications

| 항목 | 값 |
|------|-----|
| URL | `GET /notifications?cursor={id}&size=20` |
| 인증 | JWT |
| 설명 | 읽음 여부와 무관하게 **전체 알림**을 최신순으로 반환. 무한 스크롤용 |

**요청 (Query)**

| 파라미터 | 타입 | 필수 | 설명 |
|----------|------|------|------|
| `cursor` | int | - | 직전 응답의 `nextCursor`. **첫 호출에는 넣지 않습니다** |
| `size` | int | - | 한 번에 가져올 개수 (기본 20) |

**응답 (`data`)**

| 필드 | 타입 | 설명 |
|------|------|------|
| `notifications` | array | 알림 객체 배열 (최신순) |
| `nextCursor` | int | 다음 요청에 넘길 커서. 더 없으면 null |
| `hasNext` | boolean | 더 불러올 알림이 있는지 |

```json
{ "success": true, "message": "ok",
  "data": {
    "notifications": [ { "notificationId": 12, "type": "NOTICE", "title": "새 공지가 등록되었습니다",
                         "body": "9월 이벤트 안내", "targetId": 3, "read": true,
                         "createdAt": "2026-08-27T14:22:10" } ],
    "nextCursor": 8,
    "hasNext": true } }
```

> **왜 페이지 번호가 아니라 커서인가** — 스크롤 도중 새 알림이 들어와도 목록이 밀리지 않습니다.
> 첫 호출은 `cursor` 없이, 이후에는 직전 응답의 `nextCursor`를 그대로 넘기면 됩니다. `hasNext`가 false면 마지막입니다.

- 에러: `401`(미인증)

### PATCH /notifications/{notificationId}/read

| 항목 | 값 |
|------|-----|
| URL | `PATCH /notifications/{notificationId}/read` |
| 인증 | JWT |
| 설명 | 알림 하나를 읽음 처리. **알림을 눌러 상세로 들어갈 때** 호출 |

**요청**: 본문 없음

**응답**: `data` 없음 (`{ "success": true, "message": "ok", "data": null }`)

> 이미 읽은 알림을 다시 호출해도 성공하며, **최초 읽은 시각이 유지**됩니다.
> 알림은 삭제되지 않아 `GET /notifications`에는 계속 나옵니다 — `GET /notifications/unread`에서만 빠집니다.

- 에러: `401`(미인증), `404`(없는 알림 · **남의 알림**)

### PATCH /notifications/read-all

| 항목 | 값 |
|------|-----|
| URL | `PATCH /notifications/read-all` |
| 인증 | JWT |
| 설명 | 읽지 않은 알림을 **모두** 읽음 처리. "모두 읽음" 버튼용 |

**요청**: 본문 없음 (토큰으로 본인 식별)

**응답**: `data` 없음

- 에러: `401`(미인증)

---

### GET /notices

| 항목 | 값 |
|------|-----|
| URL | `GET /notices` |
| 인증 | 공개 |
| 설명 | 공지·이벤트를 최신순으로 반환. 본문은 제외 |

**요청 (Query)**

| 파라미터 | 타입 | 필수 | 설명 |
|----------|------|------|------|
| `type` | string | - | `NOTICE` \| `EVENT`. 미지정 시 둘 다 반환 |
| `limit` | int | - | 최신 n건만 반환 (1 이상). 미지정 시 전체 — **홈 화면에 6개만 노출할 때 `?limit=6`** |

**응답**: `data`는 **게시물 요약 객체** 배열 (없으면 `[]`)

```json
{ "success": true, "message": "ok",
  "data": [
    { "noticeId": 2, "type": "EVENT", "title": "여름 갈맷길 스탬프 이벤트",
      "imageUrl": "https://runimages.s3.ap-northeast-2.amazonaws.com/notice/event.jpg",
      "startAt": "2026-08-01", "endAt": "2026-08-31",
      "createdAt": "2026-08-03T10:00:00" },
    { "noticeId": 1, "type": "NOTICE", "title": "포포런 v1.1 업데이트 안내",
      "imageUrl": null, "startAt": null, "endAt": null,
      "createdAt": "2026-08-01T09:00:00" }
  ] }
```

### GET /notices/{noticeId}

| 항목 | 값 |
|------|-----|
| URL | `GET /notices/{noticeId}` |
| 인증 | 공개 |
| 설명 | 본문을 포함한 게시물 상세 |

**응답**: `data`는 **게시물 상세 객체**

```json
{ "success": true, "message": "ok",
  "data": { "noticeId": 2, "type": "EVENT", "title": "여름 갈맷길 스탬프 이벤트",
            "content": "8월 한 달간 갈맷길 3구간을 완주하면...",
            "imageUrl": "https://runimages.s3.ap-northeast-2.amazonaws.com/notice/event.jpg",
            "startAt": "2026-08-01", "endAt": "2026-08-31",
            "createdAt": "2026-08-03T10:00:00" } }
```

- 에러: `404`(없는 게시물)

> ⚠️ **`content`는 HTML입니다.** 백오피스 에디터에서 작성되며 굵게(`<b>`)·목록(`<ul><li>`)·링크(`<a>`)·본문 이미지(`<img>`)가
> 포함될 수 있습니다. 서버가 저장 시 **화이트리스트로 필터링**(script·이벤트 핸들러 제거)하므로 그대로 렌더해도 안전합니다.
>
> **앱은 아래 뷰 페이지를 WebView로 열면 됩니다** — 별도 렌더링 구현이 필요 없습니다.
>
> ```
> https://popo-run.ddns.net/notice/?id={noticeId}
> ```
>
> 제목·기간·대표 이미지·본문이 모두 렌더된 페이지이며, 다크모드도 기기 설정을 따릅니다.
> `content`를 직접 렌더하려면 HTML을 해석할 수 있어야 합니다 (평문으로 넣으면 태그가 그대로 보입니다).
> 옛 게시물은 평문일 수 있는데, 뷰 페이지는 `white-space: pre-wrap`으로 줄바꿈까지 살려 함께 처리합니다.

---

## 🛠 백오피스 (Admin)

> 모든 백오피스 API는 **ADMIN 권한**이 필요합니다. 일반 회원 토큰이면 `403`, 토큰이 없으면 `401`입니다.
> 관리자 지정 방법은 위 "인증 등급" 참고.

### GET /admin/notices

| 항목 | 값 |
|------|-----|
| URL | `GET /admin/notices` |
| 인증 | ADMIN |
| 설명 | 전체 목록을 최신순으로 반환. `type` 필터는 `GET /notices`와 동일 |

**응답**: `data`는 **게시물 요약 객체** 배열

### GET /admin/notices/{noticeId}

| 항목 | 값 |
|------|-----|
| URL | `GET /admin/notices/{noticeId}` |
| 인증 | ADMIN |
| 설명 | 상세 조회 (수정 화면 초기값용) |

- 에러: `401`(미인증), `403`(권한 없음), `404`(없는 게시물)

### POST /admin/notices

| 항목 | 값 |
|------|-----|
| URL | `POST /admin/notices` |
| 인증 | ADMIN |
| 설명 | 공지·이벤트 등록. **등록 즉시 앱에 노출**되고 그 시점의 전 회원에게 알림이 1회 발송됩니다 |

**요청 (Body)**

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `type` | string | ✓ | `NOTICE` \| `EVENT` |
| `title` | string | ✓ | 제목 (최대 200자) |
| `content` | string | ✓ | 본문 |
| `imageUrl` | string | - | 대표 이미지 URL (주로 이벤트용). `POST /admin/notices/image`로 업로드해 받은 값 |
| `startAt` | date | - | 이벤트 시작일 (`yyyy-MM-dd`) |
| `endAt` | date | - | 이벤트 종료일 (`yyyy-MM-dd`) |

```json
{ "type": "EVENT", "title": "여름 갈맷길 스탬프 이벤트",
  "content": "8월 한 달간 갈맷길 3구간을 완주하면...",
  "imageUrl": "https://runimages.s3.ap-northeast-2.amazonaws.com/notice/event.jpg",
  "startAt": "2026-08-01", "endAt": "2026-08-31" }
```

**응답**: `data`는 등록된 **게시물 상세 객체**

- 에러: `400`(필수값 누락·제목 길이 초과), `401`(미인증), `403`(권한 없음)

### POST /admin/notices/image

| 항목 | 값 |
|------|-----|
| URL | `POST /admin/notices/image` |
| 인증 | ADMIN |
| 설명 | 대표 이미지를 S3에 업로드하고 **URL만 반환**. 반환값을 등록·수정 요청의 `imageUrl`에 넣어 사용 |

**요청** — `multipart/form-data`

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `image` | file | ✓ | 이미지 파일 (jpg·png·webp, 최대 5MB) |

**응답**: `data`는 업로드된 이미지 URL 문자열

```json
{ "success": true, "message": "ok",
  "data": "https://runimages.s3.ap-northeast-2.amazonaws.com/notice/uuid.jpg" }
```

> 게시물 저장과 **분리돼 있어** 작성 중에도 올릴 수 있습니다. 업로드만 하고 게시물을 저장하지 않으면 S3에 파일만 남습니다(고아 객체).
> 게시물 삭제 시 이미지는 함께 삭제되지 않습니다 — 같은 URL을 다른 게시물이 참조할 수 있어 자동 삭제하지 않습니다.

- 에러: `400`(지원하지 않는 형식·5MB 초과·빈 파일), `401`(미인증), `403`(권한 없음), `503`(S3 업로드 실패)

### PATCH /admin/notices/{noticeId}

| 항목 | 값 |
|------|-----|
| URL | `PATCH /admin/notices/{noticeId}` |
| 인증 | ADMIN |
| 설명 | **보낸 필드만 갱신** (null·빈 문자열은 무시). 수정 시 알림은 다시 보내지 않습니다 |

**요청 (Body)** — 모든 필드 선택. 필드 의미는 `POST /admin/notices`와 동일

```json
{ "title": "여름 갈맷길 스탬프 이벤트 (연장)", "endAt": "2026-09-15" }
```

**응답**: `data`는 수정 후 **게시물 상세 객체**

- 에러: `400`(제목 길이 초과), `401`(미인증), `403`(권한 없음), `404`(없는 게시물)

### DELETE /admin/notices/{noticeId}

| 항목 | 값 |
|------|-----|
| URL | `DELETE /admin/notices/{noticeId}` |
| 인증 | ADMIN |
| 설명 | 게시물 완전 삭제 (복구 불가). 이 게시물로 발송된 알림도 함께 지웁니다 |

**응답**: `data`는 `null`

- 에러: `401`(미인증), `403`(권한 없음), `404`(없는 게시물)

---

## ⚙️ 공통 (Common)

### GET /health

| 항목 | 값 |
|------|-----|
| URL | `GET /health` |
| 인증 | 공개 |
| 설명 | 서버 상태 체크 |

**요청**: 파라미터 없음 · **응답**: `data`는 항상 `null`

```json
{ "success": true, "message": "ok", "data": null }
```

---

## 변경 이력

| 날짜 | 내용 |
|------|------|
| 2026-06 | 초안 — 인증/회원/코스 도메인, 공통 응답·에러 규칙 |
| 2026-06 | 편의시설(화장실) API 추가, 코스 데이터 소스 설명을 DB 적재로 정정 |
| 2026-06 | 웰니스(회복 스팟) API 추가 — 한국관광공사 웰니스 관광정보 실시간 호출 |
| 2026-06 | 날씨/미세먼지 API 추가 — 기상청·에어코리아, 출발점 기준 시간당 배치 |
| 2026-06 | 코스별 편의시설 묶음 API(`/facilities/courses/{sectionId}`) 추가 — 주차장 구간 매칭 |
| 2026-06 | 미사용 `GET /courses/track`(구간 정밀 경로) 제거 |
| 2026-06 | 주차장 구간 매칭을 출발/도착점 2km 기준 + 다중 구간(중복) 매칭으로 변경 |
| 2026-06 | 전체 API에 요청/응답 **필드별 한글 설명 표** 추가 (프론트 연동용 상세 명세화) |
| 2026-06 | 코스 API 역할 분리 — 목록 `/courses`는 최소 정보 + **전체 경로 좌표**(솎기 제거), 상세 `/courses/{sectionId}`는 **좌표 없이 코스 정보만**. 확대 시 길 이탈 해결 |
| 2026-07 | 웰니스 기준점을 구간 종료 지점 → **출발/종료 양쪽**으로 변경 (러너가 어느 방향으로 뛰든 커버, 편의시설 주차장 매칭과 동일 원칙) |
| 2026-07 | 맛집(Restaurant) API 추가 — 한국관광공사 국문 관광정보 서비스(음식점) 실시간 호출, 웰니스와 동일한 출발/종료 양쪽 기준 |
| 2026-07 | 웰니스·맛집의 부산 전역 폴백 제거(반경 내 없으면 빈 배열) — 코스 상세화면 핀 표시 용도라 먼 결과가 부적합. 웰니스 기본 반경도 10000m → **2000m**로 통일 |
| 2026-07 | 회원 기본정보(이름·이메일) 추가 — `PATCH /users/me` 신설(보낸 필드만 갱신, 온보딩·마이페이지 공용), `GET /users/me` 응답에 `name`·`email` 추가, 신규 가입 시 카카오 이메일(동의 시) 초기 저장 |
| 2026-07 | 프로필 이미지 업로드 API(`POST /users/me/profile-image`) 추가 — S3 저장, jpg·png·webp 5MB 제한, 기존 자체 업로드 이미지는 교체 시 삭제 |
| 2026-07 | 즐겨찾기(Favorite) API 추가 — 구간 단위 등록/해제/목록, 등록·해제 멱등 처리, `course_favorite` 테이블 신설. `GET /courses`에 `favorite` 필드 추가 (JWT 선택 — 있으면 즐겨찾기 반영, 없으면 false) |
| 2026-07 | 읽기용 명세 페이지 신설 — 이 문서를 웹 페이지로 정리해 `{Base URL}/docs/`에서 서빙 (`static/docs/index.html`, 프론트 공유용) |
| 2026-07 | 러닝 기록(Run) API 추가 — 저장/목록/상세/삭제, `running_record` 테이블 신설. 구간 러닝(sectionId)과 자유 러닝 모두 지원, GPS 경로는 선택 저장(목록은 요약만·상세에서 경로 반환), 평균 페이스 서버 계산 |
| 2026-07 | 러닝 기록 저장(`POST /runs`) 응답을 축소 — 요청값 에코를 빼고 생성된 기록의 `runId`만 반환(요약 화면은 앱이 가진 값으로 그린다는 프론트 협의). 목록·상세 응답은 그대로 |
| 2026-07 | 회원 탈퇴 API(`DELETE /users/me`) 추가 — 계정·디바이스·즐겨찾기·러닝 기록·프로필 이미지를 완전 삭제(개인정보 파기 원칙, 소프트 삭제 아님). 재로그인 시 신규 가입 |
| 2026-08 | 약관 동의 이력 저장 — `POST /auth/kakao` 요청에 `consents`(이용약관·개인정보·위치기반 필수, 마케팅 선택) 추가. 신규 가입 시 필수(누락하면 400), 기존 회원은 무시. `GET/PATCH /users/me`에 `marketingAgreed` 추가(가입 후 동의·철회 가능) |
| 2026-09 | 푸시 알림 발송 시작 — **이벤트 게시 시** 동의 회원에게 폰 푸시(카카오 푸시 bypass 경유). `consents.push`(가입 시 선택 동의) 추가, `GET/PATCH /users/me`에 `pushAgreed` 추가. 대상은 `pushAgreed` + `PUT /users/me/device` 토큰 보유 회원. 공지·스탬프·가입은 인앱 알림함만 유지 |
| 2026-09 | `POST /auth/kakao`에 `deviceToken`·`deviceOs`(선택) 다시 추가 — 최초 등록 편의용. `PUT /users/me/device`와 같은 upsert. 앱은 토큰 재발급 추적을 위해 `PUT /users/me/device`도 계속 써야 함 |
| 2026-08 | 이벤트 기간(`startAt`·`endAt`)을 **날짜만**(`yyyy-MM-dd`)으로 변경 — 시·분 단위가 필요 없는 데이터라 `LocalDateTime` → `LocalDate`. ⚠️ 운영 DB의 `notice.start_at`·`end_at`은 `ddl-auto: update`가 타입을 바꾸지 않으므로 수동 `ALTER` 필요 |
| 2026-08 | 공지·이벤트 대표 이미지 업로드(`POST /admin/notices/image`) 추가 — 기존 프로필 이미지 업로더를 `common/s3/ImageS3Uploader`로 일반화해 재사용(키 경로만 주입). 백오피스 화면에 파일 선택·미리보기 추가 |
| 2026-08 | 백오피스 웹 로그인 추가 — `GET /auth/kakao/login-url`·`POST /auth/kakao/web`(인가 코드 교환). 카카오 JS SDK v2가 팝업 로그인을 제거해 인가 코드 방식으로 전환, 코드→토큰 교환은 REST API 키로 서버가 수행. 백오피스는 **가입 창구가 아니므로** 미가입 계정은 400 |
| 2026-08 | 공지·이벤트(Notice) API + 백오피스 추가 — 공지와 이벤트를 `type`으로 구분한 단일 게시물 테이블(`notice`). 앱은 게시된 것만 조회(`GET /notices`·`/notices/{id}`), 관리자는 초안 포함 CRUD(`/admin/notices`). `users.role`(USER/ADMIN) 신설, JWT `role` 클레임으로 `/admin/**` 접근 제어(권한 부족 시 403) |
| 2026-08 | 스탬프(Stamp) API 추가 — 갈맷길 구간 완주 스탬프. `POST /runs`에 `completed`를 받아(앱이 완주를 판단해 전달, 서버는 거리로 추측하지 않음) 저장 시 지급하고, 같은 응답의 `newStamps`로 **최초 획득분만** 돌려준다. 보유 목록은 `GET /stamps`(전체 + 획득 여부). `stamp`(마스터)·`user_stamp`(획득 이력) 테이블 신설 — 획득 이력이 구간이 아니라 **스탬프 ID를 참조**해, 다른 종류의 스탬프가 추가돼도 이력 테이블은 그대로 쓴다 |
| 2026-08 | 약국(Pharmacy) API 추가 — `GET /pharmacies/courses/{sectionId}`. 국립중앙의료원 전국 약국정보 조회서비스에서 **부산 1,709곳을 DB 적재**(매일 배치), 구간 매칭은 주차장과 같은 **출발/도착점 2km** 기준. 원본이 WGS84 좌표를 그대로 줘 변환이 없고, **요일별 영업시간**을 함께 반환. 행정안전부 약국 데이터도 검토했으나 좌표가 EPSG:5174라 변환이 필요하고 영업시간이 없어 배제 |
| 2026-08 | 목욕장(Bath) API 추가 — `GET /baths/courses/{sectionId}`. 행정안전부 생활_목욕장업에서 **부산 영업중 640곳을 DB 적재**(매일 배치), 2km 구간 매칭은 약국·주차장과 동일. 원본 좌표가 EPSG:5174라 **적재 시 WGS84로 변환**해 저장한다 — 부산 약국 318곳을 행안부(TM)·국립중앙의료원(WGS84) 양쪽에서 받아 대조해 오차 중앙값 4.2m로 검증. **영업시간은 원본에 없어 제공하지 않는다** |
| 2026-08 | 스탬프를 **반복 획득**으로 변경 — 완주할 때마다 다시 획득하고, 재획득 시 `count`(획득 횟수)가 올라가며 `acquiredAt`이 최신으로 갱신된다(스탬프북을 `구간 완주 · 5회 · 8/30`으로 그리기 위함). `POST /runs` 응답 필드명 **`newStamps` → `acquiredStamps`**(최초 획득분만 담던 필드가 매번 담기게 되어 이름이 어긋남). `GET /stamps`·저장 응답에 `count` 추가 |
| 2026-08 | 푸시용 디바이스 정보를 로그인에서 분리 — `POST /auth/kakao`의 `deviceToken`·`deviceOs`를 **제거**하고 `PUT /users/me/device`(upsert) 신설. FCM 토큰은 앱 재설치·장기 미사용으로 수시로 바뀌는데 로그인 때만 갱신하면 JWT가 살아 있는 동안 죽은 토큰이 남는다. 앱은 **토큰이 재발급될 때마다** 이 API를 호출해야 한다 |
| 2026-08 | 닉네임 **중복 불가**로 변경 — `GET /users/nickname/check` 신설(확인 버튼용), `PATCH /users/me`에 중복 검사 추가(중복이면 **409**), `users.nickname`에 DB 유니크 제약. 대소문자는 DB 콜레이션(`utf8mb4_unicode_ci`)이 구분하지 않고 앞뒤 공백은 제거해 저장한다. 가입 시 카카오 닉네임이 겹치면 **숫자를 붙여 자동으로 비켜간다**(가입은 실패시키지 않음) |
| 2026-09 | 푸시 수신 동의 제거 — `consents.push`, `GET/PATCH /users/me`의 `pushAgreed`, `users.push_agreed_at` 컬럼을 모두 없앰. 이벤트 푸시는 이제 `devices`에 토큰이 등록된 **모든 회원**에게 발송하고, 수신 거부는 기기 OS 알림 설정에서 처리한다. ⚠️ 운영 반영 시 수동 `ALTER TABLE users DROP COLUMN push_agreed_at;` |
| 2026-09 | 홈 코스 카드 API 추가 — `GET /course-guides`(1~9 목록), `GET /course-guides/{courseNo}`(상세: 소개 문구·설명). `course`(구간·공공데이터)와 별개인 편집용 콘텐츠로 서버에 고정 9건 내장(DB·적재 없음). 카드 이미지는 앱 서버 정적 리소스(`/images/course-guide/course-0N.png`) |
| 2026-09 | 코스 카드 이미지를 **S3로 이전** — `imageUrl`이 앱 서버 정적 경로(`/images/course-guide/course-0N.png`)가 아니라 S3 URL(`https://runimages.s3.ap-northeast-2.amazonaws.com/course-guide/course-0N.jpg`)을 내려준다. **앱은 응답의 `imageUrl`을 그대로 쓰므로 변경 없음**(URL을 직접 조립하고 있다면 수정 필요). 이미지 교체는 S3 같은 키에 덮어쓰면 되고 재배포가 필요 없다 |
| 2026-09 | 공지·이벤트 **초안(published) 제거** — 등록하면 즉시 앱에 노출되고 전 회원 알림 1회. `published` 요청·응답 필드와 `notice.published` 컬럼 삭제, `PATCH /admin/notices`의 게시 토글도 제거. **수정은 알림 재발송 안 함**(기존엔 게시↔초안 토글 시마다 재발송되던 버그). **삭제 시 그 게시물 알림도 함께 정리**(고아 알림 방지). ⚠️ 운영 반영 시 수동 `ALTER TABLE notice DROP COLUMN published;` |
