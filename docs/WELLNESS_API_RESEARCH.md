# 웰니스 관광정보 API 조사 (Wellness Tourism API)

> 한국관광공사 **웰니스 관광정보 서비스**(`WellnessTursmService`)를 포포런에 어떻게 쓸지 분석한 문서.
> "갈맷길 러닝 → 근처 온천/스파/찜질방에서 **회복(recovery)**" 컨셉으로 활용 검토.
>
> ⚠️ `serviceKey`는 코드/문서에 노출 금지. 아래 예시의 `${SERVICE_KEY}`는 data.go.kr 발급 인증키로 치환.

---

## 왜 이 API인가 (포포런 관점)

### 1. ⭐ 공모전 필수 규정 충족
공모문 핵심 규정은 단 하나 — **"한국관광공사 OpenAPI 필수 활용"**. 현재 포포런이 쓰는 외부 API(갈맷길·화장실·주차장)는 **전부 부산시(6260000/B552587) 데이터**라 한국관광공사 API가 0개다. 이 웰니스 API(B551011)가 **그 필수 요건을 채우는 첫 한국관광공사 OpenAPI**가 된다.

### 2. 컨셉 적합성 — "러닝 후 회복"
갈맷길 러닝 후 근처 **온천/사우나/찜질방/한방**에서 근육 회복. 러닝앱에 자연스럽게 붙는 웰니스 스토리. 부산에 데이터 있음(예: `센텀시티 스파랜드`, 해운대구).

### 3. 위치기반 조회가 러닝앱에 최적
`locationBasedList`가 **좌표 + 반경(최대 20km) + 거리순 정렬**을 지원 → 이미 DB에 있는 **갈맷길 코스 좌표(`CourseTrack`)** 기준으로 인근 회복 스팟을 바로 뽑을 수 있다.

---

## 서비스 개요

| 항목 | 내용 |
|------|------|
| 서비스 ID | `WellnessTursmService` (한국관광공사 B551011) |
| Base URL | `http://apis.data.go.kr/B551011/WellnessTursmService` |
| 인증 | data.go.kr ServiceKey (URL Encode) |
| 응답 포맷 | XML(기본) / JSON(`_type=json`) |
| 좌표계 | WGS84. **`mapX`=경도(lng), `mapY`=위도(lat)** ← 주차장(xCdnt=위도)과 반대이니 주의 |
| 데이터 갱신주기 | 일 1회 |
| 필수 공통 파라미터 | `MobileOS`(ETC 등), `MobileApp`(앱명, 통계용 필수), `langDivCd`(KOR) |

### 활용신청 상태 — 2026-06-25
- **신청함** (9개 상세기능 전부 선택). **오퍼레이션별 일일 트래픽 1,000건** (공유 아님 — 예: `locationBasedList` 1,000 + `detailCommon` 1,000 …).
- 신청 직후 키 반영 전이라 호출 시 **403 Forbidden** (자동승인 약 10분 후 사용 가능).

> ✅ **이후 승인·구현 완료** — `wellness` 도메인으로 실시간 호출 구현됨. API 명세는 `docs/API_SPEC.md`(웰니스) 참고.

---

## 오퍼레이션 (9종, 각 1,000건/일)

| 오퍼레이션 | 기능 | 포포런 사용 |
|-----------|------|------------|
| `ldongCode` | 법정동 시도/시군구 코드 | 부산(26) 코드 매칭용 (보조) |
| `areaBasedList` | 지역기반 목록 | 부산 전체 웰니스 목록 (보조) |
| **`locationBasedList`** | **위치기반 목록 (좌표+반경+거리순)** | **★ 핵심 — 코스 인근 회복 스팟** |
| `searchKeyword` | 키워드 검색 | "스파" 등 검색 (보조) |
| `wellnessTursmSyncList` | 동기화 목록 (표출여부) | DB 적재 동기화용 (실시간 호출 택하면 불필요) |
| **`detailCommon`** | **공통정보 (개요·연락처·주소·좌표·이미지)** | **★ 상세 화면** |
| **`detailIntro`** | **소개정보 (주차·이용시간·쉬는날)** | **★ 상세 화면 실용정보** |
| `detailInfo` | 반복정보 (요금·시설·안내) | 상세 보강 (선택) |
| `detailImage` | 이미지 목록 | 상세 갤러리 (선택) |

---

## 코드표

### 웰니스 테마 (`wellnessThemaCd`) — 러닝 회복 적합도

| 코드 | 테마 | 적합도 |
|------|------|--------|
| `EX050100` | 온천/사우나/스파 | ◎ 러닝 후 최적 |
| `EX050200` | 찜질방 | ◎ |
| `EX050300` | 한방 체험 | ○ 근육 케어 |
| `EX050700` | 자연 치유 | ○ 야외 러닝과 결 |
| `EX050400` | 힐링 명상 | △ 쿨다운 |
| `EX050500` | 뷰티 스파 | △ |
| `EX050600` | 기타 웰니스 | △ |

### 콘텐츠 타입 (`contentTypeId`, 국문)
관광지 12 · 문화시설 14 · 행사 15 · 레포츠 28 · 숙박 32 · 쇼핑 38 · 음식점 39 · 여행코스 25

---

## 핵심 데이터 조합 (권장 흐름)

문서 권장 흐름(`locationBasedList → detailCommon/detailIntro/detailImage`)을 포포런에 맞게:

```
갈맷길 코스(구간) 좌표  ← DB의 CourseTrack에서 추출
        │  locationBasedList
        │   mapX=경도, mapY=위도, radius=5000~8000,
        │   arrange=E(거리순), wellnessThemaCd=EX050100/EX050200 …
        ▼
근처 회복 스팟 목록  (title, baseAddr, dist, mapX/mapY, thumbImage, wellnessThemaCd)
        │  detailCommon(contentId)      → 개요(overview)·연락처·이미지
        │  detailIntro(contentId,typeId) → parking(주차)·usetime(이용시간)·restdate(쉬는날)
        ▼
상세 화면
```

### locationBasedList — 주요 요청/응답 필드

요청(필수 굵게): `serviceKey`, `MobileOS`, `MobileApp`, `langDivCd=KOR`, **`mapX`(경도)**, **`mapY`(위도)**, **`radius`(m, ≤20000)**, `arrange=E`(거리순), `contentTypeId`(선택), `wellnessThemaCd`(선택)

응답 주요 필드:
| 필드 | 의미 |
|------|------|
| `contentId` | 콘텐츠 ID (상세 조회 키) |
| `contentTypeId` | 관광타입 |
| `title` | 이름 |
| `baseAddr` / `detailAddr` | 주소 |
| `mapX` / `mapY` | 경도 / 위도 (WGS84) |
| `dist` | 거리(m) — 거리순 정렬 시 |
| `thumbImage` / `orgImage` | 썸네일 / 원본 이미지 |
| `wellnessThemaCd` | 웰니스 테마 |
| `tel` | 전화번호 |

### detailIntro(관광지 typeId=12) 유용 필드
`parking`(주차시설), `usetime`(이용시간), `restdate`(쉬는날), `infocenter`(문의), `usefee` 등

---

## 포포런 기능 제안 — "러닝 후 회복 스팟"

- **위치**: 코스 종료 지점(또는 현재 위치) 좌표 기준
- **조회**: `locationBasedList`로 반경 내 온천/스파/찜질방(EX0501/0502/0503/0507) 거리순
- **표시**: 지도 핀 + 카드(이름·거리·썸네일·테마) → 탭하면 `detailCommon`+`detailIntro`로 상세(개요·주차·이용시간)
- **데이터 처리 방식**: DEV_PLAN 원칙상 **한국관광공사 OpenAPI = 실시간 호출(+단기 캐시)**. DB 적재 아님. "데이터 활용"을 심사에 보여주는 데도 유리.

---

## ⚠️ 검증/주의 (활용신청 승인 후)

1. **데이터량 미지수** — 온천/스파는 맛집·화장실보다 수가 적다. 갈맷길 반경 5~8km 내 실제 몇 건인지 실호출 확인 필요. 적으면 반경 확대 또는 부산 전역(`areaBasedList`)로 폴백.
2. **좌표 축 주의** — `mapX`=경도, `mapY`=위도. `CourseTrack`은 `{lat, lng}`이므로 호출 시 `mapX=lng`, `mapY=lat`로 매핑.
3. **실시간 호출 안정성** — 외부 API라 타임아웃·에러핸들링·폴백 필수(코스/주차장 클라이언트와 동일 패턴). 실패 시 `EXTERNAL_API_ERROR`(503).
4. **쿼터** — 오퍼레이션별 1,000건/일(개발키). 상세 화면에서 detailCommon/Intro를 매번 호출하면 소모가 빠르니, 목록은 locationBasedList 1회 + 상세는 탭 시점에만 호출. 운영 전 운영키 전환.
5. **저작권** — 이미지 `cpyrhtDivCd`(Type1 출처표시 / Type3 출처표시+변경금지) 표기 준수.

---

## 다음 단계
1. [x] 활용신청 **승인 확인** (자동승인 ~10분)
2. [x] 갈맷길 인근 좌표로 `locationBasedList` 실호출 → 데이터량·테마 분포 확인
3. [x] "러닝 후 회복 스팟" 기능 구현 — `wellness` 도메인 실시간 호출 (`GET /wellness/courses/{sectionId}`, `GET /wellness/{contentId}`)

> 구현 시 코스 **종료 지점** 기준 전체 테마 반환(프론트 필터)으로 확정. 반경 내 없으면 부산 전역 폴백.
