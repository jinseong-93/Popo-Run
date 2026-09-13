# 외부 API 호출 정리

> 우리 서버가 **밖으로 호출하는** 외부 API 전체 목록. 어디를, 왜, 언제 부르는지와 실패하면 어떻게 되는지를 정리한다.
> 기준: 2026-09-13 `develop` 코드. 새 외부 API를 붙이거나 호출 시점이 바뀌면 이 문서도 같이 갱신한다.

---

## 한눈에 보기

| # | 제공처 | API | 목적 | 호출 시점 | 방식 | 코드 |
|---|--------|-----|------|-----------|------|------|
| 1 | 부산광역시 (data.go.kr) | 갈맷길 코스 정보 | 코스 목록·상세 | 매일 05:00 배치 | DB 적재 | `course/service/GalmaetgilApiClient` |
| 2 | 부산광역시 (data.go.kr) | 갈맷길 편의시설(화장실) | 구간별 화장실 | 매일 05:00 배치 | DB 적재 | `facility/service/RestroomApiClient` |
| 3 | 부산광역시 (data.go.kr) | 공영주차장 정보 | 구간 인근 주차장 | 매일 05:00 배치 | DB 적재 | `facility/service/ParkingApiClient` |
| 4 | 국립중앙의료원 (data.go.kr) | 전국 약국정보 | 구간 인근 약국 | 매일 05:00 배치 | DB 적재 | `pharmacy/service/PharmacyApiClient` |
| 5 | 행정안전부 (data.go.kr) | 생활_목욕장업 | 구간 인근 목욕탕·찜질방 | 매일 05:00 배치 | DB 적재 | `bath/service/BathApiClient` |
| 6 | 기상청 (data.go.kr) | 단기예보 (초단기실황·초단기예보) | 구간 출발점 현재 날씨 | 매시 20분 배치 | DB 적재 | `weather/service/KmaApiClient` |
| 7 | 한국환경공단 에어코리아 (data.go.kr) | 측정소정보 · 대기오염정보 | 구간 출발점 미세먼지 | 매시 20분 배치 | DB 적재 | `weather/service/AirKoreaApiClient` |
| 8 | 한국관광공사 (data.go.kr) | 웰니스 관광정보 | 구간 인근 웰니스 스팟 | **앱 요청마다** | 실시간 | `wellness/service/WellnessApiClient` |
| 9 | 한국관광공사 (data.go.kr) | 국문 관광정보 KorService2 (음식점) | 구간 인근 맛집 | **앱 요청마다** | 실시간 | `restaurant/service/RestaurantApiClient` |
| 10 | 한국관광공사 (data.go.kr) | 국문 관광정보 KorService2 (관광지) | 구간 인근 관광지 | **앱 요청마다** | 실시간 | `attraction/service/AttractionApiClient` |
| 11 | 카카오 | 사용자 정보 · 연결 끊기 | 로그인 검증 · 탈퇴 | 로그인·탈퇴 요청 시 | 실시간 | `auth/service/KakaoApiClient` |
| 12 | 카카오 | OAuth 토큰 교환 | 웹 로그인(백오피스·탈퇴 페이지) | 웹 로그인 시 | 실시간 | `auth/service/KakaoOAuthClient` |
| 13 | 카카오 | Kakao Push 발송 | 이벤트 푸시 알림 | 이벤트 등록 시 (비동기) | 실시간 | `notification/push/KakaoPushClient` |
| 14 | AWS | S3 (`runimages`) | 프로필·공지 이미지 저장/삭제 | 이미지 업로드·탈퇴 시 | 실시간 | `common/s3/ImageS3Uploader` |
| 15 | AWS | S3 (`poporun-db-backup`) | DB 백업 업로드 | 매일 04:00 root 크론 | 스크립트 | `scripts/db-backup.sh` |

**방식 구분 이유** (`DEV_PLAN.md` Phase 5 데이터 소스 원칙)
- **한국관광공사 API는 실시간 호출.** 공모전 필수 요건("한국관광공사 OpenAPI 활용")을 심사에서 분명히 보여주기 위해 DB에 저장하지 않는다.
- **그 외 공공데이터는 DB에 적재한 뒤 서빙.** 앱 요청마다 외부를 부르지 않으므로 외부 장애나 쿼터가 앱 응답에 직접 영향을 주지 않는다.

---

## 공통 사항

### 인증키
| 대상 | 설정 키 | 비고 |
|------|---------|------|
| 공공데이터 1~10 전부 | `galmaetgil.service-key` | **공공데이터포털 키 하나를 모든 API가 재사용한다.** 이미 URL 인코딩된 값이라 `URI.create`로 이중 인코딩을 막는다 |
| 카카오 사용자 정보 | 없음 (앱이 준 카카오 액세스 토큰) | `Authorization: Bearer {토큰}` |
| 카카오 연결 끊기 · 푸시 | `kakao.admin-key` | `Authorization: KakaoAK {어드민 키}`. 비어 있으면 호출을 건너뛴다 |
| 카카오 OAuth | `kakao.rest-api-key`, `kakao.client-secret`, `kakao.redirect-uri`, `kakao.withdraw-redirect-uri` | 비어 있으면 웹 로그인만 503 |
| S3 | 환경변수 `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` | 운영은 `/etc/popo-run.env` (`DEPLOY_GUIDE.md` 10단계) |

- Base URL은 커밋되는 `application.yml`에 있고, **갈맷길(`galmaetgil.base-url`)만 gitignore된 `application-{profile}.yml`에 있다.**
- 키 목록은 `application-prod.yml.example` 참고.

### 타임아웃 · 실패 처리
- 모든 HTTP 클라이언트는 `RestClient` + `SimpleClientHttpRequestFactory`를 쓰고, **연결 3초 / 읽기 5~20초** 타임아웃을 둔다(API별 값은 아래 상세 참고).
- 타임아웃, 4xx/5xx, 파싱 실패, `resultCode` 비정상 응답은 `BusinessException(EXTERNAL_API_ERROR)`로 바꾼다. 앱에는 **503 "외부 데이터를 불러올 수 없습니다"**로 내려간다.
- 재시도나 캐시는 **없다.**
- serviceKey가 URL에 들어가므로 **요청 URL은 로그에 남기지 않는다.**

### 배치 스케줄 (KST)

```
04:00  DB 백업 → S3                         (root 크론, scripts/db-backup.sh)
04:30  탈퇴 이력 정리                        (외부 호출 없음)
04:40  api_call_log 30일 경과분 삭제         (외부 호출 없음)
05:00  공공데이터 일일 갱신                   PublicDataBatch.refreshDaily
         코스 → 화장실 → 주차장 → 약국 → 목욕장 → (스탬프 동기화, 외부 호출 없음)
매시 20분  날씨·미세먼지 갱신                   WeatherBatch.refreshHourly
         (기상청 실황이 매시 10분 이후, 미세먼지가 매시 발표되므로 그 뒤)
앱 기동 시  테이블이 비어 있는 데이터만 즉시 1회 적재 (PublicDataBatch·WeatherBatch의 ApplicationRunner)
```

- 배치는 데이터셋마다 `refreshQuietly`로 감싸, **한 API가 실패해도 다른 데이터셋이나 앱 기동은 막지 않는다.**
- 모든 갱신은 **받은 결과가 비어 있으면 기존 DB 데이터를 그대로 둔다.** 외부가 빈 응답을 줘도 테이블이 비워지지 않는다.

---

## 1. 공공데이터 — DB 적재 (일일 배치)

### 1-1. 갈맷길 코스 정보
| 항목 | 값 |
|------|-----|
| 호출 | `GET {galmaetgil.base-url}/getGalmaetGilInfo` (`https://apis.data.go.kr/6260000/BusanGalmaetGilService`) |
| 파라미터 | `numOfRows=100`, `pageNo=1`, `resultType=json` |
| 목적 | 갈맷길 구간(23개) 이름·거리·난이도 등 → `course` 테이블 |
| 호출 시점 | 매일 05:00 · 기동 시 `course`가 비어 있으면 |
| 호출 수 | 1회/일 |
| 타임아웃 | 3s / 5s |
| 사용처 | `GET /courses`, `GET /courses/{sectionId}`, 즐겨찾기, 스탬프 동기화 |
| 비고 | 테스트 코스(`T-*`)는 API 응답에 없어서, 갱신할 때 `T-%`를 제외하고 지운다. 경로 좌표는 API가 아니라 `resources/gpx/*.gpx`에서 읽는다 |

### 1-2. 갈맷길 편의시설 (화장실)
| 항목 | 값 |
|------|-----|
| 호출 | `GET http://apis.data.go.kr/6260000/fbusangmgadvantigeinfo/getgmgrestroominfo` |
| 파라미터 | `ServiceKey`(대문자 S), `numOfRows=500`, `pageNo=1`, `resultType=json` |
| 목적 | 갈맷길 화장실 약 197건 → `restroom` (구간 정보는 원본이 제공) |
| 호출 시점 | 매일 05:00 · 기동 시 비어 있으면 |
| 호출 수 | 1회/일 |
| 타임아웃 | 3s / 5s |
| 사용처 | `GET /facilities/restrooms`, `GET /facilities/courses/{sectionId}` |

### 1-3. 부산 공영주차장
| 항목 | 값 |
|------|-----|
| 호출 | `GET http://apis.data.go.kr/6260000/BusanPblcPrkngInfoService/getPblcPrkngInfo` |
| 파라미터 | `numOfRows=1000`, `pageNo=1`, `resultType=json` |
| 목적 | 부산 공영주차장 약 615건 → `parking`. 구간 출발/도착점 2km 이내 구간을 매칭해 저장 |
| 호출 시점 | 매일 05:00 · 기동 시 비어 있으면 |
| 호출 수 | 1회/일 |
| 타임아웃 | 3s / 8s |
| 사용처 | `GET /facilities/courses/{sectionId}` |

### 1-4. 전국 약국정보 (국립중앙의료원)
| 항목 | 값 |
|------|-----|
| 호출 | `GET https://apis.data.go.kr/B552657/ErmctInsttInfoInqireService/getParmacyListInfoInqire` |
| 파라미터 | `Q0=부산광역시`, `numOfRows=3000`, `pageNo=1`, `_type=json` |
| 목적 | 부산 약국 약 1,700건(요일별 영업시간 포함) → `pharmacy` |
| 호출 시점 | 매일 05:00 · 기동 시 비어 있으면 |
| 호출 수 | 1회/일 |
| 타임아웃 | 3s / **20s** (응답이 커서) |
| 사용처 | `GET /pharmacies/courses/{sectionId}` |
| 비고 | `totalCount`가 받은 건수보다 크면 "응답이 잘림" 경고 로그를 남긴다 |

### 1-5. 생활_목욕장업 (행정안전부)
| 항목 | 값 |
|------|-----|
| 호출 | `GET https://apis.data.go.kr/1741000/public_baths/info` |
| 파라미터 | `cond[ROAD_NM_ADDR::LIKE]=부산`, `cond[SALS_STTS_CD::EQ]=01`(영업중), `numOfRows=100`, `returnType=JSON` |
| 목적 | 부산에서 영업 중인 목욕탕·찜질방 약 650건 → `bath`. 좌표를 EPSG:5174에서 WGS84로 변환(`TmConverter`)해 저장 |
| 호출 시점 | 매일 05:00 · 기동 시 비어 있으면 |
| 호출 수 | **페이지 순회 약 7회/일** (페이지당 100건이 API 상한, 최대 30페이지) |
| 타임아웃 | 3s / 10s |
| 사용처 | `GET /baths/courses/{sectionId}` |

---

## 2. 공공데이터 — DB 적재 (시간당 배치)

### 2-1. 기상청 단기예보
| 항목 | 값 |
|------|-----|
| 호출 ① | `GET http://apis.data.go.kr/1360000/VilageFcstInfoService_2.0/getUltraSrtNcst` — 초단기**실황** (기온·강수형태·습도·풍속·풍향·1시간 강수량) |
| 호출 ② | `GET .../getUltraSrtFcst` — 초단기**예보**. 실황에 없는 하늘상태(`SKY`)만 가져온다 |
| 파라미터 | `base_date`, `base_time`(①은 매시 15분 전이면 이전 정시, ②는 매시 50분 전이면 이전 시각 30분), `nx`, `ny`, `dataType=JSON` |
| 목적 | 구간 **출발점 격자**의 현재 날씨 → `weather_forecast` |
| 호출 시점 | 매시 20분 · 기동 시 비어 있으면 |
| 호출 수 | **(구간 출발점의 고유 격자 수) × 2회/시간**. 격자는 `course_track` 전체(테스트 코스 포함)에서 뽑는다 |
| 타임아웃 | 3s / 10s |
| 사용처 | `GET /weather/courses/{sectionId}` |
| 실패 처리 | 격자 하나가 실패하면 그 격자만 건너뛴다. ②(SKY)만 실패하면 실황 값만 저장한다 |

### 2-2. 에어코리아
| 항목 | 값 |
|------|-----|
| 호출 ① | `GET http://apis.data.go.kr/B552584/MsrstnInfoInqireSvc/getMsrstnList` — `addr=부산`, `ver=1.1` → 측정소 좌표(`dmX`=경도, `dmY`=위도) |
| 호출 ② | `GET http://apis.data.go.kr/B552584/ArpltnInforInqireSvc/getCtprvnRltmMesureDnsty` — `sidoName=부산`, `ver=1.3` → 부산 전체 측정소 실시간 농도 |
| 목적 | ①과 ②를 측정소명으로 합쳐 `air_station`에 저장. 조회할 때 출발점에서 가장 가까운 측정소를 고른다(하버사인) |
| 호출 시점 | 매시 20분 · 기동 시 비어 있으면 |
| 호출 수 | 2회/시간 |
| 타임아웃 | 3s / 5s |
| 사용처 | `GET /weather/courses/{sectionId}` |
| 비고 | 부산만 적재하므로 부산 밖 좌표에서는 틀린 측정소가 잡힌다(의도된 동작). 다른 클라이언트와 달리 `resultCode`를 검사하지 않는다 |

---

## 3. 한국관광공사 — 실시간 호출

> **캐시가 없다.** 앱이 아래 우리 API를 부를 때마다 그대로 외부 호출이 나가서 **공공데이터포털 일일 쿼터를 앱 트래픽만큼 쓴다.**
> 세 클라이언트 모두 `MobileOS=ETC`, `MobileApp=PopoRun`, `_type=json`을 공통으로 보낸다. 결과가 0건이면 `items`가 빈 문자열(`""`)로 와서, `ACCEPT_EMPTY_STRING_AS_NULL_OBJECT`를 켠 전용 ObjectMapper를 쓴다.

### 3-1. 웰니스 관광정보 (`http://apis.data.go.kr/B551011/WellnessTursmService`)
| 우리 API | 외부 호출 | 호출 수/요청 |
|----------|-----------|--------------|
| `GET /wellness/courses/{sectionId}?radius=2000` | `locationBasedList` (`arrange=E` 거리순, `mapX`=경도, `mapY`=위도, `radius`) — **출발점 1회 + 도착점 1회**, `contentId` 기준 중복 제거 | **2** |
| `GET /wellness/{contentId}` | `detailCommon` (개요·연락처·주소·이미지) → `contentTypeId`가 있으면 `detailIntro` (주차·이용시간·쉬는날) | 1~2 |

- 목적: 러닝 전후 들를 수 있는 웰니스 스팟 안내
- 타임아웃: 3s / 5s

### 3-2. 국문 관광정보 KorService2 — 음식점 (`http://apis.data.go.kr/B551011/KorService2`, `contentTypeId=39`)
| 우리 API | 외부 호출 | 호출 수/요청 |
|----------|-----------|--------------|
| `GET /restaurants/courses/{sectionId}?radius=2000` | `locationBasedList2` — **출발점 1회 + 도착점 1회**, 중복 제거 | **2** |
| `GET /restaurants/{contentId}` | `detailCommon2` + `detailIntro2` (대표메뉴·영업시간·주차·쉬는날) | 2 |

- 목적: 구간 인근 맛집 안내
- 타임아웃: 3s / 5s

### 3-3. 국문 관광정보 KorService2 — 관광지 (`contentTypeId=12`, `areaCode=6` 부산)
| 우리 API | 외부 호출 | 호출 수/요청 |
|----------|-----------|--------------|
| `GET /attractions` | `areaBasedList2` (`numOfRows=300`) — 부산 관광지 전체(약 140건) | 1 |
| `GET /attractions/courses/{sectionId}?radius=2000` | `areaBasedList2`로 부산 전체를 받은 뒤 **서버에서 경로 전체 좌표와의 최소 거리**를 계산해 반경 안만 남긴다 | 1 |
| `GET /attractions/{contentId}` | `detailCommon2` + `detailIntro2` (이용시간·쉬는날·주차·문의처) | 2 |

- 목적: 러닝 중에 지나치는 관광지 안내
- 경로 지점마다 `locationBasedList2`를 부르면 요청 하나에 수십 번 호출이 나가므로, 전체 목록 1회로 대신한다
- 타임아웃: 3s / 10s

---

## 4. 카카오

### 4-1. 사용자 정보 조회 — `GET https://kapi.kakao.com/v2/user/me`
| 항목 | 값 |
|------|-----|
| 인증 | `Authorization: Bearer {카카오 액세스 토큰}` |
| 목적 | 앱·웹이 준 카카오 토큰이 진짜인지 검증하고, 카카오 회원번호·닉네임·이메일·프로필 이미지를 얻는다 |
| 호출 시점 | `POST /auth/kakao`(앱 로그인/가입), `POST /auth/kakao/check`(가입 여부 확인), `POST /auth/kakao/web`(웹 로그인, 토큰 교환 직후) |
| 실패 | 카카오가 4xx/5xx면 `401 INVALID_KAKAO_TOKEN`, 응답 자체가 없으면 `503 EXTERNAL_API_ERROR` |
| 타임아웃 | 3s / 5s |

### 4-2. 연결 끊기 — `POST https://kapi.kakao.com/v1/user/unlink`
| 항목 | 값 |
|------|-----|
| 인증 | `Authorization: KakaoAK {kakao.admin-key}` (탈퇴 시점에는 사용자 토큰이 없으므로 어드민 키 사용) |
| 본문 | form `target_id_type=user_id&target_id={kakaoId}` |
| 목적 | 회원 탈퇴 시 카카오 "연결된 서비스"에서 우리 앱을 제거 |
| 호출 시점 | `DELETE /users/me` |
| 실패 | **예외를 던지지 않는다.** 경고 로그만 남기고 탈퇴는 계속 진행한다. 어드민 키가 없으면 호출을 건너뛴다 |

### 4-3. OAuth 토큰 교환 — `POST https://kauth.kakao.com/oauth/token`
| 항목 | 값 |
|------|-----|
| 본문 | form `grant_type=authorization_code`, `client_id`(REST API 키), `redirect_uri`(용도별), `code`, `client_secret`(설정했을 때만) |
| 목적 | 웹(백오피스·탈퇴 페이지)은 브라우저가 인가 코드만 받아오므로, 서버가 REST API 키로 액세스 토큰을 바꿔 온다 |
| 호출 시점 | `POST /auth/kakao/web` (`purpose=BACKOFFICE`·`WITHDRAW`) |
| 실패 | 4xx(코드 만료·재사용, redirect_uri 불일치, `KOE010`)면 카카오 응답 본문을 에러 로그로 남기고 `401`. 네트워크 실패면 `503` |
| 비고 | `GET /auth/kakao/login-url`은 인가 URL(`https://kauth.kakao.com/oauth/authorize?...`)을 **문자열로 만들기만 하고 호출하지 않는다.** 상세는 `KAKAO_AUTH.md` |

### 4-4. 푸시 발송 — `POST https://kapi.kakao.com/v2/push/send`
| 항목 | 값 |
|------|-----|
| 인증 | `Authorization: KakaoAK {kakao.admin-key}` |
| 본문 | **form-urlencoded** (JSON이면 `code:-2`). `bypass=true`, `uuids=["{userId}"]`, `push_message={for_apns 또는 for_fcm: {push_token, ...}}` |
| 목적 | 우리 `devices` 테이블의 토큰으로 APNs/FCM 푸시를 카카오를 거쳐 보낸다 |
| 호출 시점 | `POST /admin/notices`로 **이벤트(`type=EVENT`)를 등록할 때** → `NotificationService.notifyNoticePublished` → `PushSender.sendEvent`(`@Async`). 공지(`NOTICE`)와 수정은 푸시를 보내지 않는다 |
| 호출 수 | **토큰이 등록된 기기 수만큼** (기기당 1회, 묶음 발송 없음) |
| 실패 | 기기별로 예외를 삼키고 로그만 남긴다. 이벤트 등록 자체는 성공한다 |
| 관련 설정 | `kakao.push-return-url`(실패 콜백 URL, 비우면 콜백을 요청하지 않음), `kakao.push-apns-env`(`sandbox`/`production`, 기본값 `production`) |
| 비고 | 반대 방향으로 카카오가 **우리** `POST /push/kakao/feedback`을 호출해 발송 실패를 알려준다 → 죽은 토큰 삭제. 상세는 `PUSH.md` |

---

## 5. AWS S3

### 5-1. 이미지 버킷 `runimages` (ap-northeast-2, 읽기 공개)
| 우리 API | S3 호출 | 키 |
|----------|---------|-----|
| `POST /users/me/profile-image` | `PutObject` 새 이미지 → `DeleteObject` 기존 이미지(우리 버킷 URL일 때만) | `profile/{userId}/{uuid}.{ext}` |
| `DELETE /users/me` | `DeleteObject` 프로필 이미지(우리 버킷일 때만) | 〃 |
| `POST /admin/notices/image` | `PutObject` | `notice/{uuid}.{ext}` |

- SDK: AWS SDK v2 `S3Client`, 자격증명은 `DefaultCredentialsProvider`(환경변수)
- 허용 타입: jpeg·png·webp, 최대 5MB
- 실패: 업로드 실패는 `503 IMAGE_UPLOAD_FAILED`. 삭제 실패는 로그만 남기고 무시한다
- 코스 카드 이미지(`course-guide/course-0N.jpg`)는 서버가 URL 문자열만 내려주고 **앱이 S3에서 직접 받는다.** 서버의 S3 호출은 없다

### 5-2. 백업 버킷 `poporun-db-backup` (비공개)
- `scripts/db-backup.sh`가 root 크론으로 매일 04:00에 `mysqldump | gzip`한 결과를 `aws s3 cp`로 올린다. 보관은 7일(라이프사이클)
- 앱 코드가 아니라 서버 스크립트다. 상세는 `OPS_GUIDE.md` "DB 백업 / 복원"

---

## 참고 — 우리 서버로 들어오는 외부 호출

| 호출자 | 대상 | 목적 |
|--------|------|------|
| 카카오 | `POST /push/kakao/feedback` | 푸시 발송 실패 통보 (죽은 토큰 정리) |
| UptimeRobot | `GET /health` (5분 간격) | 외부 헬스체크 · 장애 알림 (`OPS_GUIDE.md`) |

---

## 일일 호출량 추정

| 구분 | 호출 수 |
|------|---------|
| 공공데이터 일일 배치 | 약 11회/일 (코스 1 + 화장실 1 + 주차장 1 + 약국 1 + 목욕장 약 7) |
| 기상청 | 격자 수 × 2 × 24회/일 (예: 격자 20개면 960회) |
| 에어코리아 | 48회/일 |
| 한국관광공사 | **앱 트래픽에 비례.** 구간 화면 하나에서 웰니스·맛집·관광지 목록을 모두 열면 5회, 상세 1건당 2회 |

> 공공데이터포털 쿼터는 **API(서비스)별로** 매긴다. 개발계정 한도가 낮은 API는 시연 전에 운영계정으로 전환됐는지 확인할 것 (`DEV_PLAN.md` Phase 6 체크리스트).
