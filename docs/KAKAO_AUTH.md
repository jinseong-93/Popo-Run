# 카카오 로그인 가이드

> 카카오 OAuth를 프론트에서 처리하고, 백엔드는 토큰 검증 + JWT 발급을 담당합니다.

---

## 전체 흐름

```
[앱]                        [백엔드]                  [카카오 서버]
  |                             |                           |
  | 1. 카카오 SDK 로그인         |                           |
  |─────────────────────────────────────────────────────→  |
  |                             |                           |
  | 2. 카카오 액세스 토큰 수신   |                           |
  |←─────────────────────────────────────────────────────  |
  |                             |                           |
  | 3. POST /auth/kakao          |                           |
  |   { accessToken: "..." }    |                           |
  |────────────────────────→    |                           |
  |                             | 4. 카카오 API로 토큰 검증  |
  |                             |──────────────────────────→|
  |                             |                           |
  |                             | 5. 유저 정보 응답          |
  |                             |←──────────────────────────|
  |                             |                           |
  |                             | 6. DB 저장 (신규/기존 분기)|
  |                             | 7. 우리 JWT 발급           |
  |                             |                           |
  | 8. JWT 반환                  |                           |
  |←────────────────────────    |                           |
```

---

## API 명세

### POST /auth/kakao

카카오 액세스 토큰을 받아 로그인 처리 후 JWT를 반환합니다.

**Request Body**
```json
{
  "accessToken": "카카오 액세스 토큰",
  "deviceToken": "FCM 또는 APNs 푸시 토큰 (선택)",
  "deviceOs": "ANDROID 또는 IOS (선택)"
}
```

> `deviceToken`/`deviceOs`는 선택. 둘 다 보내면 device 테이블에 upsert, 없으면 건너뜀.

**Response** (모든 API 공통으로 `ApiResponse` 래퍼 사용)
```json
{
  "success": true,
  "message": "ok",
  "data": {
    "accessToken": "우리 서버 JWT",
    "userId": 1,
    "nickname": "홍길동",
    "isNewUser": true
  }
}
```

---

### POST /auth/kakao/check

가입 여부만 확인한다. **가입도 로그인도 하지 않는다** — 계정을 만들지 않고 `lastLoginAt`도 건드리지 않는다.
앱이 약관 동의 화면을 띄울지 바로 로그인할지 미리 정하기 위한 용도다.

```
카카오 SDK 로그인 → accessToken 획득
   └─ POST /auth/kakao/check   { accessToken }
        ├─ { registered: true }                      → POST /auth/kakao { accessToken }  → 로그인
        ├─ { registered: false, rejoinableAt: "..." } → 재가입 제한 안내 (가입 불가)
        └─ { registered: false }                     → 약관 동의 화면
                                                     → POST /auth/kakao { accessToken, consents } → 가입
```

> 이 API가 없어도 `POST /auth/kakao`를 `consents` 없이 호출해 `CONSENT_REQUIRED`(400)를 받으면 미가입임을 알 수 있다.
> 다만 ① 정상적인 화면 분기를 에러로 처리하게 되고 ② **기존 회원은 그 호출로 로그인까지 되어버린다.**
> 확인만 하고 싶을 때 쓰라고 분리했다.

---

## 백엔드 처리 순서

```
1. 카카오 액세스 토큰 수신
        ↓
2. GET https://kapi.kakao.com/v2/user/me
   (Authorization: Bearer {accessToken})
        ↓
3. 카카오 유저 ID 추출
        ↓
4. DB 조회 (kakao_id로 유저 존재 여부 확인)
   ├── 신규 유저 → INSERT (회원가입)
   └── 기존 유저 → 마지막 로그인 시각 UPDATE
        ↓
5. device 테이블에 토큰 저장/업데이트
        ↓
6. 우리 서버 JWT 발급 (userId 포함)
        ↓
7. JWT 반환
```

---

## DB 테이블 설계

### users

| 컬럼 | 타입 | 설명 |
|------|------|------|
| `id` | BIGINT (PK) | 내부 유저 ID |
| `kakao_id` | BIGINT (UNIQUE) | 카카오 고유 ID (카카오가 숫자 ID 반환) |
| `nickname` | VARCHAR | 닉네임 (가입 시 카카오 닉네임, 이후 사용자 수정 가능) |
| `name` | VARCHAR (NULL) | 이름 — 온보딩(기본정보 입력)에서 사용자가 입력 |
| `email` | VARCHAR (NULL) | 이메일 — 카카오 동의 시 가입 때 초기값, 이후 사용자 수정 가능 |
| `profile_image` | VARCHAR | 카카오 프로필 이미지 URL |
| `last_login_at` | DATETIME | 마지막 로그인 시각 |
| `created_at` | DATETIME | 가입 시각 |

> 카카오 로그인은 본인확인 용도로만 사용. 로그인 성공(=가입) 후 앱이 온보딩 화면에서
> 이름·이메일·닉네임을 입력받아 `PATCH /users/me`로 저장하고, 마이페이지에서도 같은 API로 수정한다.
> (상세 명세는 `docs/API_SPEC.md` 회원 섹션)

### devices

| 컬럼 | 타입 | 설명 |
|------|------|------|
| `id` | BIGINT (PK) | |
| `user_id` | BIGINT (FK, UNIQUE) | users.id 참조. 회원당 1행 (`uk_devices_user_id`) |
| `token` | VARCHAR | FCM(Android) / APNs(iOS) 토큰 |
| `os` | ENUM | `ANDROID`, `IOS` |
| `created_at` | DATETIME | |

> 유저가 앱 재설치 또는 기기 변경 시 token이 바뀐다. 앱은 토큰 재발급 때마다 `PUT /users/me/device`로 upsert하고,
> `POST /auth/kakao`에도 `deviceToken`/`deviceOs`를 실어 최초 등록을 겸할 수 있다. (회원당 1행)

---

## JWT 구성

```
Header: { alg: HS256 }
Payload: { userId: 1, iat: ..., exp: ... }
```

- 만료 시간: 30일 (조정 가능)
- 이후 모든 API 요청은 `Authorization: Bearer {JWT}` 헤더로 인증
- 토큰이 없거나 유효하지 않으면 `401 { "success": false, "message": "인증이 필요합니다." }`

---

## GET /users/me

JWT 인증 확인용 내 정보 조회 API.

**Request Header**: `Authorization: Bearer {JWT}`

**Response**
```json
{
  "success": true,
  "message": "ok",
  "data": {
    "userId": 1,
    "nickname": "홍길동",
    "name": "홍길동",
    "email": "runner@example.com",
    "profileImage": "https://..."
  }
}
```

---

## 카카오 API 호출 예시

```
GET https://kapi.kakao.com/v2/user/me
Authorization: Bearer {카카오 액세스 토큰}
```

**응답 예시**
```json
{
  "id": 123456789,
  "kakao_account": {
    "email": "runner@example.com",
    "profile": {
      "nickname": "홍길동",
      "profile_image_url": "https://..."
    }
  }
}
```

> `kakao_account.email`은 카카오 개발자 콘솔에서 **이메일 동의항목**이 설정된 경우에만 내려온다.
> 없으면 null — 가입 시 이메일 없이 저장되고, 온보딩에서 사용자가 직접 입력하면 된다.

---

## 연결 끊기 (회원 탈퇴)

`DELETE /users/me`로 회원이 탈퇴하면 우리 DB에서 계정을 지우는 것과 함께 **카카오 연결도 끊는다**.
탈퇴 시점에는 사용자의 카카오 액세스 토큰이 없으므로(서버가 보관하지 않음), **어드민 키로 회원번호를 지정**해 호출한다.

```
POST https://kapi.kakao.com/v1/user/unlink
Authorization: KakaoAK {어드민 키}
Content-Type: application/x-www-form-urlencoded

target_id_type=user_id&target_id={users.kakao_id}
```

> 실패해도 **탈퇴는 그대로 진행**된다 (경고 로그만 기록). 카카오 장애로 탈퇴가 막히면 안 되기 때문.
> 어드민 키가 설정되지 않은 환경(CI·테스트)에서는 호출을 건너뛴다.

### 재가입 제한 (탈퇴 후 7일)

> ⚠️ **2026-08-28부터 임시 해제 중** — 테스트 배포 기간이라 `WithdrawnUser.REJOIN_COOLDOWN`을 `Duration.ZERO`로 두어 아래 차단이 동작하지 않는다. 탈퇴 이력은 그대로 쌓인다. **운영 배포 전 7일로 복구할 것.**

탈퇴한 계정은 **7일이 지나야 다시 가입**할 수 있다. 그런데 `users` 행을 완전 삭제하므로
"이 사람이 언제 탈퇴했는지"를 알 방법이 없다 — 그래서 최소한의 이력만 따로 남긴다.

```
withdrawn_user
  kakao_id      BIGINT   PK   -- 카카오 회원번호 (unlink 후 재로그인해도 같은 값)
  withdrawn_at  DATETIME      -- 탈퇴 시각
```

- **남기는 것은 이 두 값뿐이다.** 닉네임·이메일·프로필·러닝 기록은 지금처럼 완전 삭제된다.
- 쿨다운이 끝나면 **일일 배치(04:30 KST)가 이력도 지운다.** 보관 목적이 사라지면 식별자도 남기지 않는다.
- 검사는 **신규 가입 분기에서만** 한다. 기존 회원 로그인은 이력이 있든 없든 영향받지 않는다.
- **약관 동의 검사보다 먼저** 검사한다 — 동의를 다 받아놓고 거부하면 사용자가 헛수고를 한 셈이 된다.
- 배치 전이라도 **기간만 지났으면 가입할 수 있다** (이력 존재가 아니라 시각으로 판단).

> ⚠️ **개인정보처리방침에 근거를 명시해야 한다** — "재가입 제한을 위해 탈퇴 회원의 카카오 회원번호를 7일간 보관한다".

### 웹 탈퇴 페이지

앱 설치 없이 계정을 삭제할 수 있는 URL을 요구하는 **Google Play 요건** 때문에 `/withdraw/`(정적 HTML)를 둔다.
카카오 로그인으로 본인을 확인한 뒤 위 `DELETE /users/me`를 호출하는 것이 전부다.

```
/withdraw/  →  GET /auth/kakao/login-url?purpose=WITHDRAW  →  카카오 로그인
            →  /withdraw/?code=...  →  POST /auth/kakao/web { code, purpose: "WITHDRAW" }
            →  JWT  →  DELETE /users/me
```

- **가입은 시키지 않는다.** 미가입 계정으로 로그인하면 `NOT_A_MEMBER`(400) — 지울 계정이 없으니 맞는 응답이다.
- **JWT를 localStorage에 저장하지 않는다.** 한 번 쓰고 버리는 삭제 플로우라 저장할 이유가 없고,
  공용 기기에 남기지 않는 편이 안전하다. 새로고침하면 처음부터 다시 시작한다.
- **앱 내 탈퇴 화면은 이 페이지를 WebView로 감싸지 않는다.** 앱은 이미 JWT가 있어 `DELETE /users/me`를
  바로 부르면 되지만, WebView는 앱의 로그인 상태를 물려받지 못해 재로그인이 필요하다.

### redirect_uri 분리

카카오는 **토큰 교환 시 `redirect_uri`가 인가 요청 때와 정확히 일치**해야 한다. 백오피스와 탈퇴 페이지는
로그인 후 돌아갈 주소가 다르므로 `purpose`(`BACKOFFICE` | `WITHDRAW`)로 구분하고, 서버가 그 값에 맞는
`redirect_uri`로 인가 URL 생성과 토큰 교환을 **양쪽 다** 처리한다. 클라이언트는 `redirect_uri`를 직접 만들지 않는다.

> 두 주소 모두 **카카오 콘솔에 Redirect URI로 등록**돼 있어야 한다. 등록되지 않으면 카카오가 인가 단계에서 거부한다.
> 설정이 비어 있으면 해당 용도의 API만 503이고 나머지는 정상 동작한다.

---

## 환경변수

`application-prod.yml` / `application-local.yml`에 추가:

```yaml
jwt:
  secret: your-secret-key   # 최소 32자 이상 랜덤 문자열
  expiration: 2592000000    # 30일 (ms)

kakao:
  rest-api-key: your-rest-api-key         # 콘솔 -> 앱 키 -> REST API 키. 웹 로그인 토큰 교환에 사용
  client-secret: your-client-secret       # 콘솔에서 Client Secret을 켰다면 필수
  redirect-uri: https://.../backoffice/   # 백오피스 웹 로그인용
  withdraw-redirect-uri: https://.../withdraw/   # 웹 탈퇴 페이지용
  admin-key: your-admin-key               # 콘솔 -> 앱 키 -> Admin 키. 탈퇴 시 연결 끊기에 사용
```

> `redirect-uri`·`withdraw-redirect-uri`는 **카카오 콘솔에 등록한 값과 문자 하나까지 같아야** 한다
> (끝의 `/` 포함). 로컬은 `http://localhost:8080/...`도 함께 등록해 두면 편하다.

> JWT secret과 카카오 어드민 키는 절대 GitHub에 올리지 않습니다.
