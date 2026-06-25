# 주차장 API 조사 (Parking API Research)

> 갈맷길 주변 주차장 기능을 위해 어떤 공공데이터 주차장 API를 쓸지 비교·결정하기 위한 조사 문서.
> 후보 API를 직접 호출해 응답을 확인하고, 우리 용도(**지도 위 주차장 표시 + 갈맷길 구간 매핑 + 실시간 빈자리**)에 맞는지 평가한다.
>
> ⚠️ 호출 시 `serviceKey`는 코드/문서에 노출 금지. 아래 예시의 `${SERVICE_KEY}`는 data.go.kr 발급 인증키(`application-local.yml`의 `galmaetgil.service-key`)로 치환해서 사용.

---

## 우리 용도에 필요한 데이터 (평가 기준)

| 항목 | 필요 이유 |
|------|-----------|
| 좌표 (lat/lng) | 지도에 마커 표시 (필수) |
| 주소 | 상세 표시·검색 |
| 갈맷길 코스/구간 매핑 | `sectionId`(예: `2-2`)별 필터 (화장실과 동일 UX) |
| 이름 | 표시 |
| 실시간 빈자리 / 총 면수 | 혼잡도 표시 (있으면 가점, 공모전 임팩트) |
| 요금·운영시간 | 상세 정보 (선택) |

---

## 후보 1 — 부산 실시간 주차정보 (B552587 ParkingInfoService_v2)

- **출처:** data.go.kr, 서비스 ID `B552587`
- **Base URL:** `http://apis.data.go.kr/B552587/ParkingInfoService_v2`
- **공식 문서:** 없음 (직접 호출해 응답 구조 확인 — 2026-06-24)
- **인증:** data.go.kr 통합 인증키 (기존 갈맷길 키로 활용신청 없이 200 응답 확인됨)
- **응답 포맷:** **XML만** 지원. `_type=json` / `resultType=json` 모두 무시됨.
- **전체 건수:** `totalCount=47` (전부 부산 공영주차장. 반송·삼락·장산역 등 — 갈맷길과 무관한 곳 다수 포함)

### 공통 파라미터

| 파라미터 | 필수 | 설명 |
|----------|------|------|
| `serviceKey` | ✅ | 공공데이터포털 인증키 |
| `pageNo` | ✅ | 페이지 번호 |
| `numOfRows` | ✅ | 페이지당 결과 수 |

### 엔드포인트 1) `getParkingList_v2` — 주차장 정보(정적)

```
GET http://apis.data.go.kr/B552587/ParkingInfoService_v2/getParkingList_v2
    ?serviceKey=${SERVICE_KEY}&pageNo=1&numOfRows=5
```

**응답 (실호출 샘플)**
```xml
<response>
  <header><resultCode>00</resultCode><resultMsg>NORMAL SERVICE.</resultMsg></header>
  <body>
    <items>
      <item>
        <parkgcd>A01</parkgcd>          <!-- 주차장 코드 (키) -->
        <parknm>반송1, 3동 공영</parknm>  <!-- 주차장 이름 -->
      </item>
      <item>
        <parkgcd>A02</parkgcd>
        <parknm>삼락재첩거리</parknm>
      </item>
    </items>
    <numOfRows>5</numOfRows><pageNo>1</pageNo><totalCount>47</totalCount>
  </body>
</response>
```

**제공 필드:** `parkgcd`(코드), `parknm`(이름) — **딱 2개.**

### 엔드포인트 2) `getParkingInfoList_v2` — 실시간 현황

```
GET http://apis.data.go.kr/B552587/ParkingInfoService_v2/getParkingInfoList_v2
    ?serviceKey=${SERVICE_KEY}&pageNo=1&numOfRows=5
```

**응답 (실호출 샘플)**
```xml
<item>
  <parkgcd>A01</parkgcd>                                <!-- 주차장 코드 -->
  <parknm>반송1, 3동 공영</parknm>                        <!-- 이름 -->
  <maxcnt>152</maxcnt>                                   <!-- 총 주차면 수 -->
  <parkingcnt>122</parkingcnt>                           <!-- 현재 주차된 대수 -->
  <curravacnt>30</curravacnt>                            <!-- 현재 빈자리 수 -->
  <lastupdatetime>2026-06-24 10:15:00</lastupdatetime>  <!-- 갱신 시각 -->
</item>
```

**제공 필드:** `parkgcd`, `parknm`, `maxcnt`(총면수), `parkingcnt`(주차중), `curravacnt`(빈자리), `lastupdatetime`.

### 평가

| 항목 | 제공 |
|------|------|
| 좌표 (lat/lng) | ❌ 없음 |
| 주소 | ❌ 없음 |
| 갈맷길 코스/구간 | ❌ 없음 |
| 이름 | ✅ |
| 실시간 빈자리 / 총면수 | ✅ |
| 요금·운영시간 | ❌ 없음 |
| 응답 포맷 | XML만 |

**결론:** 두 엔드포인트를 합쳐도 **위치 정보가 전혀 없음.** 단독으로는 지도 표시·구간 필터 불가.
→ 성격상 화장실 같은 "정적 POI(DB 저장)"가 아니라 **"동적 데이터(실시간 호출)"**. 좌표를 가진 별도 데이터셋과 `parknm`으로 매칭해야만 지도에 활용 가능하나, 이름 표기가 데이터셋마다 달라 매칭이 깨지기 쉬움.

---

## 후보 2 — 부산광역시 공영주차장 정보 서비스 (6260000 BusanPblcPrkngInfoService)

- **출처:** data.go.kr, 서비스 ID `6260000` (갈맷길 편의시설과 동일 기관)
- **API명:** `BusanPblcPrkngInfoService` / 부산광역시 공영주차장 정보 서비스
- **Base URL:** `http://apis.data.go.kr/6260000/BusanPblcPrkngInfoService`
- **엔드포인트:** `getPblcPrkngInfo` (조회 1종)
- **공식 문서:** 있음 (활용가이드 제공)
- **응답 포맷:** XML / **JSON 둘 다 지원** (`resultType=json`)
- **전체 건수:** `totalCount=565` (부산 전역 공영주차장)
- **갱신주기:** 5분
- **제약:** 4,000 byte/건, 30 tps

### ✅ 라이브 호출 상태: 정상 (활용신청 승인됨) — 2026-06-24 실측

전체 615건을 받아 분석한 결과:

| 항목 | 결과 |
|------|------|
| 응답 | 정상 (JSON, 200) |
| 전체 건수 | **615건** (가이드 565 → 증가) |
| **좌표 형식** | **WGS84 위경도** (`xCdnt`=위도 35.x, `yCdnt`=경도 129.x). **변환 불필요.** 가이드 XML 예시의 투영좌표(209875.99)는 구버전 데이터였음 |
| **좌표 보유** | **294건만 좌표 있음.** 318건(약 52%)은 `xCdnt`/`yCdnt`가 `-`(빈값) → 지도 표시 불가, 적재 제외 대상 |
| **`currava`(실시간 면수)** | **615건 중 4건만 값 있음** → 사실상 빈 필드. **실시간 빈자리 표시 불가** |
| 유형 분포 | 노상 216 / 노외 399 |

### 요청 파라미터

| 파라미터 | 필수 | 설명 |
|----------|------|------|
| `serviceKey` | ✅ | 인증키 (URL Encode) |
| `numOfRows` | ✅ | 페이지당 결과 수 |
| `pageNo` | ✅ | 페이지 번호 |
| `resultType` | ⬜ | `json` 입력 시 JSON 응답 |

### 응답 필드 (주요)

| 필드 | 의미 |
|------|------|
| `pkNam` | 주차장명 |
| `guNm` | 관리기관명 |
| `mgntNum` | 주차장관리번호 (키로 사용 가능) |
| `jibunAddr` / `doroAddr` | 지번 / 도로명 주소 |
| `pkFm` | 주차장유형 (노상/노외) |
| `pkGubun` | 주차장구분 (공영) |
| `pkCnt` | 주차구획수 |
| `svcSrtTe`/`svcEndTe` 등 | 평일/토/공휴일 운영시간 |
| `tenMin`/`ftDay`/`ftMon` | 기본요금/1일권/월정기 |
| `feeInfo`/`payMtd` | 요금정보/결제방법 |
| `currava` | 실시간주차면수 (샘플엔 `-` 많음) |
| `xCdnt` / `yCdnt` | 위도 / 경도 (⚠️ 형식 모순, 아래 참조) |
| `fnlDt` | 데이터기준일자 |

### 응답 샘플 (실호출, JSON)

```jsonc
{
  "pkNam": "감천2동천마산산복도로",
  "guNm": "부산광역시 사하구청",
  "jibunAddr": "사하구 감천2동 13-1114",
  "doroAddr": "-",
  "pkFm": "노상", "pkGubun": "공영", "pkCnt": "77",   // 주차구획 77면
  "xCdnt": "35.093", "yCdnt": "129.011",              // lat, lng (WGS84)
  "ftMon": "0", "currava": "-"                         // 실시간 면수 없음
}
```

### 평가

| 항목 | 제공 |
|------|------|
| 좌표 (lat/lng) | ✅ WGS84 (`xCdnt`=위도, `yCdnt`=경도). 단 **294/615만 보유**, 나머지 `-` |
| 주소 | ✅ 지번 (`jibunAddr`). 도로명(`doroAddr`)은 `-` 많음 |
| 갈맷길 코스/구간 | ❌ 없음 (좌표로 매칭 필요) |
| 이름 | ✅ |
| 실시간 빈자리 | ❌ `currava` 거의 빈값(4/615) → 실질 사용 불가. 총면수 `pkCnt`만 사용 |
| 요금·운영시간 | ✅ 상세 (`tenMin`/`ftDay`/`ftMon`/`svc*Te`) |
| 응답 포맷 | XML / JSON |

**결론:** 좌표·주소·요금·운영시간 제공 → 화장실과 같은 **DB 저장(정적 POI) 패턴 적용 가능.** 1순위 후보 확정.

**구현 시 반영할 점 (실측으로 확정됨):**
1. **좌표 변환 불필요** — WGS84 위경도 그대로. `lat=xCdnt`, `lng=yCdnt`로 매핑.
2. **좌표 없는 318건 적재 제외** — 지도 앱이므로 좌표 `-`인 레코드는 저장하지 않음. 실사용 ~294건.
3. **실시간 빈자리 미사용** — `currava`가 비어 1차 구현에서 제외. 총 구획수 `pkCnt`만 표시.
4. **갈맷길 구간 매핑 부재** — `sectionId`가 안 옴. 좌표 기준으로 **갈맷길 코스 트랙(DB의 `CourseTrack`)과 최근접 매칭**해 구간 부여 또는 거리 필터링 필요. (294건 중 갈맷길 인근만 추리면 더 줄어듦)

---

## 후보 비교 요약

| 후보 | 좌표 | 주소 | 갈맷길 구간 | 실시간 빈자리 | 포맷 | 건수 | 비고 |
|------|:----:|:----:|:----------:|:------------:|:----:|:----:|------|
| 1. B552587 ParkingInfoService_v2 | ❌ | ❌ | ❌ | ✅ | XML | 47 | 실시간 현황 전용, 위치 없음 |
| 2. 6260000 BusanPblcPrkngInfoService | ✅ (294/615) | ✅ | ❌ | ❌ | XML/JSON | 615 | **채택.** WGS84 좌표·주소·요금 제공. 좌표 없는 318건 제외, 실시간(`currava`) 빈값 |

> **결정:** **후보 2 채택.** 좌표(WGS84)·주소·요금으로 위치 정보를 확보해 DB 저장(화장실 패턴).
> - 좌표 변환 불필요. 좌표 없는 318건은 적재 제외(실사용 ~294건).
> - 갈맷길 구간은 좌표 기준 `CourseTrack` 최근접 매칭으로 부여.
> - **실시간 빈자리는 1차 구현 제외** — 후보 2의 `currava`가 비어있고(4/615), 후보 1과는 공통키가 없어 이름 매칭뿐이라 신뢰도 낮음. 추후 필요 시 별도 검토.
