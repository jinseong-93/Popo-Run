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


### GET /auth/kakao/app-login-url · POST /auth/kakao/app

인가 코드 방식. SDK 방식(`POST /auth/kakao`)의 대안으로, **앱이 카카오 액세스 토큰을 다루지 않습니다.**

```
[앱]                        [백엔드]                  [카카오 서버]
  |                             |                           |
  | 1. GET /auth/kakao/app-login-url                        |
  |────────────────────────→    |                           |
  | 2. 인가 페이지 URL 반환      |                           |
  |←────────────────────────    |                           |
  |                             |                           |
  | 3. 브라우저/WebView로 인가 URL 열기 → 로그인·동의         |
  |─────────────────────────────────────────────────────→  |
  |                             |                           |
  | 4. redirect_uri로 인가 코드(code) 전달                   |
  |←─────────────────────────────────────────────────────  |
  |                             |                           |
  | 5. POST /auth/kakao/app     |                           |
  |   { code, consents }        |                           |
  |────────────────────────→    |                           |
  |                             | 6. code → 액세스 토큰 교환 |
  |                             |──────────────────────────→|
  |                             | 7. 액세스 토큰으로 유저 조회|
  |                             |──────────────────────────→|
  |                             | 8. 가입/로그인 → JWT 발급  |
  | 9. JWT 반환                  |                           |
  |←────────────────────────    |                           |
```

**Request Body** — `POST /auth/kakao`와 동일하되 `accessToken` 대신 `code`

```json
{
  "code": "카카오 인가 코드",
  "consents": { "terms": true, "privacy": true, "location": true, "marketing": false },
  "deviceToken": "fcm-device-token",
  "deviceOs": "ANDROID"
}
```

**Response** — `POST /auth/kakao`와 동일 스키마

### 두 방식 비교

| | SDK 방식 (`POST /auth/kakao`) | 인가 코드 방식 (`POST /auth/kakao/app`) |
|---|---|---|
| 앱이 보내는 것 | 카카오 액세스 토큰 | 인가 코드(`code`) |
| 토큰 교환 주체 | 카카오 SDK (앱 내부) | **서버** |
| 앱이 카카오 토큰을 만지나 | 만짐 | **안 만짐** |
| 카카오톡 간편로그인 | ✅ 가능 | ❌ (아이디·비밀번호 입력) |
| 앱에 필요한 카카오 키 | 네이티브 앱 키 | 없음 (서버가 REST API 키 사용) |

> 두 엔드포인트는 **공존**한다. 앱이 어느 쪽을 쓰든 이후 처리(가입 분기·동의 기록·디바이스 저장·JWT 발급)는
> `AuthService.loginWithKakaoAccessToken()`으로 동일하게 흐른다.

### 인가 코드 방식 주의사항

- **redirect_uri는 인가 요청과 토큰 교환에서 정확히 일치해야 한다.** 어긋나면 카카오가 거부한다(KOE 계열).
  그래서 서버가 `kakao.app-redirect-uri` 하나로 양쪽을 만든다 — 앱은 redirect_uri를 직접 구성하지 않는다.
- `kakao.app-redirect-uri` 값은 **카카오 콘솔에 Redirect URI로 등록**돼 있어야 한다.
- **인가 코드는 1회용.** 같은 코드로 재요청하면 401이다.
- 설정이 비어 있으면 이 두 API만 503이고 나머지는 정상 동작한다.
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
| `user_id` | BIGINT (FK) | users.id 참조 |
| `token` | VARCHAR | FCM(Android) / APNs(iOS) 토큰 |
| `os` | ENUM | `ANDROID`, `IOS` |
| `created_at` | DATETIME | |

> 유저가 앱 재설치 또는 기기 변경 시 token이 바뀌므로, 로그인할 때마다 upsert 처리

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

---

## 환경변수

`application-prod.yml` / `application-local.yml`에 추가:

```yaml
jwt:
  secret: your-secret-key   # 최소 32자 이상 랜덤 문자열
  expiration: 2592000000    # 30일 (ms)

kakao:
  rest-api-key: your-rest-api-key     # 콘솔 -> 앱 키 -> REST API 키. 인가 코드 방식 토큰 교환에 사용
  client-secret: your-client-secret   # 콘솔에서 Client Secret을 켰다면 필수
  redirect-uri: https://.../backoffice/   # 백오피스 웹 로그인용 redirect_uri
  app-redirect-uri: ""                # 앱 인가 코드 로그인용. 콘솔에 등록한 값과 정확히 같아야 함
  admin-key: your-admin-key           # 콘솔 -> 앱 키 -> Admin 키. 탈퇴 시 연결 끊기에 사용
```

> JWT secret과 카카오 어드민 키는 절대 GitHub에 올리지 않습니다.
