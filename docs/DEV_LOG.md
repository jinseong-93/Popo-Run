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

## 2026-09-14 — 고객지원 페이지 (`/support`)

**유형:** 기능 | 상태: ✅ 완료 (배포 필요)
**관련:** `static/support/index.html`, `config/WebConfig`, `config/SecurityConfig`

### 배경
앱 심사에 사용자가 개발자에게 연락할 수 있는 안내가 필요하다. Apple은 App Store Connect에 **Support URL**(연락처가 있는 웹페이지)을 필수로 받는다.

### 진행
- 안내 문구 + 문의 이메일(`mailto:`)·전화(`tel:`)만 둔 단일 정적 페이지. 앱에서 링크로 열어도 되고 Support URL로도 쓴다.
- `/legal`과 같은 패턴 — `WebConfig`에 `/support`·`/support/` → `forward:/support/index.html`, `SecurityConfig`에 `GET /support`·`/support/**` permitAll. 다크모드·safe-area 대응, 외부 의존 없음.

### 결과
- 빌드·테스트 272개 통과. 배포 후 `{Base URL}/support`로 열람.

## 2026-09-14 — 새 테스트 코스(T-5)만 누르면 앱이 꺼지는 문제

**유형:** 이슈 | 상태: ✅ 원인 확인 (근본 수정은 앱의 null 처리)
**관련:** PR #98, `scripts/test-course.sql`, `WeatherBatch`, `WeatherResponse`

### 증상
T-5(양평동~문래동)를 DB에 넣고 앱에서 코스를 누르면 앱이 종료됐다. T-1~T-4는 정상. 예전 테스트 코스 추가 때도 비슷한 일이 있어 GPX 문제로 의심했다.

### 원인
- GPX·좌표는 정상 — 중복 좌표·튀는 점이 오히려 다른 T 코스보다 적었고, 구간 API 8개의 응답 구조·빈 필드가 T-2와 동일.
- `api_call_log`와 서버 로그의 시각이 맞아떨어졌다. 날씨 배치는 23:20에 **격자 21개**를 적재 → T-5 SQL 적용(23:21~23) → 앱이 23:25·23:29에 T-5를 열었을 때 T-5 출발점 격자의 날씨가 아직 없어 **`GET /weather/courses/T-5`가 `"weather": null`** → 00:20 배치부터 **격자 22개**로 채워짐. 그 뒤로는 T-5를 눌러도 꺼지지 않음.
- 즉 앱이 명세상 허용된 `weather: null`(API_SPEC 날씨 섹션)을 처리하지 못해 종료된 것.

### 해결 · 결정
- `scripts/test-course.sql` 헤더에 "새 코스는 다음 매시 20분 배치 이후 테스트" 안내 추가. 서버 재시작으로는 채워지지 않는다(기동 시 날씨 적재는 테이블이 비어 있을 때만).
- 서버에서 빈 객체를 대신 내려주는 방식은 택하지 않음 — 명세와 어긋나고 앱 버그를 가린다. **실사용자에게도 기상청 격자 호출 실패·측정소 데이터 부재 시 같은 null이 가므로**, 프론트에 `weather`·`airQuality` null 처리를 요청.

## 2026-09-13 — PC마다 다른 gitignore 설정 파일 정리 · 외부 API 문서화

**유형:** 이슈 · 결정 · 문서 | 상태: ✅ 완료 (PC 쪽 yml 확인은 사람 작업)
**관련:** `.claude/skills/deploy/SKILL.md`, `docs/EXTERNAL_API.md`, `docs/OPS_GUIDE.md`, `docs/LOCAL_DEV.md`

### 배경 / 문제
전체 프로젝트·문서 점검 중, 맥북의 `application-prod.yml`(gitignore라 PC마다 따로 있음)이 윈도우 PC와 달라져 있었다.
1. `nmc.base-url: ""` — 2026-09-01 응급 복구 때 넣은 빈 값이 **커밋된 `application.yml`의 정상 주소를 덮어써** 약국 일일 갱신이 실패하는 상태
2. `ddl-auto: update` — 2026-09-11에 `validate`로 정했지만 맥북엔 반영 안 됨
3. `kakao.push-return-url`·`push-apns-env` 누락 — 푸시 실패 콜백 미요청, APNs 환경이 기본값 `production`이 됨

셋 다 기본값·빈 값으로 **서버는 정상 기동**해서 기존 배포 스킬의 필수 키 검사(`@Value` 기본값 없는 키만 대조)로는 잡히지 않는다.

### 진행 / 해결
- 맥북 yml 3건 수정. 푸시 값은 처음에 `PUSH.md`의 "운영 yml이 현재 `sandbox`" 문구대로 채웠으나, iOS 앱이 **TestFlight 배포 중**이라 `production`이 맞았다. 운영 jar의 설정을 확인해(`push-apns-env: production`) 맥북 값과 `PUSH.md`를 바로잡음. `apns_env`는 서버 환경이 아니라 **iOS 앱 빌드 종류**(Xcode 개발 빌드=sandbox, TestFlight·App Store=production)로 정한다.
- 배포 스킬 사전 검사 확장 — **example에만 있는 키(⚠️) · 빈 값 `""`(❌) · `ddl-auto`≠`validate`(❌)**. 옛 상태를 재현한 사본으로 세 가지 모두 잡히는 것 확인.
- 배포 스킬·`OPS_GUIDE` 재배포 절차를 맥·PC 공용(OS별 키 경로, 상대 jar 경로)으로 바꾸고 `restart` → `stop` 후 `start`(2026-09-11 결정 반영).
- 서버가 호출하는 외부 API 15종(공공데이터 10·카카오 4종·S3 2)을 목적·호출 시점·호출량·실패 처리 기준으로 `docs/EXTERNAL_API.md`에 정리.

### 결정 · 트레이드오프
- **로컬 `ddl-auto`도 `validate`.** 로컬 서버는 SSH 터널로 **운영 DB**에 붙어서, 로컬이 `update`면 feature 브랜치 엔티티 변경이 배포 전에 운영 스키마에 반영된다.
- 대가: 컬럼 하나를 추가해도 DB에 `ALTER TABLE`을 먼저 적용해야 기동된다(로컬·운영 모두). `update`는 원래 유니크 제약·타입 변경을 자동 반영하지 못해 수동 DDL이 이미 필요했으므로, "스키마 변경은 항상 수동"으로 통일하는 편이 사고가 적다고 판단.
- 대안: 로컬 전용 DB 분리(로컬만 `update`) — 가장 깔끔하지만 구성 비용이 있어 제출 후로 미룸.

### 결과
- 맥북에서 배포해도 약국·푸시 설정이 PC와 같게 나간다. 다음부터는 어느 PC에서든 설정이 어긋나면 배포 전 검사가 잡는다.

## 2026-09-11 — 세션 인계: 미완료 항목 정리

**유형:** 결정 | 상태: ✅ PR #97까지 배포 완료 (아래는 그 외 남은 것)

`feature/course-enabled-flag`(PR #97)까지 `develop` 머지 + **서버 배포·검증 완료**
(DB 컬럼 선추가 → jar 배포 순서로 진행, `GET /courses` 23개로 정상 축소·`GET /courses/T-1` 404 확인).

### 세션 전반의 미완료 항목 (배포와 무관, `BACKLOG.md`에 상세)

- **EC2 8080 포트 보안그룹 공개** — AWS 콘솔에서 인바운드 삭제 필요 (코드로 못 고침)
- Elastic IP 미연결 — 다음 Stop/Start 때 IP 또 바뀔 수 있음
- `api_call_log` 응답 마스킹(`/users/me`)·탈퇴 시 선별 삭제 — 미구현
- CORS `allowedOrigins("*")` — 좁히기 권장
- 서비스 이용약관(`/legal?doc=terms`) 제5조 이후 — 미작성
- 개인정보처리방침 문안이 BACKLOG의 ⚠️ 항목(재가입 7일 보관 근거 등)을 실제로 담고 있는지 대조 필요
- no-ip 도메인 30일 갱신 확인, 공공데이터 API 운영키 쿼터 확인
- `.claude/settings.local.json`의 SSH 허용 rule — 옛 IP(`13.125.247.155`) 그대로면 새 IP(`15.165.158.249`)로 갱신

## 2026-09-11 — 테스트 코스는 삭제 대신 숨김 (`course.enabled`)

**유형:** 기능 · 결정 | 상태: ✅ 완료
**관련:** `Course`, `CourseRepository`, `CourseService`, `scripts/test-course.sql`

### 배경 / 문제
BACKLOG엔 "제출 전 T-1~T-4 삭제"로 돼 있었지만, 삭제는 GPX·코드 분기·DB 행을 전부 되돌려야 해서 나중에 다시 테스트하려면 처음부터 재구성해야 한다. **지우지 않고 앱에만 안 보이게** 하고 싶다는 요청.

### 진행 / 해결
- `Course`에 `enabled`(boolean, 기본 true) 추가 — Lombok `@Builder`가 클래스가 아니라 생성자에 붙어 있어 `@Builder.Default`가 안 먹혀서(컴파일 에러), 생성자 파라미터를 `Boolean`(래퍼)으로 받아 `null`이면 `true`로 채우는 방식으로 우회.
- `CourseRepository.findByEnabledTrue()` 추가. `CourseService.getCourses()`는 `findAll()` 대신 이걸 쓰고, `getCourse(sectionId)`는 `.filter(Course::isEnabled)`를 추가해 **비활성 코스는 상세도 404**.
- `refreshCourses()`(일일 배치)는 그대로 — `Course.from()`이 매번 새 엔티티를 만들지만 `enabled` 파라미터를 안 건드리므로 항상 `true`로 저장돼, 배치가 갱신하는 일반 코스는 의도치 않게 숨겨질 일이 없다.
- 서버 DB: `ALTER TABLE course ADD COLUMN enabled TINYINT(1) NOT NULL DEFAULT 1;` (기존 행 전부 자동으로 true) → `UPDATE course SET enabled = 0 WHERE section_id LIKE 'T-%';`로 T-1~T-4만 숨김. **`ddl-auto: validate`라 이 컬럼을 앱 배포보다 먼저 추가**해야 기동이 실패하지 않는다.
- `scripts/test-course.sql` 헤더에 숨기기/재노출 SQL 추가. `BACKLOG.md`의 "T-1~T-4 제거" 항목을 "앱 노출 차단"으로 갱신 — 완전 삭제 절차는 남겨두되 지금은 불필요.
- 테스트 2건 추가(`CourseServiceTest`) — 목록이 `findByEnabledTrue()`를 쓰는지, 비활성 코스 상세가 404인지. 전체 272개 그린.

### 결과
- GPX·`TEST_COURSE_PREFIX` 분기·DB 행은 전부 유지 — `enabled=1`로 되돌리면 즉시 재노출된다.

## 2026-09-11 — 운영 배포 전 정리: test-login 제거 · 재가입 쿨다운 복구 · api_call_log 마스킹 복구

**유형:** 이슈 · 결정 | 상태: ✅ 완료 (백엔드 항목) / EC2 8080 포트는 AWS 콘솔 작업 남음
**관련:** `AuthController`/`AuthService`, `WithdrawnUser`, `ApiCallLogFilter`, `static/backoffice/index.html`

### 배경
전체 프로젝트 점검에서 "운영 전 반드시" 4건을 코드로 확인(문서만 믿지 않고 실제 상태 검증):
1. `POST /auth/test-login` — 무인증 JWT 발급, 여전히 존재
2. **EC2 8080 포트 보안그룹 공개** — `curl http://{IP}:8080/health` 직접 200 응답 확인. Nginx(80/443) 우회 가능한 상태였음(신규 발견)
3. `api_call_log` 요청 본문 마스킹 — 2026-09-03(`ee8d851`, 디바이스 토큰 디버깅 목적)에 제거된 채 **복구가 누락**돼 있었음. `/auth/kakao` 카카오 액세스 토큰이 30일간 평문 저장 중이었음
4. 재가입 쿨다운 `WithdrawnUser.REJOIN_COOLDOWN = Duration.ZERO` (2026-08-28 임시 해제, 복구 누락)

### 진행 / 해결
- **`/auth/test-login` 제거**: `AuthController`·`AuthService`의 엔드포인트/메서드/상수, `AuthServiceTest` 2건, 백오피스의 "개발용 · 테스트 계정으로 로그인" 버튼(HTML+JS, `POST /auth/test-login` 호출부) 전부 삭제. 문서 `API_SPEC.md`·`/docs/index.html`·`DEV_PLAN.md`(체크 완료)·`OPS_GUIDE.md` 동기화.
- **`api_call_log` 마스킹 복구**: `ApiCallLogFilter`에 `SENSITIVE = ["/auth"]` + `isSensitive()` + `requestParam()` 마스킹 분기 재추가. `ApiCallLogFilterTest` 복구.
- **재가입 쿨다운 복구**: `REJOIN_COOLDOWN = Duration.ofDays(7)`. `AuthServiceTest`의 `@Disabled` 3건 해제 + 임시 확인용 테스트(`쿨다운_해제_상태에서는...`) 삭제.
- **EC2 8080**: 코드로 못 고치는 AWS 콘솔 작업이라 `BACKLOG.md` "알고 있는 리스크"에 등록만 하고 넘어감. 보안 그룹에서 8080 인바운드를 제거하거나 소스를 localhost로 제한해야 함.

### 결과
- 전체 270개 그린 (0 skipped — 그동안 꺼져 있던 3건 포함).
- ⚠️ **`POST /auth/test-login`을 개발 빌드에서 쓰고 있었다면 프론트에 제거 공지 필요** — 이후로는 실제 카카오 로그인만 가능.

## 2026-09-11 — 약관·개인정보 처리방침 웹페이지 (`/legal`)

**유형:** 기능 | 상태: ✅ 완료 (서비스 이용약관 일부는 추후 보완)
**관련:** `static/legal/index.html`, `config/WebConfig`, `config/SecurityConfig`

### 배경
앱 스토어(특히 iOS) 심사에 **로그인 없이 볼 수 있는 개인정보 처리방침 URL**이 필요. 위치기반서비스(백그라운드 위치 수집)라 위치정보 이용약관도 요구됨.

### 진행
- `static/legal/index.html` 단일 페이지에 3개 문서(개인정보 처리방침 / 위치정보 이용약관 / 서비스 이용약관)를 탭으로. 딥링크 `?doc=privacy|location|terms` (Apple Privacy Policy URL·앱 동의화면 링크용).
- `WebConfig`에 `/legal`·`/legal/` → `forward:/legal/index.html`, `SecurityConfig`에 `GET /legal`·`/legal/**` permitAll (기존 `/docs`·`/withdraw` 패턴 그대로).
- 다크모드·`word-break: keep-all`·safe-area 대응, 외부 의존 없음(다른 static 페이지와 동일).
- 문의 이메일 `sudo9100@gmail.com`, 시행일 2026-09-11.

### 미완
- **서비스 이용약관 제4조까지만** 게시(제1~4조: 목적·정의·효력·서비스 제공). 제5조 이하(회원 의무·콘텐츠·이용 제한·면책·분쟁 해결) 문안 확정되면 페이지 업데이트.
- BACKLOG의 ⚠️(재가입 7일 보관 근거, api_call_log IP·30일 보관)가 방침 문안에 실제 반영됐는지 제출 전 대조.

## 2026-09-11 — EC2 과부하 완화 (스왑 · JVM 튜닝 · 백업 · ddl-auto)

**유형:** 인프라 · 이슈 | 상태: ✅ 완료(서버 적용분) / 🔄 `ddl-auto`는 다음 배포에 반영
**관련:** `/etc/systemd/system/popo-run.service`, `db-backup.sh`, `application-prod.yml`, `docs/DEPLOY_GUIDE.md`

### 배경
배포(백업·전송·재시작) 때마다 CPU가 풀차고 한 번씩 서버 전체가 먹통(2026-09-09 장애). 점검하니 **t3.micro(2 vCPU, RAM 908MB)에 스왑 0**, 여유 RAM 46MB. t3는 `unlimited` 모드라 CPU 하드 스로틀은 아님 → 실제 원인은 **메모리 압박**. 배포 시 `systemctl restart`가 구/신 JVM(각 RSS ~380MB)을 순간 공존시켜 900MB를 넘김 → OOM-kill → 반쯤 죽은 채 매달림.
(빌드는 원래 로컬에서만 함 — EC2는 JRE만, Gradle 안 돎. 배포 부하 = jar `cp`/`scp` IO + JVM 콜드스타트뿐.)

### 진행
- **스왑 2GB** 추가(`/swapfile`, fstab, `swappiness=10`). 적용 즉시 가용 RAM 119→228MB.
- **JVM 플래그**(`ExecStart`): `-Xms128m -Xmx256m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:+ExitOnOutOfMemoryError`. 기동 CPU 시간 **42s → 20s**, 메모리 391M → 364M.
- **배포 순서**: `restart` → `stop` 후 `start` (종료·기동 겹침 제거).
- **`db-backup.sh`**: `nice -n 19 ionice -c3 mysqldump ... | gzip -1` — 앱에 CPU·IO 양보, 압축 CPU 3배↓. 테스트 2.4s.
- **`application-prod.yml`**: `ddl-auto: update` → `validate` — 매 기동 스키마 diff/DDL 대신 검증만. ⚠️ jar 번들 설정이라 **다음 배포부터 적용**. 첫 기동 시 엔티티↔테이블 불일치면 부팅 실패 → 헬스체크로 잡고 `update` 롤백.

### 결과
- 스왑·JVM·백업은 서버 직접 적용·검증 완료. `DEPLOY_GUIDE.md` 9단계에 스왑·JVM 플래그 반영.
- 근본책(미적용): MariaDB → RDS 프리티어 분리 / t3.small 승격 / CloudWatch 메모리 알람.

## 2026-09-09 — 코스 카드 이미지를 S3로 이전 (jar 98MB → 75MB)

**유형:** 리팩토링 · 인프라 | 상태: ✅ 완료
**관련:** `courseguide/service/CourseGuideService.java`, `config/SecurityConfig.java`, S3 `runimages/course-guide/`

### 배경 / 문제
같은 날 카드 이미지를 배경 실사진으로 교체하면서(위 항목) 원본을 그대로 넣어 **정적 리소스가 548KB → 22MB**가 됐다.
이미지가 jar에 패키징되는 구조라 문제가 두 가지였다.

- **이미지 한 장을 바꾸려고 98MB jar을 다시 빌드·전송·재시작**해야 한다. t2.micro라 전송만 몇 분이 걸린다.
- 22MB 이미지 트래픽을 메모리 1GB짜리 EC2가 직접 감당한다.

이미 공지·프로필 이미지를 올리는 **S3 버킷(`runimages`)이 운영 중**이었는데 코스 이미지만 이 구조 밖에 있었다.

### 진행 / 해결
이미지를 `s3://runimages/course-guide/course-01.jpg ~ course-09.jpg`에 **고정 키**로 올리고, 서버는 URL만 만든다.
공지 이미지는 UUID 키를 쓰지만 코스 이미지는 9장 고정이라, 이름을 박아야 **덮어쓰기로 교체**가 된다.

- `CourseGuideService`: URL 베이스를 `app.base-url` → `aws.s3.bucket`·`aws.region` 조합으로 변경.
  `ImageS3Uploader`와 같은 설정을 재사용해 버킷·리전이 한 곳에서 관리된다. 확장자도 `.png` → `.jpg`.
- `src/main/resources/static/images/` 삭제, `SecurityConfig`의 `/images/course-guide/**` permitAll 제거.
- 이제 쓰이지 않는 `app.base-url`을 `application-prod.yml.example`에서 제거.
- 이미지는 360×360 JPEG로 준비(프론트 요청 사이즈), **9장 합계 384KB** — 원본 22MB 대비 1/57.

### 결정 · 트레이드오프
- **API 응답 필드는 그대로**라 앱 변경이 없다. `imageUrl` 문자열만 S3 주소로 바뀌므로, 앱이 응답값을
  그대로 로드하는 한 수정할 게 없다. (URL을 도메인+코스번호로 직접 조립하고 있다면 그때만 수정 필요)
- S3 객체에 `Cache-Control`을 두지 않았다. 앱이 ETag로 재검증하므로 **덮어쓰면 즉시 반영**된다 —
  교체 편의가 캐시 효율보다 중요하다고 봤다.
- 이미지가 git 관리 밖으로 나간다. 교체 절차를 `OPS_GUIDE.md`에 적어 대체했다.

### 결과
`./gradlew build` 통과, **jar 98MB → 75MB**. 배포 후 `GET /course-guides`가 S3 URL을 반환하고
9장 모두 200으로 열리는 것을 확인.

---

## 2026-09-09 — 홈 코스 카드 이미지를 배경 실사진으로 교체

**유형:** 결정 | 상태: ✅ 완료
**관련:** `src/main/resources/static/images/course-guide/`, `courseguide/` 도메인

### 배경 / 문제
초기 코스 카드 이미지는 그라디언트 배경 위에 코스명·구간·거리·시간이 **그려져 있는 완성형 카드**였다.
그런데 `GET /course-guides`가 `name`·`route`·`distanceKm`·`durationHours`를 이미 내려주고 있어,
같은 정보가 API와 이미지 두 곳에 존재했다.

- 거리 하나를 고치려면 API 데이터 + 이미지 9장을 같이 손봐야 함 (이중 관리)
- 앱이 카드 위에 API 값을 그리면 이미지 속 글자와 겹쳐 보임
- 폰트 크기·다크모드·기기별 대응을 이미지로는 할 수 없음

### 진행 / 해결
이미지는 **배경 역할만** 하도록 바꾸고, 텍스트는 앱이 API 값으로 렌더링하기로 했다.
글자가 없는 부산 실사진 9장으로 교체 — 1코스 해안 일출, 2코스 광안대교 야경, 3코스 해안 절벽 데크,
4코스 다대포 노을, 5코스 가덕도, 6코스 낙동강 유채밭, 7코스 금정산성, 8코스 회동수원지, 9코스 숲길.

파일명(`course-01.png` ~ `course-09.png`)과 경로가 같아 **서버 코드 변경은 없다.**
`CourseGuideService.imageUrl()`이 만드는 URL도 그대로라 프론트 영향도 없다.

### 결정 · 트레이드오프
- **용량:** 548KB → 22MB (jar도 그만큼 커짐). 1080×1080 정사각 JPEG로 리사이즈하면 2.1MB까지
  줄일 수 있으나, 이번엔 원본 화질을 우선해 그대로 반영했다. 같은 파일명으로 덮어쓰면 되돌릴 수 있어
  실기기 테스트 후 필요하면 압축본으로 교체한다.
- **저장 위치:** S3(`runimages`) 이전도 검토했다. 재배포 없이 이미지만 교체할 수 있다는 장점이 있지만,
  로컬에 AWS 자격증명이 없어 이번엔 보류하고 기존 방식(jar 내 정적 리소스)을 유지했다.
- **남은 것:** `course-05.png`는 원본이 658×374로 작아 카드에서 흐릴 수 있다. 사진 저작권 출처 확인 필요.

### 결과
`./gradlew build` 통과(전체 테스트 그린), jar에 9장 정상 포함 확인. API 응답·문서 변경 없음.

---

## 2026-09-09 — 서버 타임존 UTC → KST (DB 저장 시각 9시간 어긋남)

**유형:** 이슈 · 인프라 | 상태: ✅ 완료
**관련:** EC2 OS 타임존, `docs/DEPLOY_GUIDE.md`

### 증상
`api_call_log.request_time` 등 DB에 찍힌 시각이 실제보다 9시간 이름 (예: 실제 KST 15:24인데 `06:24`로 저장).

### 원인
EC2 기본 타임존이 `Etc/UTC`. systemd 서비스에 `TZ`/`-Duser.timezone` 지정이 없어 **JVM이 UTC로 기동** → 앱 곳곳의 `LocalDateTime.now()`(ApiCallLog, 모든 엔티티 `@PrePersist`, 알림·러닝 등)가 UTC 벽시계 시각을 그대로 `DATETIME` 컬럼에 저장. MariaDB도 `time_zone=SYSTEM`이라 `NOW()`가 UTC. `jdbc:...serverTimezone=Asia/Seoul`은 드라이버 변환용이라 이 경로엔 무력.
(배치 4종은 `@Scheduled(zone="Asia/Seoul")` 명시라 발화 시각은 정상이었음.)

### 해결
`sudo timedatectl set-timezone Asia/Seoul` + `mariadb`·`popo-run` 재시작. 검증: 서버 `date`·`NOW()`·앱이 새로 쓴 `api_call_log` 행이 모두 KST와 일치. db-backup 크론(`0 4 * * *`)도 이제 KST 04시에 정상 실행(기존 13시).

### 결정
기존 UTC 레코드는 **백필하지 않음** — 데이터 대부분이 개발 테스트분(회원 4명)이고, 전환 시점(2026-09-09 ~16:04 KST) 이후만 KST면 충분. `DEPLOY_GUIDE.md` 2단계에 타임존 설정 추가(재구축 시 재발 방지).

## 2026-09-09 — 공지·이벤트 초안(published) 제거 + 알림 재발송/고아 버그 수정

**유형:** 기능 · 이슈 | 상태: ✅ 완료
**관련:** `notice/` 도메인, `NoticeService`, `NotificationRepository`, `static/backoffice/index.html`

### 배경 / 문제
운영 DB 점검 중 `notification` 테이블에서 이상 발견:
- **`target_id=14` 알림이 32개** (회원 4명인데). "[초안] 10월 마라톤 대회 사전 안내" 이벤트를 백오피스에서 **게시↔초안 8번 토글**하면서 매번 전체 발송됨.
  - 원인: `NoticeService.update`의 가드가 `if (!wasPublished && isPublished())` — "직전이 초안, 지금 게시"만 봐서 껐다 켤 때마다 조건 재성립. "과거에 발송했는지"를 기억 안 함.
- **`target_id=17` 고아 알림 4개** — notice 17이 삭제됐는데 알림은 안 지워짐. `delete()`가 `notice` 행만 삭제.
- 겸사겸사: 초안 기능 자체가 이 앱에 불필요 (등록 = 곧 게시).

### 진행 / 해결
- **초안(`published`) 전면 제거**: `Notice.published` 컬럼·`NoticeCreateRequest`/`UpdateRequest`/`Response`/`SummaryResponse`의 `published` 필드, 백오피스 게시 토글 UI, 앱/관리자 조회의 게시 필터 모두 삭제. `getPublishedList/Detail` → `getList/Detail`(필터 없음), `getAll/get`과 통합.
- **`create()`**: 무조건 `notifyMembers()` (등록 즉시 노출 + 알림 1회).
- **`update()`**: 알림 로직 전부 제거 — 수정은 절대 재발송 안 함.
- **`delete()`**: `notificationRepository.deleteByTargetId(noticeId)` 추가 (targetId는 공지·이벤트만 채우므로 안전).
- 테스트: `NoticeServiceTest` 재작성(19건 — 등록 시 알림 검증, 수정 시 never, 삭제 시 알림 정리 검증), `AdminNoticeControllerTest` `published` 제거. 전체 273개 그린.
- 문서: `API_SPEC.md`+`index.html`(notice 섹션 전반), `PUSH.md`(트리거 "게시 시"→"등록 시"), 변경이력.

### 결과
- ⚠️ 운영 반영 시 수동: `ALTER TABLE notice DROP COLUMN published;` + 쓰레기 데이터 청소 SQL(notice 14 알림 32개 + notice 14 자체 + notice 17 고아 알림 4개 삭제).

## 2026-09-09 — 홈 화면 코스 카드 API (갈맷길 1~9코스 소개)

**유형:** 기능 | 상태: ✅ 완료
**관련:** `courseguide/` 도메인, `GET /course-guides`, `GET /course-guides/{courseNo}`, `static/images/course-guide/`

### 배경 / 문제
홈 화면 "어디로 달려볼까요?"에 갈맷길 1~9코스를 이미지 카드로 보여주고, 탭하면 소개 문구·설명이 있는 상세를 띄운다. 기존 `GET /courses`는 **구간 단위**(1-1, 1-2 …) 공공데이터라 "1코스" 묶음 개념도, 편집한 소개 문구도 없다.

### 진행 / 해결
- 새 도메인 `courseguide` — 기존 `course`(일일 배치로 갱신)와 섞으면 배치가 편집 콘텐츠를 지운다. 완전 분리.
- **DB 없음.** 9개 고정·저빈도 변경이라 `CourseGuideService`에 하드코딩(`List<Guide>`). 수정은 재배포. → 배포 시 **서버 DB 작업 불필요**(jar만).
- API 2종(공개): `GET /course-guides`(카드 리스트 — 번호·코스명·구간·거리·시간·지형·이미지), `GET /course-guides/{courseNo}`(상세 — 위 + `catchphrase`·`description`, 1~9 밖이면 404).
- 카드 이미지 9장은 `src/main/resources/static/images/course-guide/course-0N.png`로 앱이 정적 서빙. `imageUrl`은 절대 URL(`app.base-url` 기본값 `https://popo-run.ddns.net`, 필수 키 아님).
- `SecurityConfig`에 `/course-guides`·`/images/course-guide/**` permitAll. `ApiCallLogFilter` 로깅 제외에 `/images/` 추가(바이너리 응답).

### 결정 · 트레이드오프
- DB+어드민 CRUD도 검토했으나 9개 고정 콘텐츠엔 과설계. 문구는 코드 리뷰로 관리하는 게 더 낫다.
- 이미지 S3 업로드 대신 리포 정적 리소스 — S3 자격증명 의존 없고 코드와 함께 버전 관리. jar +0.5MB.

### 결과
- 전체 274개 그린(+6: 서비스 3, 컨트롤러 3). 새 스키마·필수 설정 없음.
- 문서: `API_SPEC.md`+`index.html`(도메인 섹션·nav·변경이력), `application-prod.yml.example`(app.base-url 주석).

## 2026-09-08 — 푸시 수신 동의 제거 (토큰 있으면 전원 발송)

**유형:** 기능 · 결정 | 상태: ✅ 완료
**관련:** `notification/push/PushSender`, `user/entity/User`, `auth/dto/ConsentRequest`, `user/dto/UserUpdateRequest`·`UserMeResponse`, `docs/PUSH.md`

### 배경 / 문제
이벤트 폰 푸시 대상을 `User.pushAgreedAt`(가입 `consents.push` + `PATCH /users/me` 토글)로 게이팅하고 있었다. 실제 수신 on/off는 사용자가 **기기 OS 알림 설정**에서 하므로, 서버가 동의 상태를 따로 들고 갈 이유가 없다는 판단.

### 진행 / 해결
- `PushSender.sendEvent`: `pushAgreedAt` 필터 제거 → `deviceRepository.findAll()`로 토큰이 등록된 **모든 기기**에 발송. `UserRepository` 의존 제거(더는 회원을 훑을 필요 없음).
- 동의 상태 전면 삭제: `User.pushAgreedAt`·`updatePushConsent`, `agreeConsents(marketing, push)` → `agreeConsents(marketing)`, `ConsentRequest.push`, `UserUpdateRequest.pushAgreed`, `UserMeResponse.pushAgreed`.
- 테스트: `PushSenderTest`("동의자에게만" → "토큰 있는 모든 기기에"), `AuthServiceTest`·`UserServiceTest`의 푸시 동의 케이스 제거. 전체 268개 그린.
- 문서: `API_SPEC.md`+`index.html`(`consents.push`·`pushAgreed`·발송 범위), `PUSH.md`, `BACKLOG.md`. `API_SPEC.md`에 커밋돼 있던 병합 충돌 마커 2곳도 함께 정리(양쪽 다 유효한 추가분이라 둘 다 채택).

### 결정 · 트레이드오프
- ⚠️ 이벤트 푸시가 정보통신망법 §50상 **광고성 정보**에 해당하면 사전 수신동의가 필요할 수 있다. 순수 공지성이면 무방. 개인정보처리방침·약관 정비(기획 트랙)에서 최종 판단.
- `marketingAgreedAt`은 그대로 유지 — 이번 변경은 푸시 한정.

### 결과
- 새 설정 키 없음. ⚠️ 운영 반영 시 `ALTER TABLE users DROP COLUMN push_agreed_at;` 수동 실행(`ddl-auto: update`는 컬럼을 지우지 않음). 컬럼이 남아 있어도 앱 동작에는 지장 없음.

## 2026-09-03 — `POST /auth/kakao`에 디바이스 토큰 다시 추가 (최초 등록 편의)

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/login-device-token`, `KakaoLoginRequest`, `AuthService`

### 배경 / 문제
2026-08-31에 디바이스 토큰을 로그인에서 떼어내 `PUT /users/me/device`로 옮겼다(그 커밋 메시지에 "나중에 편의상 로그인에 다시 끼워 넣으면 테스트가 잡는다"고 적어둠). 프론트 확인 결과, 앱은 토큰 갱신 API를 **재발급 시에만**(`onTokenRefresh`) 호출한다. 그러면 **최초 로그인 직후** 토큰을 서버에 넣는 경로가 없다(`onTokenRefresh`는 변경 때만 발화). 로그인 요청에 토큰을 함께 실어 첫 등록을 처리하고 싶다는 요청.

### 진행 / 해결
- `KakaoLoginRequest`에 `deviceToken`·`deviceOs`(둘 다 선택) 복원.
- `AuthService.kakaoLogin`: 둘 다 있으면 `PUT /users/me/device`와 **같은 upsert**(없으면 insert, 있으면 update, 회원당 1행). 신규·기존 유저 공통.
- 8-31에 넣었던 "로그인은 devices를 안 건드린다" 테스트를 4건으로 교체(토큰 없음/토큰+OS로 insert/토큰+OS로 update/OS 누락 시 스킵).

### 결정 · 트레이드오프
- **`PUT /users/me/device`는 그대로 유지.** 로그인은 최초 등록 편의일 뿐, 토큰 재발급 추적은 여전히 `PUT`가 담당. 문서에 "앱은 둘 다 써야 한다" 명시.
- upsert 로직은 `AuthService`에 짧게 중복(원래 8-31 이전 코드와 동일). 4줄짜리라 `DeviceService` 추상화는 과함.

### 결과
- 전체 260개 그린 (기존 디바이스 테스트 1건 제거, 신규 4건).
- 새 스키마·설정 없음. `API_SPEC.md`+`index.html`(요청 필드 복원), `KAKAO_AUTH.md`(8-31 이후 방치돼 있던 서술이 이번에 다시 맞음), `PUSH.md` 갱신.

## 2026-09-02 — 푸시 알림 발송 1차 (Kakao Push, 이벤트 게시 트리거)

**유형:** 기능 | 상태: ✅ 완료 (발송 배관), 🔄 트리거 확대·죽은 토큰 정리는 후속
**관련:** `feature/push-notification`, `notification/push/`, `User.pushAgreedAt`, `docs/PUSH.md`

### 배경 / 문제
`devices` 테이블에 푸시 토큰은 쌓고 있었지만(2026-08-31) **발송 코드가 없었다.** 폰에 뜨는 알림은 미구현 상태였다.

### 진행 / 해결
1. **제공사 결정** — FCM 직접 vs Kakao Push를 조사. 밑단(FCM+APNs)·사전 준비(Firebase 프로젝트, Apple 개발자 계정, 앱 `@react-native-firebase/messaging`)는 어느 쪽이든 동일. **Kakao Push(bypass 모드)** 채택 — 백엔드에 새 의존성·자격증명 파일 없이 `RestClient` + 이미 있는 `kakao.admin-key`(탈퇴 unlink용), `devices` 테이블을 토큰 소스로 그대로 사용, `users.id`를 카카오 uuid로 직결.
2. **발송 배관** — `KakaoPushClient`(`POST /v2/push/send`, `bypass:true`, os별 `for_apns`/`for_fcm`), `PushSender`(`@Async` best-effort, `apilog` 패턴), `PushContent` 레코드.
3. **트리거** — `NotificationService.notifyNoticePublished`에서 인앱 알림 fan-out 뒤 `type == EVENT`면 `pushSender.sendEvent(...)`. 공지·스탬프·가입은 인앱만 유지(협의 전).
4. **동의** — `User.pushAgreedAt`(nullable, 마케팅 동의와 별개) 추가. 가입 `consents.push` + `PATCH /users/me`의 `pushAgreed` 토글 + `GET /users/me` 응답. 이 값 있는 회원 + 토큰 보유자에게만 발송.

### 결정 · 트레이드오프
- **Kakao Push bypass**: 릴레이 홉 1개·전송 가시성 낮음(성공=200 빈 응답, 실패는 `return_url` 웹훅)을 감수. 대신 백엔드 변경 최소 + 벤더 안 늘어남(이미 카카오 로그인·unlink). 공모전 규모엔 리스크 작음.
- **best-effort 비동기**: 카카오/FCM 장애가 이벤트 게시를 막으면 안 됨. `@Async` + 개별 `try/catch` 로깅, 예외 전파 안 함.
- **죽은 토큰 정리 미구현**: `return_url` 웹훅(공개 엔드포인트)이 있어야 무효 토큰을 알 수 있음. 이번 범위 밖, 로그만. `BACKLOG.md`.
- **RestClient 단위 테스트 없음**: 코드베이스에 `*ApiClient` 단위 테스트 선례가 없고, `KakaoPushClient`가 생성자에서 `requestFactory`를 덮어써 `MockRestServiceServer`와 충돌. `PushSenderTest`(동의/기기 게이팅, 실패 시 루프 지속) + 실기기 스모크 테스트로 커버.

### 결과
- 신규/변경 테스트 통과: `PushSenderTest`(3), `NotificationServiceTest`(EVENT만 푸시 트리거 2건 추가), `AuthServiceTest`/`UserServiceTest`(푸시 동의 캡처·토글). 전체 257개 그린.
- `ddl-auto: update`라 배포 시 `users.push_agreed_at` 컬럼 자동 추가. 설정 키 추가 없음(`kakao.admin-key` 재사용).
- 문서: `API_SPEC.md`+`index.html`(`consents.push`, `pushAgreed`, 푸시 발송 범위), 새 `docs/PUSH.md`(사람이 할 Firebase·APNs·Kakao 콘솔 셋업 체크리스트), `BACKLOG.md`.
- ⚠️ **배포 전 사람 작업 필요** — Firebase 프로젝트 + 서비스계정 JSON, APNs .p8 키, **Kakao 콘솔 Push 활성화 + 자격증명 업로드**. 안 하면 발송이 전부 실패(로그만 남고 이벤트 게시는 정상).

## 2026-09-02 — 배포 후 기동 실패: RequestMappingHandlerMapping 빈 모호성

**유형:** 이슈 | 상태: ✅ 완료
**관련:** 커밋 `87546ba`, `ApiEndpointCatalogInitializer`

### 증상
엔드포인트 카탈로그 기능을 배포하니 운영 서버가 **재시작 루프 → 502**. 로컬 `./gradlew build`·테스트는 전부 통과했는데 운영에서만 터졌다.

### 원인
`ApiEndpointCatalogInitializer`가 `RequestMappingHandlerMapping`을 생성자 주입받는데, 이 타입 빈이 **MVC 것 + actuator의 `controllerEndpointHandlerMapping` 2개**다. `@Qualifier("requestMappingHandlerMapping")`를 필드에 붙였지만 `lombok.config`가 없어 **Lombok이 `@Qualifier`를 생성자 파라미터로 복사하지 않았다** → `required a single bean, but 2 were found`. 로컬 테스트는 Mockito로 빈을 직접 넣어 이 경로를 안 탄다 (풀 컨텍스트 로드 테스트가 없음).

### 해결
- 주입을 없애고, `@EventListener(ApplicationReadyEvent.class)` 핸들러에서 **이벤트의 컨텍스트에서 빈을 이름으로** 꺼낸다: `event.getApplicationContext().getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class)`. Lombok 애노테이션 복사 여부에 의존하지 않는다.
- 기동 실패 jar이 올라간 동안 `~/popo-run.jar.bak`으로 **롤백**해 서비스를 먼저 복구하고, 고친 뒤 재배포.

### 결과
재배포 후 `Started PopoRunApplication in 19.4s`, 헬스체크 정상. 로그에 `API 엔드포인트 카탈로그 갱신: 47건 반영, 0건 제거`. 운영 DB에 `api_endpoint`(47행) + `api_call_log` 컬럼 4개(`endpoint_description`·`result` enum·`caller`·`caller_id`) 자동 생성 확인.

## 2026-09-02 — 약국(nmc) 설정 키 누락으로 다른 PC 배포 실패

**유형:** 이슈 | 상태: ✅ 완료
**관련:** `PharmacyApiClient`, `application.yml`, `application-prod.yml.example`

### 증상
다른 PC에서 받아 빌드·배포하면 앱이 **기동조차 안 됨**. `PharmacyApiClient`가 `@Value("${nmc.base-url}")`·`${nmc.service-key}`를 요구하는데 해당 프로퍼티가 없어 빈 생성 실패.

### 원인
`nmc:` 블록이 **gitignore되는 `application-local.yml`/`application-prod.yml`에만** 있었다. 이 두 파일은 저장소로 전파되지 않으므로, 처음 받는 PC의 yml에는 `nmc` 키가 없다. (`application-prod.yml.example`에 2026-09-01 같은 사고가 이미 적혀 있었으나 재발.)

### 해결
약국 API도 다른 data.go.kr 서비스처럼 **공용 키를 재사용**하도록 정리 — 사실 두 env 파일 모두 `nmc.service-key` 값이 `galmaetgil.service-key`와 완전히 동일했다.
- `PharmacyApiClient`: `${nmc.service-key}` → `${galmaetgil.service-key}` (주차장·목욕장·맛집·관광지 등 8개 클라이언트와 동일 패턴)
- `nmc.base-url`(비밀 아님)은 커밋되는 `application.yml`로 이동 — 다른 `*.base-url`과 같은 위치
- `application-prod.yml.example`에서 `nmc:` 블록 제거

### 결과
새 PC가 별도로 넣어야 할 약국 전용 키가 **0개**가 됐다 (`galmaetgil.service-key`는 원래 모든 환경에 있는 기반 키). `./gradlew build` 통과. 운영 `application-prod.yml`의 기존 `nmc:` 블록은 이제 미사용이라 그대로 둬도 무해하다.

## 2026-09-02 — API 호출 이력에 "무슨 기능·성공여부·누가" 추가 + 엔드포인트 카탈로그

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/apilog-endpoint-catalog`, `api_endpoint`, `api_call_log`, `ApiEndpointCatalogInitializer`, `ApiCallLogFilter`

### 배경 / 문제
`api_call_log`를 열어도 `GET /courses/1-1`, `POST /runs` 같은 경로와 상태코드만 보여서, **이 호출이 무슨 기능인지**(회원가입인지 기록저장인지)를 매번 코드로 되짚어야 했다. 성공/실패도 `status_code` 숫자를 눈으로 걸러야 했고, "누가 호출했는지"는 IP밖에 없어 사람을 특정할 수 없었다.

### 진행 / 해결
1. **`api_endpoint` 카탈로그 테이블** — 앱 시작 시 컨트롤러 매핑을 스캔해 `method` + 경로 패턴(`/runs/{runId}`) + 한글 설명을 채운다. 설명은 이미 모든 API에 붙어 있는 `@Operation(summary = ...)`에서 가져와 **문구를 따로 관리하지 않는다**. 이번 기동에 없는 행은 지워 항상 현재 API 목록과 일치.
2. **인메모리 카탈로그(`ApiEndpointCatalog`)** — 위 내용을 맵으로 들고 있어, 호출 이력을 남길 때마다 DB를 치지 않는다.
3. **`api_call_log`에 컬럼 4개 추가**
   - `endpoint_description` — 필터가 `BEST_MATCHING_PATTERN`으로 카탈로그를 조회해 채운다(예: `러닝 기록 저장`).
   - `result` — `SUCCESS` / `FAIL` (`status_code < 400` → SUCCESS). enum, `status_code`는 그대로 유지.
   - `caller` / `caller_id` — 로그인 후 호출이면 호출자 닉네임 + userId. JWT엔 닉네임이 없어, `JwtAuthenticationFilter`가 요청 속성에 userId를 심고 → **비동기 저장 스레드**에서 그 userId로 `users`를 1건 조회해 닉네임을 채운다(요청 스레드에 부하 없음, 항상 최신 닉네임). 로그인 전/비인증 호출은 둘 다 null.

### 결정 · 트레이드오프
- **닉네임을 JWT 클레임에 넣지 않았다.** 토큰이 30일이라 닉네임 변경 후 재로그인 전까지 옛 값이 찍힌다. 저장 시점 조회는 인덱스 PK 1건이고 이미 `@Async` 스레드라, 정확성을 택했다.
- **닉네임과 userId를 둘 다 저장.** 닉네임은 사람이 읽기 쉽고, userId는 닉네임 변경/중복에도 흔들리지 않는 추적키. 조회는 닉네임으로, 특정은 id로.
- **성공/실패는 HTTP 상태 기준(`< 400`).** 응답 본문의 `ApiResponse.success`까지 파싱하는 방법도 있으나 본문 포맷 의존성이 생기고, 상태코드+본문은 이미 저장돼 있어 불필요.
- **카탈로그는 매 기동 재구축.** 마이그레이션 스크립트 없이 코드가 곧 단일 출처. 다중 인스턴스가 아니라 경합 걱정 없음.

### 결과
- 신규/변경 테스트 통과: `ApiCallResultTest`(12), `ApiEndpointCatalogInitializerTest`(4), `ApiCallLogServiceTest`(3), `ApiCallLogFilterTest`(+4). 전체 250개 그린.
- `ddl-auto: update`라 배포 후 재시작 시 `api_endpoint` 테이블과 컬럼 4개가 자동 생성된다. 공개 API 스펙 변경 없음(내부 로깅) → `API_SPEC.md`·`index.html` 미변경.
- 운영 조회: `SELECT endpoint_description, result, caller, COUNT(*) FROM api_call_log GROUP BY 1,2,3;`

## 2026-09-01 — 러닝 기록 목록에 기간 전체 집계 추가

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/run-totals`, `GET /runs`, `RunTotals`

### 배경 / 문제
기간 필터를 넣고 나니 "그래서 8월에 얼마나 뛰었나"를 보여줄 값이 없었다. 목록에 오는 20건을 앱이 더해봐야 **스크롤할 때마다 숫자가 바뀌어** 화면 상단 요약으로 쓸 수 없다.

### 진행 / 해결
목록 조회와 **별개로** `COUNT` + `SUM` 집계 쿼리를 한 번 더 돌려, 커서 위치와 무관하게 그 기간 전체의 값을 응답에 함께 담는다.

```json
"totalCount": 35, "totalDistanceMeters": 128400
```

### 결정 · 트레이드오프
- **페이지 합이 아니라 기간 전체 합.** 앱이 원하는 건 "8월 35회 · 128.4km"라는 고정된 값이지, 지금 로드된 20건의 합이 아니다. 스크롤에 따라 변하는 숫자는 요약으로 쓸모가 없다.
- **집계를 매 페이지 호출마다 돌린다.** 첫 페이지에서만 주고 이후 생략하는 방법도 있지만, 앱이 "언제 값이 오는지"를 따로 알아야 해서 계약이 복잡해진다. 인덱스 있는 `SUM`이라 비용이 작아 매번 주는 쪽을 택했다.
- **단위는 미터.** `distanceMeters`와 통일. km 환산은 앱에서.
- **총 시간은 넣지 않았다.** 요청 범위가 아니었고, 필요해지면 같은 쿼리에 컬럼 하나 추가면 된다.
- `SUM`은 대상이 없으면 `null`이라 `COALESCE(SUM(...), 0)`으로 감쌌다. 기록이 0건이면 `0`이 나간다.

### 결과
- `GET /runs` 응답에 `totalCount`·`totalDistanceMeters` 추가. `period` 없이 부르면 전체 기록 기준.
- 테스트 2건 추가(페이지 크기와 무관함 검증, 0건일 때 0), 전체 227건 통과. 명세 2곳 갱신.

---

## 2026-09-01 — 관광지(Attraction) API 추가

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/attraction`, `GET /attractions`, `GET /attractions/courses/{sectionId}`, `GET /attractions/{contentId}`

### 배경 / 문제
공모전이 관광데이터 활용 주제인데, 정작 **관광지 자체를 다루는 API가 없었다.** 맛집(음식점)만 붙어 있었다. 코스 주변 관광지를 보여주면 "갈맷길을 달리며 부산을 본다"는 컨셉이 완성된다.

붙이기 전에 데이터부터 확인했다. 한국관광공사 KorService2에서 **부산 관광지는 140곳**(음식점 329, 부산 전체 668). 좌표는 140곳 전부 있고 WGS84라 변환이 필요 없다. 이미지는 126곳(90%)에 있다.

### 진행 / 해결
`attraction` 도메인을 새로 만들고 API 3개를 추가했다. 맛집 도메인 구조를 그대로 따랐다.

- `GET /attractions` — 부산 전체
- `GET /attractions/courses/{sectionId}?radius=2000` — 구간 경로 반경 내, 가까운 순
- `GET /attractions/{contentId}` — 상세(`detailCommon2` + `detailIntro2` 병합)

### 결정 · 트레이드오프
- **코스 매칭을 출발/도착점이 아니라 경로 전체 기준으로 했다.** 약국·주차장·목욕장·맛집은 "뛰기 전후에 들르는 곳"이라 출발/도착점 2km가 맞지만, **관광지는 러닝 중 지나치는 곳**이라 경로 중간에 있는 게 대부분이다. 실제로 계산해 보니 출발/도착점 기준은 140곳 중 **48곳(34%)**만 걸리고, 경로 기준은 **115곳(82%)**이 걸린다. 3-2 구간은 13건 → 33건으로 늘었다.
- **경로 매칭을 외부 호출 1회로 구현했다.** 경로 위 여러 지점에서 `locationBasedList2`를 부르면 한 요청에 호출이 수십 번 나간다. 대신 `areaBasedList2`로 부산 140건을 통째로 받아 **서버에서 `course_track` 좌표와 거리를 계산**한다. 140건 × 트랙 좌표(최대 1,668) = 23만 haversine으로 수 ms다. 점 대 점 최소거리라 선분 거리와 최대 5m 차이인데, 트랙 좌표 간격이 10m 안팎이라 무시할 수준이다.
- **DB 적재를 하지 않는다.** 한국관광공사 데이터는 공모전 취지상 적재하지 않고 실시간 호출한다(맛집·웰니스와 동일). 매 요청마다 140건을 받으므로 응답이 수백 ms대다 — 체감이 느리면 짧은 TTL 캐시가 다음 개선점이다.
- **`tel`을 응답에서 뺐다.** 목록 API(`areaBasedList2`)의 `tel`은 **140곳 전부 비어 있다.** 항상 null인 필드를 두면 프론트가 헛되이 기대한다. 전화번호는 상세의 `infoCenter`로 온다.
- **설정 키를 새로 만들지 않았다.** `attraction.base-url`은 맛집과 같은 KorService2 주소라 커밋되는 `application.yml`에 넣었고, 인증키는 `galmaetgil.service-key`를 재사용한다. **gitignore된 `application-prod.yml`을 건드리지 않아** 오늘 겪은 설정 누락 사고의 위험이 없다.

### 결과
- 구간별 관광지 수(2km): 평균 9.3건 · 중앙값 5건 · 최소 2건(8-1, 9-1) · 최대 33건(3-2). **빈 구간은 없다.**
- 편차가 크다 — 원도심·해운대(3-2, 2-1, 2-2, 4-1)는 20~33건, 외곽(8-1, 9-1)은 2건. 앱에서 목록 상한을 두는 게 좋다.
- 원본에 `주식회사감천아울` 같은 업체가 관광지로 등록돼 있다(노이즈). 이미지 없는 14곳에 대부분 몰려 있지만, 흰여울해안터널처럼 멀쩡한 곳도 섞여 있어 서버에서 거르지 않았다.
- 테스트 9건 추가, 전체 225건 통과. 명세 2곳 갱신.

---

## 2026-09-01 — 운영 장애: 설정 키 누락으로 기동 실패 (nmc)

**유형:** 이슈 | 상태: ✅ 복구 (⚠️ `nmc` 실제 값 채우기 남음)
**관련:** `PharmacyApiClient`, `application-prod.yml`, 배포 스킬

### 증상
러닝 기록 페이징 기능을 배포한 뒤 **운영 전체가 502**. `systemctl is-active`는 `active`로 보였지만 실제로는 **재시작 루프**(카운터 20)였다. 헬스체크·API 모두 무응답.

### 원인
배포한 jar 안의 `application-prod.yml`에 `nmc` 블록이 없어 스프링 기동이 실패했다.

```
Could not resolve placeholder 'nmc.base-url'
  → pharmacyApiClient → publicDataBatch → 컨텍스트 기동 실패 → 프로세스 종료
```

`PharmacyApiClient`가 `@Value("${nmc.base-url}")`를 **기본값 없이** 요구한다. 약국 API는 8/31에 다른 PC에서 추가된 기능이고, `application-prod.yml`은 **gitignore라 저장소로 전파되지 않아** 이쪽 PC의 yml에는 그 키가 없었다. 코드는 git으로 동기화되는데 설정은 안 되는 구조다. 8/27 카카오 사고와 같은 뿌리인데, 그때는 `${kakao.admin-key:}`처럼 기본값이 있어 **조용히** 깨졌고 이번엔 기본값이 없어 **기동 자체가** 실패했다.

**막을 수 있었던 사고다.** 8/31에 배포 스킬의 키 검사가 `nmc` 포함으로 갱신돼 있었는데, 배포 시 **스킬 파일을 다시 읽지 않고 8/27자 키 목록을 기억으로 타이핑해** 검사했다. 그 목록에 `nmc`가 없어 통과했다.

복구도 지연됐다. 배포가 `~/popo-run.jar`에 **덮어쓰는 방식**이라 이전(정상) jar이 사라졌고, `nmc` 값이 남아 있는 곳이 다른 PC의 gitignore 파일뿐이었다.

### 해결
1. **응급 복구** — `nmc` 값을 빈 문자열로 넣어 배포. `refreshQuietly`가 배치 실패를 격리하고 약국 테이블은 이미 적재돼 있어, **약국 API만 죽고 나머지는 전부 정상**. 전체 장애보다 낫다고 판단.
2. **키 검사를 코드에서 유도하도록 변경** — 사람이 관리하는 목록은 낡는다. 이제 `@Value("${...}")` 중 **기본값 없는 것**을 코드에서 긁어 yml과 대조한다. 새 키가 생겨도 목록을 고칠 필요가 없다.
3. **`application-prod.yml.example`을 git에 추가** — 값 없이 키 이름만. 새 키가 저장소를 통해 다른 PC로 전파된다.
4. **배포 전 jar 백업 + 롤백 절차** — `cp ~/popo-run.jar ~/popo-run.jar.bak`. 이번에 롤백 수단이 없다는 게 그대로 드러났다.

### 결과
- 복구 후 헬스체크 정상, 재시작 카운터 0.
- 이번 배포분(페이징·기간 필터)을 운영에서 직접 검증: 테스트 계정으로 기록 3건을 넣어 `size`/`cursor`/`period` 세 형식과 `hasNext`·`nextCursor`를 확인하고 삭제했다. **Mockito 테스트로는 실행되지 않던 JPQL(`:param IS NULL`)이 실제 MariaDB에서 정상 동작함을 확인.**
- ⚠️ **남은 일:** `nmc.base-url`·`nmc.service-key`에 실제 값을 채워 재배포해야 약국 API가 살아난다.

---

## 2026-09-01 — 러닝 기록 목록에 무한 스크롤 + 기간 필터 추가

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/run-list-paging`, `GET /runs`, `RunPeriod`, `RunPageResponse`

### 배경 / 문제
`GET /runs`가 내 기록을 **전부 한 번에** 반환하고 있었다. 기록이 쌓일수록 응답이 무거워지고, 앱의 기록 화면에서 "이번 주 / 이번 달 / 올해"를 보려면 전부 받아 클라이언트가 걸러야 했다.

### 진행 / 해결
- **커서 기반 무한 스크롤(기본 20개)** — 이미 `GET /notifications`가 쓰던 방식(`cursor`·`size` → `runs`·`nextCursor`·`hasNext`)을 그대로 맞췄다. 프론트가 페이징 패턴을 두 개 배울 필요가 없다. `size+1`건을 가져와 `hasNext`를 판단하고 초과분을 잘라내는 것도 동일(별도 count 쿼리 회피).
- **기간 필터 `period`** — 앱이 보내는 세 형식을 `RunPeriod`가 조회 범위로 바꾼다: `2026`(연) · `202608`(월) · `20260823~20260830`(기간). 생략하면 전체.

### 결정 · 트레이드오프
- **커서를 시작 시각과 함께 비교한다.** 목록 정렬이 `startedAt` 순인데 커서를 `runId`만으로 자르면 같은 시각의 기록이 건너뛰일 수 있다. 커서로 받은 `runId`의 기록을 먼저 찾아 그 `startedAt`까지 조건에 넣는 방식으로, **클라이언트가 넘기는 값은 알림 API와 똑같이 커서 하나**로 유지했다. 정렬을 `id` 순으로 바꾸는 안은 과거 러닝을 나중에 저장하는 경우 순서가 달라져 배제했다.
- **기간을 파라미터 하나(`period`)로 받는다.** `from`/`to` 두 개로 나누는 안(서버 파싱 분기가 사라지고 임의 구간 확장이 자유로움)도 검토했으나, **앱의 탭 하나당 값 하나**라는 단순함을 택했다. 프론트 미확정 상태에서 사용자가 `period`로 결정.
- **종료일 다음 날 0시를 끝으로 잡는다.** `20260823~20260830`에서 8/30 당일 기록이 빠지지 않게 하기 위함. 양끝 날짜 포함이 앱의 기대와 일치한다.
- **조합마다 리포지토리 메서드를 두지 않고 한 쿼리로.** 기간·커서가 각각 있고 없어 4가지 조합이 되는데, `:param IS NULL OR ...` 형태의 `@Query` 하나로 처리했다.

### 결과
- `GET /runs?period=202608&cursor=1&size=20` 형태로 동작. 테스트 15건 추가(기간 파싱 9종 + 페이징 6종), 전체 216건 통과.
- **⚠️ Breaking change** — 응답이 배열에서 객체로 바뀌었다(`data[]` → `data.runs[]`). 명세 두 곳에 경고를 넣었다.
- 기간 필터가 없을 때 `null`을 넘기는 JPQL은 단위 테스트가 전부 Mockito 기반이라 쿼리가 실행되지 않아, **배포 후 실제 호출로 검증**했다.

---

## 2026-09-01 — API 호출 이력: 호출 IP 수집 정상화 + 30일 보관 배치

**유형:** 이슈 | 상태: ✅ 완료
**관련:** `feature/apilog-ip-retention`, `ApiCallLogFilter`, `ApiCallLogCleanupBatch`, Nginx 설정

### 배경 / 문제
"API 호출 로그 적재가 정상 동작하나" 점검에서 두 가지가 나왔다.

**① 호출 IP가 전부 `127.0.0.1`이었다.** 13만 9천 건 중 **13만 2천 건(94%)**이 그랬다.

원인은 앱과 Nginx의 **헤더 불일치**였다. 앱은 `X-Forwarded-For`를 보는데, Nginx 설정에는 그 헤더가 없었다.

```nginx
proxy_set_header X-Real-IP $remote_addr;        # 이건 있고
proxy_set_header X-Forwarded-Proto $scheme;
# X-Forwarded-For 없음                           ← 앱이 찾는 건 이것
```

그래서 앱이 `getRemoteAddr()`로 떨어졌고, 그 값은 **Nginx 자신의 주소**다. 나머지 6%(외국 IP)는 Nginx를 거치지 않고 8080으로 직접 들어온 스캐너였다 — 즉 **정상 앱 트래픽은 단 한 건도 실제 IP가 남지 않았다.**

**② 보관기간·삭제 배치가 없었다.** 2026-06-25부터 14만 건이 무기한 쌓이는 중이었다.

### 진행 / 해결
- **Nginx**에 `proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;` 추가 (재배포 없이 `reload`)
- **앱에 `X-Real-IP` 폴백** 추가 — Nginx가 이미 보내고 있던 헤더라, 설정이 다시 빠져도 IP를 잃지 않는다
- **`ApiCallLogCleanupBatch`** — 매일 04:40(KST) 30일 경과분 삭제

### 결정 · 트레이드오프
- **IP를 "제대로 수집"할지 "아예 안 모을지"부터 정했다.** 지금은 `127.0.0.1`이라 역설적으로 개인정보 부담이 없는 상태였고, 고치는 순간 진짜 개인정보를 수집하기 시작하는 것이라 그냥 고칠 일이 아니었다. 이상 트래픽 추적·어뷰징 대응 용도가 필요하다는 판단으로 **수집하되 방침 명시와 보관기간을 세트로** 가기로 했다.
- **순서를 배치 먼저, Nginx 나중으로 잡았다.** Nginx를 먼저 고치면 삭제 배치가 없는 상태에서 실제 IP가 쌓인다. 보관 장치를 배포한 뒤에 수집을 시작했다.
- **벌크 삭제 쿼리를 직접 썼다.** 파생 쿼리(`deleteByRequestTimeBefore`)는 대상 엔티티를 전부 조회한 뒤 한 건씩 지운다. 첫 실행에서 13만 건을 지워야 해 `@Modifying` 벌크 DELETE로 갔다.
- **헤더 두 개를 모두 본다.** `X-Forwarded-For`가 표준이라 우선이고, 없으면 `X-Real-IP`. 이번 사고가 정확히 "한쪽만 보다가 값을 통째로 잃은" 경우라 폴백을 뒀다.

### 결과
- 배포 후 실제 IP가 기록되는 것을 확인(아래 "결과 확인"), 이전 `127.0.0.1` 기록은 30일 뒤 배치가 정리한다.
- 테스트 4건 추가(XFF 우선·X-Real-IP 폴백·둘 다 없을 때·보관기간 경계), 전체 **195건 통과**.
- `OPS_GUIDE.md`에 **"API 호출 이력"** 절 추가 — 적재 범위·마스킹·보관기간·Nginx 헤더 설정과 확인 명령.
- 점검 중 확인된 사실: `/auth/**` 요청 본문 마스킹은 **정상 동작 중**이었다(`***masked***`). `accessToken`이 담긴 8건은 우리 API가 아니라 `/proxy`·`/fetch`를 노린 **스캐너 탐침**이었다.
- ⚠️ 남은 것: **응답 본문에 개인정보가 남는다**(`GET /users/me` 응답의 닉네임·이름·이메일). IP가 정상 수집되면서 결합 식별성이 올라갔다. `BACKLOG`에 별도 항목으로 남겼다.

---

## 2026-08-31 — 디바이스 정보를 로그인에서 분리 (푸시용 upsert API)

**유형:** 리팩토링 | 상태: ✅ 완료
**관련:** `feature/device-api`, `PUT /users/me/device`, `POST /auth/kakao`

### 배경 / 문제
푸시용 디바이스 토큰을 `POST /auth/kakao` 요청에 얹어 받고 있었다. 이 구조에는 문제가 하나 있다 — **로그인할 때만 갱신된다.**

FCM 토큰은 앱 재설치·앱 데이터 삭제·장기 미사용으로 **수시로 바뀐다.** 그런데 로그인은 JWT가 살아 있는 동안 다시 부를 일이 없다. 토큰이 재발급돼도 서버는 모르고, **죽은 토큰으로 푸시를 보내게 된다.** 인증과 디바이스 등록은 생명주기가 달라서 같은 요청에 묶을 이유가 없었다.

### 진행 / 해결
`PUT /users/me/device`로 분리했다. 없으면 insert, 있으면 update하는 upsert다.

- `POST /auth/kakao`에서 `deviceToken`·`deviceOs` **제거** — `AuthService`에서 `DeviceRepository` 의존성도 함께 사라졌다
- 응답에 `created`(신규 등록인지 갱신인지)를 담아 앱이 결과를 구분할 수 있게 했다

**필드를 지워도 깨지는 앱이 없다.** 운영 `devices` 테이블이 **0건**이라 앱이 이 필드를 한 번도 보낸 적이 없음을 확인했다.

### 결정 · 트레이드오프
- **`PUT`을 썼다.** upsert는 "이 회원의 디바이스를 이 상태로 만들어라"라서 멱등하다. 같은 요청을 두 번 보내도 결과가 같으므로 `POST`보다 `PUT`이 맞다.
- **회원당 한 대만 보관하는 기존 정책을 유지했다.** `findByUserId`가 `Optional`이라 폰과 태블릿을 같이 쓰면 마지막 기기만 남는다. 여러 기기를 지원하려면 토큰 단위로 행을 나눠야 하는데, 지금 그런 요구가 없어 **요청받은 upsert 동작 그대로** 뒀다.
- **응답에 토큰을 되돌려주지 않는다.** 앱이 방금 보낸 값이라 알려줄 이유가 없고, 응답·로그에 토큰이 한 번 더 노출될 뿐이다.
- **로그인이 디바이스를 건드리지 않는다는 것 자체를 테스트로 고정했다**(`verifyNoInteractions`). 나중에 누가 편의상 로그인에 다시 끼워 넣으면 테스트가 잡는다.

### 결과
- 테스트 4건(신규 등록·갱신·404·로그인 무간섭), 전체 **184건 통과**.
- 명세 2곳 동기화 — 로그인 요청에서 두 필드를 빼고, 새 API에 **"토큰이 재발급될 때마다 호출하라"**는 지침을 명시했다.
- ⚠️ **서버는 여전히 푸시를 보내지 않는다.** 토큰을 모으는 자리만 제대로 만든 것이고, FCM 발송 연동은 미구현이다. 명세에도 그렇게 적었다.

---

## 2026-08-31 — 닉네임 중복 불가 + 중복 확인 API

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/nickname-unique`, `GET /users/nickname/check`, `PATCH /users/me`, `User`

### 배경 / 문제
닉네임 중복 확인 API 요청을 받고 현재 상태를 보니, **닉네임에 유니크 제약이 없었다.**

- 가입 시 카카오 닉네임을 그대로 저장 (없으면 `포포러너1234`)
- `PATCH /users/me`에 중복 검사 없음

이 상태에서 확인 API만 만들면 **반쪽짜리**가 된다. "사용 가능합니다"라고 답해놓고 저장할 때 검사를 안 하면, 확인을 건너뛰고 `PATCH`를 직접 호출하거나 두 사람이 동시에 같은 닉네임을 넣으면 그냥 중복이 만들어진다. **확인 API는 UX용이고 진짜 방어는 저장 시점**에 있어야 한다.

### 진행 / 해결
세 겹으로 막았다.

1. **`GET /users/nickname/check`** — 확인 버튼용 (UX)
2. **`PATCH /users/me`에서 검사** — 남이 쓰면 409 (애플리케이션 방어)
3. **`users.nickname` DB 유니크 제약** — 동시 요청까지 (최종 방어선)

**대소문자는 공짜로 해결됐다.** 운영 DB의 `nickname` 콜레이션이 `utf8mb4_unicode_ci`라 유니크 인덱스와 조회가 이미 대소문자를 구분하지 않는다. 쿼리에 `LOWER()`를 넣으면 오히려 인덱스를 못 타므로 쓰지 않았다. 앱에서는 **trim만** 처리한다.

### 결정 · 트레이드오프
- **가입 시 겹치면 숫자를 붙여 비켜간다.** 닉네임이 유니크해지면 흔한 카카오 닉네임(예: `홍길동`)으로 두 번째 가입자가 막힌다. 가입을 실패시킬 일은 아니라 `홍길동3847` 형태로 자동 보정하고, 온보딩에서 사용자가 바꾸게 했다. 대안(가입 시엔 중복 허용)은 **DB 유니크 제약 자체를 못 걸게 되어** 3번 방어선이 통째로 사라진다.
- **확인 API는 "참고용"임을 명세에 못 박았다.** 확인과 저장 사이에 남이 가져갈 수 있어 `PATCH`가 409로 실패할 수 있다. 앱이 확인만 믿고 실패 처리를 안 하면 사용자가 이유를 모른 채 막힌다. 이 한계를 숨기지 않고 적었다.
- **내 닉네임을 확인하면 "사용 가능"이다.** 수정 화면에서 닉네임을 안 바꾸고 확인 버튼을 눌렀을 때 "중복입니다"가 뜨면 이상하다. `existsByNicknameAndIdNot`으로 자기 자신은 제외한다.
- **응답에 다듬은 닉네임을 함께 준다.** `available`만 주면 앱은 자기가 보낸 값이 어떻게 저장될지 모른다. `" 러너 "`를 확인했을 때 `"러너"`로 저장된다는 걸 응답으로 알려준다.

### 결과
- 운영 DB는 3명 / 고유 닉네임 3개라 **유니크 제약을 걸어도 충돌이 없다**(사전 확인).
- ⚠️ **배포 후 확인해보니 유니크 인덱스가 생성되지 않았다.** `ddl-auto: update`는 컬럼은 추가하지만 **기존 컬럼에 유니크 제약은 붙이지 않는다.** 엔티티에 `unique = true`를 넣어도 조용히 무시돼서, 3중 방어 중 DB 층만 빠진 채로 배포된 상태였다. `ALTER TABLE users ADD CONSTRAINT uk_users_nickname UNIQUE (nickname)`로 수동 적용하고, 대소문자만 다른 값을 넣어 `ERROR 1062`로 거부되는 것까지 확인했다. 같은 함정을 다시 밟지 않도록 `OPS_GUIDE.md`에 **"ddl-auto가 해주지 않는 스키마 변경"** 절을 추가했다.
- 테스트 7건 추가(중복 409 · trim · 확인 API 3 · 가입 자동 보정 2), 전체 **188건 통과**.
- 명세 2곳 동기화 — 에러 코드 표에 409 추가, 닉네임 규칙(대소문자·공백·자기 자신)과 가입 자동 보정을 명시.

---

## 2026-08-31 — 스탬프를 반복 획득으로 변경 (횟수 카운팅)

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/stamp-count`, `UserStamp`, `POST /runs`, `GET /stamps`

### 배경 / 문제
스탬프를 **한 번만 획득**하도록 만들었는데, 기획이 바뀌었다. NRC(나이키 런 클럽) "달성 기록" 화면처럼 **뱃지명 · N회 · 최근 획득일**로 보여주기로 했다.

```
3회 연속 기록      28회 · 2026. 8. 30.
Just Do It. Sunday 5K   10회 · 2026. 8. 30.
```

기존 구조로는 두 번째 완주부터 아무 일도 일어나지 않아서, 같은 코스를 반복해 뛰는 사용자에게 줄 게 없었다.

### 진행 / 해결
`user_stamp`에 `acquired_count`를 추가하고, 재획득 시 **행을 늘리지 않고 횟수를 올리도록** 바꿨다.

- 첫 획득 → 행 생성, `count = 1`
- 재획득 → `count++`, `runId`·`acquiredAt`을 최신으로 갱신
- 응답(`GET /stamps`, 저장 응답)에 `count` 추가. 미획득은 `count = 0`

`POST /runs`의 응답 필드명도 **`newStamps` → `acquiredStamps`**로 바꿨다. "최초 획득분만 담는다"는 뜻으로 붙인 이름인데 이제 매번 담기므로 이름이 거짓말이 된다.

### 결정 · 트레이드오프
- **획득할 때마다 행을 만들지 않고 한 행에서 센다.** 개별 획득 시점을 다 남기면 "5회"를 구하는 데 집계가 필요하고 행도 계속 늘어난다. 화면이 요구하는 건 **횟수와 최근 획득일**뿐이다. 개별 이력이 필요해지면 `running_record.completed`로 되짚을 수 있어 정보가 사라지지도 않는다.
- **`acquiredAt`을 최초가 아니라 최근으로 뒀다.** 사용자가 지시한 대로다. 첫 획득일을 따로 남길 수도 있었지만(`firstAcquiredAt`), 화면이 최근 날짜만 쓰므로 지금 필요 없는 컬럼이다. 나중에 "첫 완주 기념" 같은 게 생기면 그때 추가한다.
- **재획득에도 알림을 보낸다.** 다만 5회째에 "새 스탬프를 획득했습니다"는 틀린 말이라, 첫 획득과 재획득의 제목을 나누고 본문에 `2-2 구간 완주 · 5회`처럼 횟수를 넣었다. 같은 코스를 매일 뛰면 알림이 매일 오는데, "완주할 때마다 획득"이 기획 의도라 그에 맞췄다 — 시끄럽다는 피드백이 오면 재획득 알림만 끄면 된다.
- **필드명을 바꿔 앱에 영향을 준다.** `newStamps`를 그대로 두면 이름과 동작이 어긋나 나중에 더 헷갈린다. 프론트에 오늘 공유한 필드라 **바꾸려면 지금이 가장 싸다**고 판단했다.

### 결과
- `user_stamp`에 `acquired_count` 컬럼 추가. 운영 테이블이 **0건**이라 마이그레이션 이슈가 없다(배포 당일이라 아직 완주 기록이 없음).
- 테스트: 지급 로직 2건을 반복 획득 기준으로 재작성(`첫_완주면_횟수_1로_행을_만들고_알림을_보낸다`, `재완주하면_횟수가_올라가고_최근_획득_정보가_갱신된다`), 러닝 연동에 재완주 케이스 1건 추가. 전체 **181건 통과**.
- 명세 2곳 동기화. `POST /runs` 응답 필드명 변경을 변경 이력에 명시했다.

---

## 2026-08-31 — 목욕장 API + EPSG:5174 좌표 변환 (실측 검증)

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/bath`, `GET /baths/courses/{sectionId}`, `TmConverter`, `bath`·`bath_section` 테이블

### 배경 / 문제
"러닝 후 회복" 컨셉으로 목욕탕·찜질방을 붙이려 했는데, **쓸 만한 데이터를 찾는 것부터가 문제**였다. 후보를 전부 실제로 호출해 봤다.

| 소스 | 부산 |
|---|---|
| 한국관광공사 웰니스 (이미 연동됨) | **전 구간 매칭 4건** |
| 한국관광공사 KorService2 온천/욕장/스파(`cat3=A02020300`) | **2건** |
| **행정안전부 생활_목욕장업** | **영업중 643건** |

관광공사 계열은 큐레이션 데이터라(웰니스는 **전국이 170건**뿐) 실용성이 없었다. 행안부가 유일한 선택지였는데, 약국 때 배제했던 이유를 그대로 갖고 있었다 — **좌표계가 EPSG:5174**이고 **영업시간이 없다.**

다만 약국과 상황이 달랐다. 약국은 국립중앙의료원이라는 더 나은 대안이 있었지만, 목욕장은 **대안이 2~4건**이다. "불편하지만 유일한 소스"라 감수할 값어치가 있다고 판단했다.

### 진행 / 해결
착수 전에 **좌표 변환이 실제로 정확한지부터 검증**했다. 변환은 틀려도 티가 안 나서(300m 어긋나도 지도에서 그럴듯하다) 근거 없이 넘어가면 나중에 못 잡는다.

**검증 방법 — 약국을 정답지로 썼다.** 부산 약국은 두 기관이 같은 업소를 서로 다른 좌표계로 제공한다: 행안부는 TM(EPSG:5174), 국립중앙의료원은 WGS84. 이름으로 1:1 매칭되는 **318쌍**을 뽑아 채점했다.

| 데이텀 파라미터 | 오차 중앙값 |
|---|---|
| 미적용 (TM 역투영만) | **347.8m** |
| `(-145.907, 505.034, 685.756)` | 4.6m |
| **`(-146.43, 507.89, 681.46)`** ← 채택 | **4.3m** |
| `(-115.80, 474.99, 674.11)` | 18.1m |

최종 분포는 p50 4.2m · p75 9.9m · p90 61.5m, **10m 이내 75% / 100m 이내 92.5%**.

꼬리 오차는 변환 탓이 아니다 — 변환식이 틀렸다면 데이텀 미적용 때처럼 **모든 점이 일정하게 밀린다.** 75%가 10m 안에 들어오고 일부만 튀는 건 동명 업소 오매칭이나 두 기관의 지오코딩 기준 차이다.

### 결정 · 트레이드오프
- **`proj4j`를 쓰지 않고 직접 구현했다.** 라이브러리를 써도 EPSG:5174의 `towgs84` 파라미터를 직접 지정해야 하고 **그게 맞는지 어차피 검증해야 한다** — 그 검증을 이미 마쳤으므로 의존성만 늘어난다. 변환식은 60줄이고, 기상청 격자 변환(`GridConverter`)도 같은 방식으로 직접 구현돼 있다.
- **검증에 쓴 좌표쌍을 테스트에 박아뒀다.** `TmConverterTest`에 오차 1m 미만이었던 5쌍을 넣어, 변환식이나 데이텀 파라미터를 건드리면 테스트가 먼저 깨지게 했다. 실측 데이터가 없으면 이런 테스트는 "내가 짠 코드로 내가 짠 코드를 검증"하는 순환이 된다.
- **좌표는 적재 시 한 번만 변환한다.** 조회 때마다 변환하면 640건 × 요청마다 삼각함수를 돌린다. 변환 결과만 저장하고 원본 TM은 버렸다.
- **영업시간은 아예 필드를 만들지 않았다.** 원본에 없는 걸 `null` 컬럼으로 두면 "언젠가 채워지겠지"가 된다. 대신 명세 두 곳에 **"영업시간을 표시할 수 없으니 방문 전 전화 확인을 안내하라"**고 적었다.
- **영업중(`SALS_STTS_CD=01`)만 적재한다.** 부산 전체 1,217건 중 절반이 폐업이다. 폐업한 목욕탕을 지도에 찍을 이유가 없다.
- **페이지를 순회한다.** 이 API는 **페이지당 100건이 상한**이라(약국 NMC는 3,000건이 한 번에 왔다) 기존 클라이언트들과 달리 반복 호출한다. 폭주 방지로 30페이지 상한을 두고, 걸리면 경고 로그를 남긴다.

### 결과
- `GET /baths/courses/{sectionId}` — 구간별 목욕장. 업태와 **찜질시설 보유 여부**(`sweatRoom`)를 함께 준다.
- 적재 640건(643건 중 좌표 없음 2 · 범위 밖 1 제외), 구간당 **평균 26곳 · 최대 63곳(3-2) · 최소 0곳(5-3 가덕도)**. 약국(평균 64)보다 밀도가 적당하다.
- 테스트 7건 추가(변환 정확도 2 · 조회 1 · 적재 4), 전체 **181건 통과**.
- 조사 중 **웰니스 API가 사실상 비어 있다는 것**을 확인했다(전 구간 4건). 데이터 자체가 전국 170건이라 반경을 늘려도 해결되지 않는다 — 별도 판단 필요.

---

## 2026-08-31 — 약국 API (구간 주변 약국 + 요일별 영업시간)

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/pharmacy`, `GET /pharmacies/courses/{sectionId}`, `pharmacy`·`pharmacy_section` 테이블

### 배경 / 문제
러닝 중 필요한 편의시설로 약국을 추가하기로 했다. 처음 후보는 **행정안전부 「건강_약국 조회서비스」**였는데, 실제로 호출해 보니 두 가지가 걸렸다.

1. **좌표계가 EPSG:5174**(Bessel 중부원점TM)다. 우리는 위경도를 쓰므로 변환이 필요한데, Bessel→WGS84 데이텀 변환까지 들어가야 해서 `proj4j` 같은 의존성이 붙는다. 기존 `GridConverter`는 기상청 격자(Lambert)용이라 재사용할 수 없다.
2. **영업시간 필드가 아예 없다.** 인허가 정보라 `영업/정상` 여부만 있다. 러너에게 필요한 건 "지금 문 연 약국"인데 그걸 못 알려준다.

부산 데이터는 4,349건(영업중 1,746건), 좌표 결측 2% 수준으로 양은 충분했지만 위 두 가지가 결정적이었다.

### 진행 / 해결
대안으로 **국립중앙의료원 「전국 약국정보 조회서비스」**를 검증했다. 활용신청 후 실제 응답을 받아 부산 1,709건을 전수 확인했다.

| 항목 | 행안부 | 국립중앙의료원 |
|---|---|---|
| 좌표 | EPSG:5174 → 변환 필요 | **WGS84 그대로** |
| 좌표 결측 | 2% | **0%** (1,709건 전부, 부산 범위 밖 0건) |
| 영업시간 | 없음 | 요일별 제공 |
| 부산 필터 | 주소 LIKE | `Q0=부산광역시` 전용 파라미터 |

두 소스의 부산 건수가 1,746 대 1,709로 거의 일치해 서로 교차 검증도 됐다. **국립중앙의료원으로 확정**했고, 그 결과 좌표 변환 코드가 통째로 사라졌다.

구조는 주차장을 그대로 따랐다 — DB 적재 후 서빙, 구간 매칭은 적재 시 계산해 `pharmacy_section`에 저장. `CourseSectionMatcher`(출발/도착점 2km)를 그대로 재사용해 매칭 코드는 새로 쓴 게 없다.

### 결정 · 트레이드오프
- **영업시간을 요일별 컬럼 16개로 펼쳤다.** 원본이 `dutyTime1s`~`dutyTime8c` 형태라 그대로 받는 게 가장 단순하다. `@Embeddable BusinessHour`로 시작·종료를 묶어 8개 필드로 정리했다. 별도 테이블로 뺄 수도 있지만 요일 수가 고정 8개라 조인만 늘어난다.
- **"휴무"와 "정보 없음"을 구분하지 않는다 — 구분할 수 없기 때문이다.** 원본이 휴무를 명시하지 않고 필드를 그냥 비워 보낸다. 그래서 응답에서 **정보가 없는 요일은 키 자체를 뺐다.** `null`로 채우면 앱이 "쉰다"로 읽기 쉽고, 실제로 여는 약국인데 닫혔다고 안내하면 사용자가 헛걸음한다. 명세 두 곳에 이 주의를 명시했다. (부산 기준 평일 99% · 토 94% · **일 19% · 공휴일 24%**)
- **좌표 없는 약국은 적재하지 않는다.** 주차장은 좌표가 없어도 주소만으로 쓸모가 있어 전부 적재했지만, 약국은 지도 핀 용도라 좌표가 없으면 쓸 데가 없다. 부산 범위(위도 34.5~35.6, 경도 128.5~129.6) 밖도 같이 거른다.
- **한 번에 3,000건을 받는다.** 부산이 1,709건이라 페이지 순회가 필요 없다. 다만 데이터가 늘어 잘리면 조용히 누락되므로, `totalCount > 받은 건수`면 경고 로그를 남긴다.
- **반경은 2km — 기존과 동일하게 두되, 결과 수는 문제로 남겨둔다.** 실제 데이터로 재보니 구간당 **평균 64개, 최대 136개**(3-2 부산진시장~영도)가 잡힌다. 지도에 한 번에 뿌리기엔 많다. 다만 반경을 줄이면 외곽 구간이 더 비게 된다(5-3 가덕도는 2km에서도 **0개**, 5-2는 4개). 밀도 편차가 커서 단일 반경으로는 해결되지 않는 문제라, 화면 시안을 보고 정하기로 하고 이번엔 기존 기준을 유지했다.

### 결과
- `GET /pharmacies/courses/{sectionId}` — 구간별 약국(영업시간 포함). 없는 구간은 404가 아니라 빈 배열(편의시설과 동일).
- `PublicDataBatch`에 연결 — 기동 시(비어 있으면) + 매일 05시 갱신.
- 테스트 7건 추가(조회 2·적재 3·영업시간 파싱 2), 전체 **174건 통과**.
- `ddl-auto: update`라 배포 후 재시작 시 `pharmacy`·`pharmacy_section` 테이블이 자동 생성된다.
- 인증키는 기존 갈맷길 키와 **다른 키**라 `nmc.service-key`로 분리했다(gitignore된 yml).

---

## 2026-08-31 — 갈맷길 구간 완주 스탬프

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/stamp`, `POST /runs`, `GET /stamps`, `stamp`·`user_stamp` 테이블

### 배경 / 문제
Phase 5 잔여 기능인 스탬프를 착수했다. 먼저 **무엇을 스탬프로 삼을지**를 정해야 했는데, 후보 세 가지를 데이터로 검증하면서 결론이 바뀌었다.

**① 실제 갈맷길 인증대 위치.** GPX에 인증대 웨이포인트가 들어 있어 이걸 쓰려 했으나, 23개 코스 중 **3개 파일에만** 있었다(중복 포함 12개). 단독 소스로는 못 쓴다.

**② 구간 시작·종점.** 23개 구간의 track 양 끝 46개를 400m로 묶으니 **21개 지점**으로 수렴했다(구간이 이어져 있어서). 그리고 이 21개가 GPX의 실제 인증대 좌표와 **1~17m 안에서 일치**했다 — 구간 경계가 곧 인증대였다. 좌표를 새로 구할 필요가 없다는 뜻이라 유력했다.

**③ `routeDetail`의 경유지 100여 곳.** 이름과 구간 거리는 있는데 **좌표가 없다.** 거리로 track 위 위치를 역산할 수 있는지 23개 구간을 계산해 봤더니, 13개는 오차 ±3% 이내였지만 `1-2`는 **실측 13.85km 대 문서 합 16.00km(+15.5%)**로 벌어졌다. 공공데이터의 구간 거리가 반올림값이라 누적되면서 어긋난다(8/27 코스 거리 항목과 같은 원인). 이 오차로 경유지를 찍으면 스탬프가 수백 m~1km씩 밀린다.

여기서 **더 근본적인 문제**가 드러났다. 구간 평균 거리가 **11.9km**(7.3~15.1km)다. 위치 스탬프를 구간 단위로 걸면 일반 러너는 하나도 못 딴다.

### 진행 / 해결
논의 끝에 위치 기반을 접고 **구간 완주 뱃지 하나로 시작**하기로 했다. 위치 판정을 버리니 스탬프에 **좌표 자체가 필요 없어져** 위의 오차 문제가 통째로 사라졌다.

- `POST /runs`에 `completed`(Boolean, 선택) 추가 → `sectionId`가 있고 `true`면 그 구간의 완주 스탬프 지급
- 저장 응답의 `newStamps`로 이 러닝에서 **새로 딴** 스탬프를 함께 반환 (이미 가진 것은 제외)
- `GET /stamps` — 전체 스탬프 + 내 획득 여부(미획득 포함, 스탬프북 화면용)
- 마스터는 코스 데이터에서 파생 생성. `code`(`COMPLETION:1-1`)가 자연키라 배치가 매일 돌아도 중복이 안 생긴다
- 획득 시 `NotificationType.STAMP` 알림 1건 — enum만 있고 비어 있던 자리를 채웠다

### 결정 · 트레이드오프
- **완주 판정을 서버가 하지 않고 앱이 보낸 값을 신뢰한다.** 서버가 거리로 추측하려면 "실측의 90% 이상" 같은 임계값이 필요한데 그 90%를 뒷받침할 근거가 없다. 게다가 GPS 드리프트·일시정지 때문에 15.14km 구간을 완주해도 14.8km로 찍히면 뱃지를 못 받는다. 코스 진행도는 **앱이 이미 추적하고 있다**(코스 이탈·1km 남음 알림을 앱이 직접 띄운다). 아는 쪽이 답을 주는 게 맞다. 조작 가능성은 남지만 `splitPaces` 때 정한 "정확성 책임은 앱에 있다"와 같은 선이다.
- **획득 이력이 구간이 아니라 스탬프 ID를 참조한다.** `user_stamp`에 `section_id`를 박으면 구간과 무관한 스탬프(누적 거리·연속 출석 등)를 넣을 때 테이블을 갈아야 한다. `stamp_id`만 두고 종류는 `stamp.type`으로 나누면 이력 테이블은 그대로 간다. 공지·이벤트를 `NoticeType` 하나로 묶은 것과 같은 방식이다.
- **3km 단위 스탬프는 넣지 않았다.** 구간별 `floor(거리/3km)`로 계산하면 77개 + 완주 23개 = 100개가 나오고, 좌표도 우리 track에서 뽑으니 정확하다. 진입 장벽 문제도 풀린다. 다만 이번엔 완주만 하기로 해서 **`type`으로 자리만 열어두고** 실제 생성은 하지 않았다.
- **저장 응답에 `newStamps`를 실었다 — 단, 최초 획득분만.** 처음에는 `POST /runs`가 7/21에 **의도적으로 `runId`만 반환하도록 축소**된 API라 담지 않았다. 앱이 `completed: true`를 보냈으니 완주 사실은 이미 안다는 이유였는데, **완주했다는 것과 스탬프를 새로 땄다는 것은 다르다.** 같은 구간을 두 번째 완주하면 스탬프가 안 생기는데, 이걸 앱이 알려면 저장 직후 `GET /stamps`를 한 번 더 불러 대조해야 한다. 서버는 이미 아는 답을 갖고 있으니 돌려주는 게 맞다. 대신 **보유 스탬프 전체를 싣지는 않는다** — 완료 화면은 "방금 딴 것"만 축하하면 되고, 목록은 스탬프북의 일이다. 7/21 결정의 취지(요청값 에코를 걷어낸다)는 그대로 지켜진다.
- **`newStamps`를 단일 객체가 아니라 배열로 뒀다.** 지금은 완주 스탬프뿐이라 최대 1개지만, 3km 스탬프 같은 게 붙으면 한 러닝에서 여러 개가 나온다. 그때 `newStamp` → `newStamps`로 바꾸면 앱이 깨지므로 처음부터 배열로 시작했다. 없으면 `null`이 아니라 **빈 배열**이라 앱이 분기 없이 순회할 수 있다.
- **테스트 코스(T-1·T-2)를 걸러내지 않았다.** 코스 목록에 그대로 노출되는 것들이라 스탬프도 똑같이 생긴다. 제출 전 테스트 코스를 지우면 함께 사라지므로 예외 처리를 따로 두지 않았다(`BACKLOG` 제거 항목에 묶여 있음).

### 결과
- 스탬프 마스터는 코스 수만큼 생성(현재 테스트 코스 포함 25개, 제출 시 23개).
- 회원 탈퇴 시 `user_stamp`도 함께 삭제하도록 연결 — 개인정보 완전 삭제 원칙에 맞춤.
- 테스트 12건 추가(마스터 동기화 3·지급 3·조회 1·러닝 연동 4, 탈퇴 정리 검증 1), 전체 **167건 통과**.
- `ddl-auto: update`라 배포 후 재시작 시 `stamp`·`user_stamp` 테이블과 `running_record.completed` 컬럼이 자동 생성된다.
- 명세 2곳(`API_SPEC.md`, 프론트 공유용 페이지) 동기화 완료. 앱이 **모르는 `type`을 만나도 깨지지 않게** 처리해 달라는 주의도 함께 적었다.

---

## 2026-08-30 — 러닝 기록에 케이던스·km별 페이스 추가

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/run-cadence-splits`, `POST /runs`, `GET /runs/{runId}`, `RunningRecord`

### 배경 / 문제
앱이 러닝 중 화면에 뿌리던 케이던스와 km별 페이스(스플릿)가 **기록 저장 시 버려지고 있었다.** 러닝이 끝나고 기록 상세로 들어가면 총 거리·시간·평균 페이스만 남아, 정작 러너가 제일 궁금해하는 "어느 구간에서 처졌나"를 볼 수 없었다.

앱은 러닝 중에는 로컬에서 값을 들고 있다가 **종료 시 최종 기록 저장 한 번에** 보낸다. 중간 저장 API는 필요 없고 `POST /runs` 요청에 필드만 늘리면 되는 구조였다.

### 진행 / 해결
- `cadenceSpm` (`Integer`) — 러닝 전체 평균 케이던스(spm). 스칼라 1개라 목록·상세 응답 모두에 넣었다.
- `splitPaces` (`List<Integer>`) — km별 페이스(초/km). `track_json`과 같은 방식으로 `split_paces_json TEXT` 한 컬럼에 JSON 배열로 저장한다.

둘 다 **선택 필드(null 허용)**. 기기·권한에 따라 측정이 안 될 수 있고, 이미 배포된 앱이 이 필드 없이 보내도 저장이 깨지지 않아야 한다.

### 결정 · 트레이드오프
- **km별 페이스를 별도 테이블이 아니라 JSON 한 컬럼에.** 지금 용도가 상세 화면의 스플릿 표 하나라, `run_split` 테이블은 조인·삭제 연쇄만 늘린다. 다만 "전체 사용자의 3km 지점 평균" 같은 **집계 쿼리가 필요해지면 JSON으로는 못 하므로** 그때 테이블로 옮긴다(데이터는 배치로 풀어 넣으면 된다). 문자열을 구분자로 잘라 쓰는 방식은 파싱 예외를 직접 떠안게 되고 포맷 확장이 막혀 배제했다.
- **자투리 구간을 버리지 않고 배열에 포함한다.** 5.2km면 6개(마지막이 0.2km). 처음엔 "마지막 항목만 의미가 달라 앱이 분기를 타야 한다"는 이유로 버리는 안을 검토했으나, **마지막 스퍼트 구간이 그 러닝에서 가장 빠른 구간일 수 있는데 그걸 버리는 건 잘못된 트레이드오프**였다. 게다가 그 분기는 앱이 이미 가진 `distanceMeters`로 `% 1000` 한 줄이면 판별된다. 마지막 항목도 단위는 초/km(환산값)로 통일해 표에 나란히 비교할 수 있게 했다.
- **`splitPaces`는 상세 응답에만.** `track`을 목록에서 뺀 것과 같은 기준 — 목록은 카드 리스트용 요약이라 기록 100건에 배열 100개가 딸려올 이유가 없다.
- **없으면 `null`, 빈 배열로 바꾸지 않는다.** `null`(앱이 안 보냄)과 `[]`(1km를 못 채움)은 뜻이 다르고, 앱이 스플릿 표를 숨길지 판단하는 근거가 된다. `track`은 반대로 빈 배열로 통일했는데(지도에 그릴 게 없으면 없는 것) 성격이 달라 일부러 다르게 뒀다.
- **합계를 검증하지 않는다.** `splitPaces` 합이 `durationSeconds`와 딱 안 맞아도 저장한다. 일시정지·GPS 보정 때문에 어긋나는 게 정상이라, 막으면 멀쩡한 기록이 400으로 거절된다. 정확성 책임은 앱에 있다.

### 결과
- `POST /runs`에 두 필드 추가, `GET /runs/{runId}`에서 반환. `ddl-auto: update`라 배포 후 재시작 시 컬럼 2개(`cadence_spm`, `split_paces_json`)가 자동 추가된다.
- 테스트 7건 추가(저장·미전송 null·상세 복원), 전체 156건 통과.
- 명세 2곳(`API_SPEC.md`, 프론트 공유용 페이지)에 필드표·예시와 함께 **`splitPaces` 규칙**을 명시: 각 값은 구간 페이스(누적 평균 아님) · 길이 = `ceil(distanceMeters/1000)` · 나누어떨어지지 않으면 마지막은 자투리 · 시간 기준은 `durationSeconds`와 동일(일시정지 제외).

---

## 2026-08-28 — 재가입 쿨다운(7일) 임시 해제 + 배포 전 설정 키 검사 추가

**유형:** 결정 | 상태: ✅ 완료 (⚠️ 운영 배포 전 복구 필요)
**관련:** `WithdrawnUser.REJOIN_COOLDOWN`, `AuthServiceTest`, `.claude/skills/deploy`

### 배경 / 문제
두 가지가 겹쳤다.

**(1) 재가입 제한이 테스트를 막는다.** 아직 테스트 배포 단계라 같은 카카오 계정으로 탈퇴·재가입을 반복하며 확인해야 하는데, 8/27에 넣은 7일 쿨다운 때문에 한 번 탈퇴하면 일주일간 그 계정으로 가입할 수 없다.

**(2) 맥북 배포로 카카오 탈퇴가 조용히 깨졌다.** 8/27 21:13 맥북에서 빌드·배포한 뒤 회원 탈퇴의 카카오 unlink와 웹 탈퇴 페이지가 동작하지 않았다.
- **증상:** 서버는 정상 기동, 헬스체크도 통과. 탈퇴를 실제로 눌러야만 드러났다.
- **원인:** 맥북의 `application-prod.yml`에 `kakao:` 블록이 **통째로 없었다.** 이 파일은 gitignore라 7/18 맥북 환경 구성 때 당시 EC2 jar에서 추출해 복원한 것인데, 그 jar이 카카오 unlink(8/13)·웹 탈퇴 기능 **이전** 버전이라 애초에 카카오 설정이 없었다. 코드가 `@Value("${kakao.admin-key:}")`처럼 **기본값을 빈 문자열**로 두고 있어 설정이 없어도 부팅이 되는 바람에 아무 신호가 없었다.
- **조치:** 운영 jar에서 완전한 `application-prod.yml`을 꺼내 맥북 파일을 교체하고, 같은 값으로 `application-local.yml`의 `kakao:` 블록도 만들었다(redirect URI만 `http://localhost:8080/...`).

### 진행 / 해결
**쿨다운 해제** — `WithdrawnUser.REJOIN_COOLDOWN`을 `Duration.ZERO`로 두었다. `isBlockedAt()`이 `now.isBefore(withdrawnAt + 0)`이 되어 항상 false → 차단 코드는 그대로 두고 결과만 통과한다. **탈퇴 이력(`withdrawn_user`)은 계속 쌓으므로** 상수만 되돌리면 즉시 복구된다.

**배포 사전 검사** — 배포 스킬(`.claude/skills/deploy`)의 사전 확인에 `application-prod.yml` 필수 키 12개 검사를 추가했다. 빠진 키가 있으면 빌드 전에 멈춘다. 값은 출력하지 않고 키 이름만 본다. 동기화 전 파일로 검증했더니 누락 6개를 그대로 잡아냈다.

### 결정 · 트레이드오프
- **설정(yml)이 아니라 코드 상수로 껐다.** yml 플래그가 운영에서 켜고 끄기는 편하지만, 이번 사고가 정확히 "gitignore된 yml에만 있는 차이는 코드 리뷰에도 안 잡힌다"는 문제였다. 같은 함정을 재가입 정책에 또 만들 이유가 없어, 코드에 ⚠️ 마커를 달아 눈에 띄게 남겼다(코스 도메인의 `TEST_COURSE_PREFIX`와 같은 방식).
- **차단 로직을 지우지 않고 기간만 0으로 뒀다.** 로직·이력·에러코드(`REJOIN_BLOCKED`)가 그대로 살아 있어 복구가 상수 한 줄이다.
- **차단 검증 테스트 3건은 삭제 대신 `@Disabled`.** 명세로서의 가치가 있어 남기고, 대신 지금 의도한 동작(방금 탈퇴해도 바로 재가입)을 고정하는 테스트 1건을 추가했다.

### 결과
- 탈퇴 직후 같은 계정으로 즉시 재가입 가능. `POST /auth/kakao/check`도 `rejoinableAt` 없이 미가입으로 응답.
- 전체 테스트 149건 통과(실패 0, `@Disabled` 3건).
- 프론트가 `rejoinableAt` 분기를 지금 테스트하면 재현되지 않으므로 `API_SPEC.md`·명세 페이지·`KAKAO_AUTH.md`·`BACKLOG.md` 4곳에 임시 해제를 명시했다.
- **⚠️ 운영 배포 전 복구 체크리스트** (`BACKLOG.md`에도 기록): ① `REJOIN_COOLDOWN`을 `Duration.ofDays(7)`로 ② `AuthServiceTest`의 `@Disabled` 3건 해제 + 임시 테스트 삭제 ③ 문서 4곳의 임시 해제 문구 제거.

---

## 2026-08-28 — 운영 카카오 웹 로그인 503 — 배포된 jar에 설정 파일이 누락된 문제

**유형:** 이슈 | 상태: ✅ 완료
**관련:** `KakaoOAuthClient`, `application-prod.yml`, `.claude/skills/deploy`, `docs/DEPLOY_GUIDE.md`, `docs/OPS_GUIDE.md`

### 배경 / 문제
운영 회원탈퇴 페이지(`https://popo-run.ddns.net/withdraw/`)에서 카카오 로그인 버튼을 누르면 **503 "카카오 웹 로그인이 설정되지 않았습니다"**가 떴다. 직전에 카카오 콘솔 Redirect URI 등록을 마친 뒤라 콘솔 설정 문제로 의심됐지만, 이 메시지는 콘솔과 무관하게 **서버가 읽은 설정값이 비어 있을 때만** 던져지는 것이었다.

```java
// KakaoOAuthClient.java — 설정이 비어 있어도 앱은 뜨고, 웹 로그인을 시도할 때만 실패시킨다
if (restApiKey.isBlank() || uri.isBlank()) {
    throw new BusinessException(ErrorCode.KAKAO_WEB_LOGIN_NOT_CONFIGURED);
}
```

### 진행 / 해결
원인 후보를 하나씩 소거했다.

1. **범위 특정** — 처음엔 백로그 미완 항목이던 `kakao.withdraw-redirect-uri` 누락을 의심했다. 그런데 `purpose=BACKOFFICE`도 같이 503이었다. 두 용도는 `redirect-uri`만 다르고 `rest-api-key`를 공유하므로, **공유값인 `rest-api-key`가 비어 있다**로 좁혀졌다.
2. **프로파일은 정상** — `/courses`가 DB 데이터를 정상 반환 → `prod` 프로파일 자체는 로드되고 있음.
3. **코드도 최신** — 응답에 전날 추가한 `distanceKm`이 들어 있음 → 배포 코드가 낡은 게 아님.
4. **환경변수 덮어쓰기 아님** — systemd 유닛에 `EnvironmentFile=/etc/popo-run.env`가 있어 환경변수가 yml을 덮었을 가능성을 확인했으나, 파일에는 AWS 키 2개뿐이고 `KAKAO_*`가 없었다.
5. **결정적 단서** — 서버 jar와 로컬 빌드 jar의 md5가 불일치(`64f7027d…` vs `2a031d9b…`). **운영에 올라간 jar가 현재 작업 디렉터리에서 빌드된 것이 아니었다.**

**원인:** `application-prod.yml`은 gitignore 파일이라 clone에 따라오지 않는다. [2026-08-13 일지]의 한글 경로 이슈로 프로젝트를 `Desktop\김진성\` → `Desktop\KJS\`(ASCII)로 옮겼는데, 운영 jar는 **kakao 키가 채워지기 전 상태의 prod yml을 가진 다른 경로에서 빌드**돼 전송된 것이었다. 코드는 git으로 최신이 따라왔지만 설정 파일만 과거 상태여서, 증상이 "코드는 멀쩡한데 설정만 비어 있는" 형태로 나타났다.

**해결:** 현재 디렉터리에서 재빌드 → 전송 → 재시작. 같은 실수를 반복하지 않도록 배포 전후로 두 번 검증했다.
- 빌드 직후 **jar 내부의 `application-prod.yml`을 열어 kakao 키 5개가 실제로 들어갔는지 확인** (아래 "결정" 참고)
- 전송 후 **서버 jar의 md5가 로컬과 일치하는지 대조** — 이번 증상을 잡아낸 바로 그 검사

### 결정 · 트레이드오프
- **진단 내내 비밀값을 출력하지 않고 "값의 길이"만 확인했다.** 키가 설정됐는지 판단하는 데는 `<len 34>`면 충분하고, 터미널 로그·대화 기록에 실제 키가 남으면 그 자체가 유출 경로가 된다. 서버 점검 스크립트도 같은 방식으로 작성했다.
- **설정을 환경변수(`/etc/popo-run.env`)로 옮기는 방안은 채택하지 않았다.** 그렇게 하면 jar에서 설정이 분리돼 이번 같은 사고가 구조적으로 막히지만, 지금 방식(jar 패키징)으로 이미 배포 절차·문서가 정리돼 있어 전환 비용이 이득보다 크다고 봤다. 대신 **배포 경로를 문서에서 바로잡고 md5 대조를 검증 단계로 남기는** 쪽을 택했다.
- **재발 방지로 경로부터 고쳤다.** `deploy` 스킬·`DEPLOY_GUIDE`·`OPS_GUIDE`의 scp 명령이 아직 옛 한글 경로(`Desktop\김진성\Popo-Run`)를 가리키고 있었다. 그대로 쓰면 scp가 실패하거나, 더 나쁘게는 **옛 디렉터리가 남아 있을 때 낡은 설정이 담긴 jar를 다시 올리게 된다.** 3개 파일 모두 `Desktop\KJS\Popo-Run`으로 갱신했다. (`DEV_LOG`의 과거 기록에 남은 한글 경로는 당시 사실이므로 그대로 뒀다)

### 결과
- 재배포 후 `purpose=WITHDRAW`·`purpose=BACKOFFICE` **둘 다 200**으로 인가 URL 정상 반환. `/health` 정상, 서비스 `active`.
- 서버 jar md5가 로컬 빌드(`d4b25faf…`)와 일치함을 확인.
- 빌드 시 테스트 전량 통과.
- 배포 문서·스킬의 경로 3곳 수정 완료.

---

## 2026-08-27 — 코스 총 거리·예상 소요시간 필드 추가

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/course-distance`, `GET /courses`, `GET /courses/{sectionId}`, `CourseService`

### 배경 / 문제
코스 목록·상세 화면에서 "이 코스는 몇 km이고 얼마나 걸리나"를 보여줘야 하는데, 응답에 그 값이 없었다. 갈맷길 공공데이터가 주는 건 `routeDetail`(원본 `txt1`) 하나뿐 —

```
임랑해수욕장 - (2.5km / 50분) - 칠암항 - (2.0km / 40분) - 부경대학교수산과학연구소
```

경유지별 거리·시간이 **문자열 체인**으로 붙어 있어 세 가지가 걸렸다.

1. 총 거리를 쓰려면 프론트가 이 문자열을 파싱해 더해야 한다.
2. 구간별 거리가 **공공데이터 반올림값**이라, 다 더해도 실측과 최대 2km까지 어긋난다.
3. 실기기 테스트용 코스(`T-1`, `T-2`)는 갈맷길 데이터에 없어 `routeDetail` 자체가 없다 — 코스마다 기준이 달라진다.

시간도 문제였다. `2.5km / 50분`이면 **20분/km**, 즉 갈맷길이 제공하는 시간은 **도보 기준**이다. 러닝 가이드 앱에서 그대로 노출하면 체감과 크게 어긋난다.

### 진행 / 해결
텍스트를 파싱하는 대신, **이미 DB에 있는 경로 좌표(`course_track`)에서 직접 계산**했다. GPX 23개를 적재해 둔 데이터라 모든 코스가 같은 기준을 갖는다.

- `distanceKm` — track 좌표를 haversine으로 이어 누적, km 소수 둘째 자리 (`Math.round(m / 10) / 100.0`)
- `estimatedMinutes` — `distanceKm × 7.5분/km`(시속 8km 조깅)를 반올림한 정수 분

목록(`GET /courses`)은 이미 전 구간 좌표를 로드하므로 계산 루프만 얹으면 됐고, 상세(`GET /courses/{sectionId}`)는 해당 구간 좌표를 한 번 더 조회해 같은 함수를 태웠다. `routeDetail`은 원문 그대로 유지하고, 명세에 **"총 거리·예상시간은 `distanceKm`·`estimatedMinutes`를 쓸 것"**을 명시해 프론트가 문자열을 파싱하지 않도록 했다.

### 결정 · 트레이드오프
- **기준 페이스는 단일값 7분30초/km.** 난이도별 차등(하 7:00 / 중 7:30 / 상 8:30)도 검토했지만, 상 구간이 산길이라 실제로 느려지는 건 맞아도 계수를 뒷받침할 근거 데이터가 없다. 근거 없는 보정보다 하나의 명시적 기준이 낫다고 보고 상수 하나로 뒀다 — 나중에 체감이 어긋나면 계수 추가는 한 줄이다.
- **미리 계산해 컬럼에 저장하지 않았다.** `course_track.distance_m` 같은 컬럼을 두면 상세 조회 때 track JSON을 다시 파싱하지 않아도 되지만, 구간이 25개뿐이고 목록은 어차피 좌표를 전부 읽는다. 스키마와 적재 로직을 늘리는 비용이 이득보다 커서 요청 시 계산으로 갔다.
- **`routeDetail`을 걷어내지 않았다.** 경유지별 구간 정보는 그 자체로 쓸모가 있어 원문을 남기고, 총합만 새 필드로 분리했다.

### 결과
- 두 API 모두 `distanceKm`·`estimatedMinutes` 반환. `API_SPEC.md`와 읽기용 명세 페이지(`static/docs/index.html`) 동기화 완료.
- GPX 23개를 계산해 검증: **7.33km(8-2) ~ 15.14km(5-3)**, 예상시간 55분 ~ 114분으로 코스 성격과 맞는 분포.
- 테스트 코스 검증: 좌표 계산값이 `T-1` 5.32km/40분, `T-2` 3.31km/25분으로, `test-course.sql`에 수기로 적어둔 `5.3km / 40분`·`3.3km / 25분`과 **일치**.
- 단위 테스트 3개 추가(목록·상세·좌표 없는 구간 0 처리), 전체 테스트 통과.

---

## 2026-08-27 — 탈퇴 사유 수집

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/withdrawal-reason`, `WithdrawalFeedback`, `DELETE /users/me`, `static/withdraw/index.html`

### 배경 / 문제
왜 떠나는지 알아야 개선할 수 있는데, 지금은 탈퇴가 조용히 일어나고 아무것도 남지 않았다. 사유 6종(고정 5 + 기타 직접입력)을 받아 통계로 쌓기로 했다.

**저장 위치가 문제였다.** 이미 있는 `withdrawn_user`(재가입 제한용)에 컬럼을 붙이면 **7일 뒤 쿨다운 배치가 지우면서 사유 통계까지 같이 사라진다.**

### 진행 / 해결
- `withdrawal_feedback` 테이블 신설 — `reason`·`detail`·`withdrawnAt`.
- `DELETE /users/me`가 body를 받도록 변경. **사유는 필수**, 없으면 계정이 지워지기 전에 400.
- 웹 탈퇴 페이지에 라디오 6개 + 기타 입력칸(100자 카운터) 추가. 사유를 고르고 동의해야 탈퇴 버튼이 열린다.

### 결정 · 트레이드오프
- **개인 식별자를 저장하지 않는다.** `userId`도 `kakaoId`도 넣지 않았다. 누가 썼는지는 통계에 필요 없고, **없어야 영구 보관해도 개인정보 문제가 없다.** 재가입 제한용 `withdrawn_user`와 목적이 다르니 수명도 다르게 가져간다 — 그쪽은 7일 뒤 삭제, 이쪽은 보존.
- **사유 6종을 테이블이 아닌 enum으로 뒀다.** 값이 고정이고 화면 문구는 앱이 갖고 있다. 마스터 테이블을 두면 조인이 생기고 코드에서 `reason == OTHER` 분기를 못 쓴다. 문구를 배포 없이 바꿔야 할 일이 생기면 그때 옮긴다.
- **`detail`은 `OTHER`일 때만 저장한다.** 화면에서 기타를 골라 입력했다가 다른 사유로 바꾸면 이전 입력이 남을 수 있어, 서버가 버린다.
- **`OTHER`인데 입력이 비어도 탈퇴를 막지 않는다.** 빈 텍스트 상자 때문에 탈퇴를 못 하게 하는 건 사용자에게 적대적이다. 통계에선 "기타(미기재)"다.
- **100자는 글자 수 기준**이다. `@Size(max=100)`도 `varchar(100)`도 바이트가 아니라 문자를 센다 — 한글 100자가 그대로 들어간다(UTF-8에서 한글은 3바이트지만 무관).
- **조회·통계 API는 만들지 않았다.** `GROUP BY reason`이면 바로 집계가 나온다. 필요해지면 백오피스에 화면만 붙인다.
- **사유를 필수로 만들면서 `DELETE /users/me`의 계약이 바뀌었다.** 웹 탈퇴 페이지는 함께 고쳤고, 앱 네이티브 탈퇴 화면은 아직 없어 영향받는 기존 호출자가 없다.

### 추가 (같은 날) — 사유 목록 조회 API
처음엔 문구를 앱이 하드코딩하는 전제로 만들었는데, **"조회 API가 있어야 앱이 화면에 뿌리지 않냐"**는 지적을 받았다. 맞는 지적이었다 — 하드코딩하면 오타 하나 고치는 데도 스토어 심사를 다시 받아야 하고, 같은 문구가 앱·웹 탈퇴 페이지·명세 세 군데로 흩어진다.

- `GET /users/withdrawal-reasons` 신설 — `code`·`label`·`detailInput`을 배열로 반환. **배열 순서가 곧 노출 순서.**
- 문구를 `WithdrawalReason` enum이 갖게 하고, **웹 탈퇴 페이지도 하드코딩을 버리고 이 API를 fetch**하도록 바꿨다. 이제 문구는 enum 한 곳에만 있다.
- `detailInput` 필드를 둬서 앱이 `code == "OTHER"`를 비교하지 않아도 되게 했다 — 나중에 직접 입력이 필요한 항목이 늘어도 앱은 그대로다.
- 웹 페이지는 문구를 `textContent`로 넣는다(innerHTML 아님) — 서버 문구가 HTML로 해석되지 않는다.

### 결과
- 테스트 9건 추가(사유 기록 / 기타 입력 보존 / 기타 아니면 버림 / 빈 입력 허용 / 사유 누락 400 / 100자 초과 400 / **한글 100자 통과** / 목록 순서·문구 / 목록 코드가 enum과 일치) — 전체 **145건 통과**.
- 명세는 `docs/API_SPEC.md` + `/docs/`에 반영. **사유 코드표를 문서에 중복해 적지 않고 조회 API를 가리키게 했다** — 문구가 바뀌면 문서도 자동으로 맞는다.

## 2026-08-27 — 알림 도메인 + 코스 이탈 알림 설정 + 공지 개수 제한

**유형:** 기능 | 상태: ✅ 완료
**관련:** `feature/notification`, `notification/` 도메인, `POST /notifications/*`, `PATCH /users/me`, `GET /notices?limit=`

### 배경 / 문제
프론트에서 알림 화면을 붙이며 6개 API를 요청했다. 요청서에 "공지사항 알림"이라고만 적혀 있어 **그게 공지 목록을 보여달라는 건지, 새 공지가 등록됐다고 알려달라는 건지** 한참 확인해야 했다.

정리된 요구는 이랬다 — 홈 알림 아이콘에 빨간 점 → 누르면 안 읽은 알림 → 전체보기로 20개씩 스크롤 → 하나씩 또는 모두 읽음 처리. 알림 종류는 **공지·이벤트·스탬프 획득·회원가입 완료** 같은 시스템 알림이고, **러닝 중 알림(코스 이탈·1km 남음)은 앱이 처리**한다.

### 진행 / 해결
- `notification/` 도메인 신설 — 조회 2개(안 읽은 것 / 전체 커서 페이징), 읽음 처리 2개(하나 / 모두).
- 알림 생성 지점 연결 — 공지·이벤트 게시(`NoticeService`), 회원가입(`AuthService`), 탈퇴 시 정리(`UserService`).
- 코스 이탈 알림 on/off는 `users` 컬럼 + 기존 `PATCH /users/me`.
- `GET /notices?limit=6` — 홈 화면 최신 공지용.

### 결정 · 트레이드오프
- **사용자별 행을 만드는 팬아웃 방식을 택했다.** 공지를 공용으로 두고 읽음만 기록하면 저장은 아끼지만, **회원가입·스탬프 같은 개인 알림과 한 목록에서 최신순 커서 페이징**을 해야 하는 순간 두 소스를 합쳐야 해서 매우 복잡해진다. 회원 수백 명 규모에서 팬아웃 비용은 무시할 만하다.
- **개수 API를 따로 만들지 않았다.** 빨간 점은 안 읽은 목록이 비었는지로 판단하면 된다 — API가 하나 줄고, 프론트도 아이콘 탭 시 재조회할 필요가 없다. 안 읽은 알림이 수백 건씩 쌓여 부담되면 그때 분리한다.
- **오프셋이 아니라 커서 페이징.** 스크롤 도중 새 알림이 들어와도 목록이 밀리지 않는다. `size+1`건을 조회해 `hasNext`를 판단하므로 count 쿼리도 없다.
- **이미 게시된 공지를 수정해도 다시 알리지 않는다.** 초안 → 게시 전환 시에만 발송한다. 오타 하나 고쳤다고 전 회원에게 다시 알림이 가면 안 된다.
- **가입 이전 공지는 쌓지 않는다.** 가입 직후 과거 공지 수십 건이 안 읽음으로 쌓이면 첫 인상이 나쁘다. 알림 생성 시점의 회원만 대상이다.
- **남의 알림 읽음 처리는 404로 막았다.** 403이면 "그 알림이 존재한다"는 사실이 새어 나간다.
- **코스 이탈은 서버가 관여하지 않는다.** 러닝 중 위치를 실시간으로 받지 않으므로(기록은 종료 후 한 번에 저장) 서버는 이탈을 알 방법이 자체가 없다. 앱이 이미 코스 좌표를 갖고 있으니 직접 판단하는 게 맞고, **서버는 기기를 바꿔도 설정이 유지되도록 값만 보관**한다.
- **스탬프는 `type`만 정의했다.** 스탬프 기능 자체가 미착수라 생성 로직은 그때 붙인다.

### 결과
- 테스트 14건 추가 — 전체 **136건 통과**.
- 명세는 `docs/API_SPEC.md` + `/docs/`에 알림 섹션 신설.
- **푸시 발송(FCM)은 범위 밖이다.** `devices`에 토큰은 쌓고 있지만 발송 코드는 없다. 지금 만든 건 **앱 안 알림함**이고, 앱이 꺼져 있을 때 폰에 뜨는 알림은 별도 작업이다.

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
