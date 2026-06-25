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
| `nickname` | VARCHAR | 카카오 닉네임 |
| `profile_image` | VARCHAR | 카카오 프로필 이미지 URL |
| `last_login_at` | DATETIME | 마지막 로그인 시각 |
| `created_at` | DATETIME | 가입 시각 |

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
    "profile": {
      "nickname": "홍길동",
      "profile_image_url": "https://..."
    }
  }
}
```

---

## 환경변수

`application-prod.yml` / `application-local.yml`에 추가:

```yaml
jwt:
  secret: your-secret-key   # 최소 32자 이상 랜덤 문자열
  expiration: 2592000000    # 30일 (ms)
```

> JWT secret은 절대 GitHub에 올리지 않습니다.
