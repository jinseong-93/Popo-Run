# Boogi-Run API 명세서

> 백엔드 API 명세. 기능 추가 시 해당 도메인 섹션에 함께 갱신합니다.
> 도메인 구분은 코드 패키지(`auth`·`user`·`course`…)와 일치시킵니다.

## 개요

| 항목 | 값 |
|------|-----|
| Base URL (운영) | `https://boogi-run.ddns.net` |
| Base URL (로컬) | `http://localhost:8080` |
| 응답 형식 | 공통 래퍼 `ApiResponse` (아래) |
| 인증 | JWT (`Authorization: Bearer {token}`) — 카카오 로그인으로 발급 |
| 인코딩 | UTF-8 |
| 인터랙티브 문서 | `{Base URL}/swagger-ui.html` (Swagger UI — 브라우저에서 호출 테스트) |

> 이 마크다운은 설계·개요용, Swagger UI(`/swagger-ui.html`)는 코드에서 자동 생성되는 최신 명세·테스트용입니다.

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
| 403 | 권한이 없습니다. | 권한 부족 |
| 404 | 리소스를 찾을 수 없습니다. | 대상 없음 |
| 500 | 서버 오류가 발생했습니다. | 내부 오류 |
| 503 | 외부 데이터를 불러올 수 없습니다. 잠시 후 다시 시도해주세요. | 공공 API 호출 실패/타임아웃 |

## API 목록 (도메인별)

### 🔐 인증 (Auth)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `POST /auth/kakao` | 카카오 로그인 (가입/로그인 통합) | 공개 |

### 👤 회원 (User)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /users/me` | 내 정보 조회 | JWT |

### 🥾 코스 (Course)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /courses` | 갈맷길 코스 목록 + 경로(솎은 좌표) | 공개 |
| `GET /courses/{sectionId}` | 단일 구간 (코스 정보 + 솎은 경로) | 공개 |

### 🚻 편의시설 (Facility)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /facilities/restrooms` | 갈맷길 화장실 목록 (구간 필터 가능) | 공개 |
| `GET /facilities/courses/{sectionId}` | 구간별 편의시설 묶음 (화장실 + 주차장) | 공개 |

### 💆 웰니스 (Wellness)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /wellness/courses/{sectionId}` | 구간 종료점 인근 웰니스 스팟 (전체 테마, 거리순) | 공개 |
| `GET /wellness/{contentId}` | 웰니스 스팟 상세 | 공개 |

### 🌤 날씨 (Weather)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /weather/courses/{sectionId}` | 구간 출발점 기준 현재 날씨 + 미세먼지 | 공개 |

### ⚙️ 공통 (Common)
| 메서드 · 경로 | 설명 | 인증 |
|---------------|------|------|
| `GET /health` | 서버 상태 체크 | 공개 |

### 추가 예정 (Phase 5)
| 도메인 | 예정 API |
|--------|----------|
| 🗺️ 관광 (Tour) | 맛집·명소·혼잡도 |
| ☁️ 날씨 (Weather) | 기상·미세먼지 |
| 🏃 러닝 (Running) | 러닝 기록 저장/조회 |
| 🏅 스탬프·랭킹 (Stamp/Rank) | 스탬프 획득, 순위 |

## 데이터 소스 / 갱신

| 도메인 | 데이터 소스 | 제공 방식 |
|--------|------------|-----------|
| 코스 | 부산 갈맷길 공공데이터 | DB 적재 · 매일 배치 갱신 |
| 화장실 | 부산 갈맷길편의시설 OpenAPI | DB 적재 · 매일 배치 갱신 (구간 정보 원본 제공) |
| 주차장 | 부산광역시 공영주차장 정보 | DB 적재 · 매일 배치 갱신 (구간 출발/도착점 2km 매칭, 중복 가능) |
| 웰니스 | 한국관광공사 웰니스 관광정보 | 실시간 호출 (DB 미저장) |
| 날씨 | 기상청 단기예보 | DB 적재 · **시간당** 배치 갱신 (출발점 격자) |
| 미세먼지 | 에어코리아 대기오염정보/측정소정보 | DB 적재 · **시간당** 배치 갱신 (출발점 최근접 측정소) |

> 공공데이터는 백엔드가 호출하고 프론트는 우리 API만 호출합니다. 데이터 소스 원칙은 `docs/DEV_PLAN.md` 참고.

---

## 🔐 인증 (Auth)

### POST /auth/kakao

카카오 액세스 토큰을 검증하고 우리 서버 JWT를 발급합니다. 신규면 가입, 기존이면 로그인.

**Request Body**
```json
{
  "accessToken": "카카오 액세스 토큰",   // 필수
  "deviceToken": "FCM/APNs 푸시 토큰",   // 선택
  "deviceOs": "ANDROID"                  // 선택 (ANDROID | IOS)
}
```

**Response** `200`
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

- `isNewUser`: 신규 가입 여부 (프론트 온보딩 분기용)
- 에러: `401`(유효하지 않은 카카오 토큰), `400`(accessToken 누락)

---

## 👤 회원 (User)

### GET /users/me

**Request Header**: `Authorization: Bearer {JWT}`

**Response** `200`
```json
{
  "success": true,
  "message": "ok",
  "data": { "userId": 1, "nickname": "홍길동", "profileImage": "https://..." }
}
```

- 에러: `401`(미인증), `404`(유저 없음)

---

## 🥾 코스 (Course)

### GET /courses

갈맷길 코스 목록을 코스 정보 + **지도 표시용 경로 좌표(솎은 track)**와 함께 반환합니다. 한 번의 호출로 전체 갈맷길을 지도에 그릴 수 있습니다.
부산시 공공데이터를 DB에 적재해 두고 서빙하며, 매일 배치로 갱신합니다.

**Response** `200`
```json
{
  "success": true,
  "message": "ok",
  "data": [
    {
      "sectionId": "1-1",
      "courseName": "1코스",
      "courseType": "1",
      "sectionName": "1-1 구간",
      "route": "임랑해수욕장 ~ ... ~ 송정해수욕장",
      "routeDetail": "임랑해수욕장 - (2.5km / 50분) - ...",
      "difficulty": "하",
      "imageUrl": "https://www.busan.go.kr/galmaetgil/tour0101",
      "track": [ { "lat": 35.315959, "lng": 129.262139 }, "...약 200개" ]
    }
  ]
}
```

- `data`는 9개 코스, 23개 구간 배열
- `track`: 구간당 약 200개로 솎은 좌표 (전체 응답 ~165KB). 지도 polyline용
- 에러: `503`(공공 API 호출 실패)

### GET /courses/{sectionId}

특정 구간 하나의 코스 정보 + 솎은 경로를 반환합니다 (`/courses`의 단일 구간 버전).

**Request 예시**: `GET /courses/1-1`

**Response** `200` — `/courses` 배열의 한 항목과 동일한 구조 (단일 객체)
```json
{
  "success": true,
  "message": "ok",
  "data": {
    "sectionId": "1-1",
    "courseName": "1코스",
    "courseType": "1",
    "sectionName": "1-1 구간",
    "route": "임랑해수욕장 ~ ... ~ 송정해수욕장",
    "routeDetail": "임랑해수욕장 - (2.5km / 50분) - ...",
    "difficulty": "하",
    "imageUrl": "https://www.busan.go.kr/galmaetgil/tour0101",
    "track": [ { "lat": 35.315959, "lng": 129.262139 }, "...약 200개" ]
  }
}
```

- 에러: `404`(없는 구간)

---

## 🚻 편의시설 (Facility)

### GET /facilities/restrooms

갈맷길 주변 화장실 목록을 반환합니다. 부산 공공데이터를 DB에 적재해 두고 서빙하며, 매일 배치로 갱신합니다.

**Query Parameter** (선택)

| 파라미터 | 설명 | 예시 |
|----------|------|------|
| `section` | 코스-구간으로 필터 (없으면 전체) | `2-2` |

**Request 예시**: `GET /facilities/restrooms?section=2-2`

**Response** `200`
```json
{
  "success": true,
  "message": "ok",
  "data": [
    {
      "name": "광안리해수욕장 생활문화센터(지하) 공중화장실",
      "type": "공중화장실",
      "roadAddress": "부산광역시 수영구 광안해변로 219",
      "jibunAddress": "부산광역시 수영구 광안동 192-20",
      "unisex": false,
      "tel": "051-610-4445",
      "openTime": "24시",
      "alarmBell": "여자",
      "sectionId": "2-2",
      "lat": 35.15377436,
      "lng": 129.118533
    }
  ]
}
```

- `section` 미지정 시 전체 화장실 반환
- `sectionId`: 해당 화장실이 속한 코스-구간 (없으면 `null`)

### GET /facilities/courses/{sectionId}

특정 코스 구간의 편의시설을 **타입별로 묶어** 한 번에 반환합니다. 프론트가 한 번 호출로 받아 타입별로 필터/표시합니다.

- **화장실**: 갈맷길 데이터가 제공하는 공식 구간 매핑 그대로
- **주차장**: 부산 공영주차장을 **구간 출발/도착점 2km 이내** 기준으로 매칭 (적재 배치 시 계산). 한 주차장이 여러 구간에 걸치면 **각 구간에 중복 노출**되며, 응답의 `sectionIds`에 매칭된 구간이 모두 담김

**Request 예시**: `GET /facilities/courses/2-2`

**Response** `200`
```json
{
  "success": true,
  "message": "ok",
  "data": {
    "restrooms": [
      { "name": "광안리해수욕장 ... 공중화장실", "type": "공중화장실", "sectionId": "2-2", "lat": 35.1537, "lng": 129.1185, "...": "..." }
    ],
    "parkings": [
      { "name": "광안리해수욕장공영주차장", "type": "노외", "capacity": 54, "sectionIds": ["2-1", "2-2"], "lat": 35.155, "lng": 129.116, "...": "..." }
    ]
  }
}
```

- 매칭된 시설이 없으면 해당 배열은 빈 배열(`[]`)
- 화장실 항목 구조는 `GET /facilities/restrooms`와 동일
- 웰니스(회복 스팟)는 성격이 달라 별도 API(`GET /wellness/courses/{sectionId}`)로 제공

---

## 💆 웰니스 (Wellness)

> 한국관광공사 웰니스 관광정보를 **실시간 호출**합니다 (DB 저장 안 함). "갈맷길 러닝 후 회복" 컨셉으로 온천·찜질방·스파·힐링 등 웰니스 스팟을 안내합니다.

### GET /wellness/courses/{sectionId}

해당 갈맷길 구간의 **종료 지점 기준** 반경 내 웰니스 스팟을 거리순으로 반환합니다. 반경 내에 없으면 **부산 전역**에서 가까운 순으로 폴백합니다.

**Path Parameter**: `sectionId` (예: `2-2`)

**Query Parameter** (선택)

| 파라미터 | 설명 | 기본값 |
|----------|------|--------|
| `radius` | 검색 반경(m) | `10000` |

**Request 예시**: `GET /wellness/courses/2-2?radius=10000`

**Response** `200`
```json
{
  "success": true,
  "message": "ok",
  "data": [
    {
      "contentId": "126108",
      "title": "해운대온천센터",
      "address": "부산광역시 해운대구 중동2로 16",
      "lat": 35.1634406103,
      "lng": 129.1645768542,
      "distanceM": 8000,
      "thumbImage": "http://tong.visitkorea.or.kr/...",
      "theme": "EX050100",
      "themeName": "온천/사우나/스파"
    }
  ]
}
```

- 전체 웰니스 테마를 반환하며, 종류는 `theme`(코드)/`themeName`(한글명)으로 구분 (프론트에서 필터)
- `distanceM`: 구간 종료 지점에서의 거리(m)
- 에러: `404`(없는 구간), `503`(공공 API 호출 실패)

### GET /wellness/{contentId}

웰니스 스팟 상세 (공통정보 + 소개정보 병합).

**Request 예시**: `GET /wellness/126108`

**Response** `200`
```json
{
  "success": true,
  "message": "ok",
  "data": {
    "contentId": "126108",
    "title": "해운대온천센터",
    "theme": "EX050100",
    "themeName": "온천/사우나/스파",
    "address": "부산광역시 해운대구 중동2로 16",
    "lat": 35.1634406103,
    "lng": 129.1645768542,
    "overview": "해운대 온천센터는 ...",
    "homepage": "<a href=\"http://www.haeundaespa.com/\">...</a>",
    "image": "http://tong.visitkorea.or.kr/...",
    "infocenter": "051-740-7000",
    "parking": "가능",
    "usetime": "- 평일 04:00~23:59 ...",
    "restdate": "매주 수요일 / 설·추석 연휴 / 센터 점검 날"
  }
}
```

- 에러: `404`(없는 콘텐츠), `503`(공공 API 호출 실패)

---

## 🌤 날씨 (Weather)

> 기상청 단기예보 + 에어코리아 미세먼지를 **시간당 배치로 DB에 적재**하고, 요청 시 DB만 조회합니다(외부 API 호출 X → 빠름·장애에 강함). 기준점은 **구간 출발점**.

### GET /weather/courses/{sectionId}

구간 출발점 기준 **현재** 날씨(격자)와 미세먼지(최근접 측정소)를 함께 반환합니다.

**Request 예시**: `GET /weather/courses/2-2`

**Response** `200`
```json
{
  "success": true,
  "message": "ok",
  "data": {
    "weather": {
      "temp": 23.9, "sky": "구름많음", "precipitation": "없음",
      "humidity": 79, "windSpeed": 3.6, "windBearing": "ENE", "rain1h": 0.0
    },
    "airQuality": {
      "station": "우동",
      "pm10": 20, "pm10Grade": "좋음",
      "pm25": 10, "pm25Grade": "좋음",
      "khai": 61, "khaiGrade": "보통",
      "measuredAt": "2026-06-30 11:00"
    }
  }
}
```

- `sky`: 맑음/구름많음/흐림 · `precipitation`: 없음/비/눈/소나기 · 등급: 좋음/보통/나쁨/매우나쁨
- 해당 격자/측정소 데이터가 없으면 `weather`/`airQuality`가 `null`일 수 있음
- 에러: `404`(없는 구간)

---

## ⚙️ 공통 (Common)

### GET /health

서버 상태 체크.

**Response** `200`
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
