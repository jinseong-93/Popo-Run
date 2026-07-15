# 맛집(음식점) API 조사 (Restaurant / KorService2)

> 한국관광공사 **국문 관광정보 서비스**(`KorService2`)의 음식점(`contentTypeId=39`)을 포포런에 어떻게 쓸지 분석한 문서.
> "갈맷길 러닝 후 관광공사 인증 맛집 정보 제공" (제안서 2p 인프라 가이드) 컨셉으로 활용.
>
> ⚠️ `serviceKey`는 코드/문서에 노출 금지. 기존 `galmaetgil.service-key`(웰니스와 동일 data.go.kr 계정 키) 재사용.

---

## 왜 이 API인가 (포포런 관점)

### 1. 공모전 필수 규정 — 두 번째 KTO OpenAPI
웰니스(`WellnessTursmService`)에 이어 **한국관광공사 OpenAPI 활용 사례를 하나 더 추가**. "필수 활용" 요건을 강화하는 동시에 제안서 3p "데이터 활용 방안"에 명시된 KTO 데이터 축을 늘림.

### 2. 왜 `KorService2`이고 `TarRlteTarService1`(관광지별 연관관광지)이 아닌가
- `TarRlteTarService1`은 **좌표기반 조회가 없음** — 시군구 단위 또는 관광지 **이름** 키워드 검색만 지원. 갈맷길 구간 좌표와 바로 연결할 방법이 없어 부적합.
- 갱신주기도 **월 1회**로 낮음(KorService2는 일 1회).
- `KorService2`의 `locationBasedList2`는 **좌표+반경+거리순 정렬**을 지원해 웰니스와 완전히 동일한 패턴으로 구현 가능 → `WellnessService`/`WellnessApiClient` 구조를 그대로 재사용.

---

## 서비스 개요

| 항목 | 내용 |
|------|------|
| 서비스 ID | `KorService2` (한국관광공사 B551011) |
| Base URL | `http://apis.data.go.kr/B551011/KorService2` |
| 인증 | data.go.kr ServiceKey (기존 `galmaetgil.service-key` 재사용) |
| 응답 포맷 | XML(기본) / JSON(`_type=json`) |
| 좌표계 | WGS84. **`mapx`=경도(lng), `mapy`=위도(lat)** — 웰니스(`mapX`/`mapY`)와 대소문자만 다르고 축은 동일 |
| 데이터 갱신주기 | 일 1회 |
| 필수 공통 파라미터 | `MobileOS`(ETC), `MobileApp`(앱명, 통계용 필수) — 웰니스와 달리 `langDivCd` 없음 |
| 콘텐츠 타입 | 음식점 = `contentTypeId=39` (관광지 12·문화시설 14·행사 15·여행코스 25·레포츠 28·숙박 32·쇼핑 38도 같은 서비스로 조회 가능) |

### 활용신청 상태 — 2026-07-03
- **신청 진행 중** (사용자가 data.go.kr에서 신청). 승인되면 이 문서 갱신.

---

## 사용할 오퍼레이션

| 오퍼레이션 | 기능 | 포포런 사용 |
|-----------|------|------------|
| **`locationBasedList2`** | 위치기반 목록 (좌표+반경+거리순, `arrange=E`) | **★ 핵심 — 코스 인근 맛집** |
| **`detailCommon2`** | 공통정보 (개요·주소·좌표·이미지) | **★ 상세 화면** |
| **`detailIntro2`** | 소개정보 (음식점 전용 필드 — 아래) | **★ 상세 화면 실용정보** |

`areaBasedList2`(지역기반), `searchKeyword2`(키워드검색)는 웰니스의 `areaBasedList`처럼 반경 내 결과가 없을 때 부산 전역 폴백용 보조 후보(필요 시 검토).

### `locationBasedList2` 요청 (필수 굵게)

`serviceKey`, `MobileOS`, `MobileApp`, **`mapX`(경도)**, **`mapY`(위도)**, **`radius`(m, ≤20000)**, `arrange=E`(거리순), `contentTypeId=39`

### 음식점 소개정보(`detailIntro2`, contentTypeId=39) 필드

| 필드 | 의미 |
|------|------|
| `firstmenu` | 대표메뉴 |
| `treatmenu` | 취급메뉴 |
| `opentimefood` | 영업시간 |
| `restdatefood` | 쉬는날 |
| `parkingfood` | 주차시설 |
| `reservationfood` | 예약안내 |
| `seat` | 좌석수 |
| `smoking` | 금연/흡연 여부 |
| `packing` | 포장 가능여부 |
| `kidsfacility` | 어린이 놀이방 여부 |
| `chkcreditcardfood` | 신용카드 가능여부 |
| `discountinfofood` | 할인정보 |
| `infocenterfood` | 문의/안내 |
| `scalefood` | 규모 |
| `lcnsno` | 인허가번호 |

---

## 설계 — 웰니스와 동일 패턴 (✅ 구현 완료)

```
갈맷길 구간(sectionId) 출발+종료 지점 좌표  ← DB CourseTrack에서 추출
        │  locationBasedList2 (출발/종료 각각 호출 후 contentId로 병합·중복제거)
        │   mapX=경도, mapY=위도, radius=2000(기본값), arrange=E, contentTypeId=39
        ▼
근처 맛집 목록 (title, addr1, mapx/mapy, firstimage, 거리는 출발/종료 중 가까운 쪽으로 자체 계산)
        │  detailCommon2(contentId)  → 개요·이미지
        │  detailIntro2(contentId, 39) → 대표메뉴·영업시간·주차·쉬는날 등
        ▼
상세 화면
```

- **기준점**: 구간 **출발/종료 지점 양쪽** — 러너가 어느 방향으로 뛰든 커버 (웰니스도 같은 이유로 2026-07-03 동일하게 변경됨, `docs/DEV_LOG.md` 참고). 처음 안(종료 지점 하나)에서 설계 변경됨.
- **반경**: 기본값 `2000m` — 실제 갈맷길 2-2구간 실호출로 검증 완료(24건, 306m~1959m). 프론트와 협의된 기본값도 2km로 확정.
- **폴백 없음**: 반경 내 결과가 없으면 **빈 배열**을 그대로 반환한다(부산 전역 폴백 로직 제거, 2026-07-03). 코스 상세화면에서 지도 핀으로 보여주는 용도라, 반경 밖의 먼 결과를 "이 코스 근처"인 것처럼 보여주는 게 오히려 UX상 부적합하다고 판단.
- **엔드포인트**: `GET /restaurants/courses/{sectionId}?radius=2000`, `GET /restaurants/{contentId}` (웰니스와 동일 형태)
- **패키지**: `restaurant/` 도메인 신규 (facility/wellness와 동급). 명소(12)·혼잡도 등 나머지 "관광 API" 항목(DEV_PLAN Phase5-4)은 **지금 함께 설계하지 않음** — contentTypeId별로 소개정보 필드가 달라 무리하게 공용화하면 과설계이므로, 필요해지면 그때 별도 도메인으로 판단.
- **코드 구조**: `WellnessService`/`WellnessApiClient`와 거의 동일(병합·중복제거·하버사인 거리 로직 중복) — 두 도메인 모두 완성된 지금, 공통 로직(코스 출발/종료 추출, haversine, contentId 병합)을 공용 유틸로 뽑아낼 여지가 있음. 지금은 손대지 않았고, 세 번째 유사 도메인이 생기면 추출 검토.

---

## ⚠️ 검증/주의 (활용신청 승인 후)

1. ~~**반경 내 데이터량 확인**~~ — ✅ 검증 완료. 2000m에서 2-2구간 24건(306m~1959m), 적당한 수량.
2. **좌표 축** — `mapx`=경도, `mapy`=위도 (소문자 필드명). `CourseTrack`은 `{lat, lng}`이므로 호출 시 `mapX=lng`, `mapY=lat`.
3. **`MobileApp` 필수** — 없으면 오류 응답.
4. **쿼터** — 오퍼레이션별 1,000건/일(개발키). 상세는 탭 시점에만 호출(목록에서 매번 호출 금지).
5. **저작권** — 이미지 `cpyrhtDivCd`(Type1 출처표시 / Type3 출처표시+변경금지) 표기 준수.

---

## 다음 단계
1. [x] 활용신청 승인 확인 — 로컬 실호출로 확인 완료
2. [x] 갈맷길 인근 좌표로 `locationBasedList2` 실호출 → 2000m에서 24건, 반경 적절함 확인
3. [x] `restaurant` 도메인 구현 완료 — `RestaurantApiClient`/`RestaurantService`/`RestaurantController`, contentTypeId=39 고정, 웰니스와 동일한 출발/종료 양쪽 기준, 부산 전역 폴백 없음 (`GET /restaurants/courses/{sectionId}`, `GET /restaurants/{contentId}`). API 명세는 `docs/API_SPEC.md`(맛집) 참고. 운영 배포 완료.
