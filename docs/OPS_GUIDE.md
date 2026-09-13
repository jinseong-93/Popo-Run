# 운영 가이드

> 서버 운영 중 자주 쓰는 명령어 모음
> 초기 EC2 세팅은 [DEPLOY_GUIDE.md](DEPLOY_GUIDE.md) 참고

## 서버 접속 (로컬 터미널)

**Windows (PowerShell)**
```powershell
ssh -i "C:\key\popo-run-key.pem" ubuntu@15.165.158.249
```

**macOS / Linux**
```bash
ssh -i ~/key/popo-run-key.pem ubuntu@15.165.158.249
```

---

## 재배포 (코드 변경 후)

> Claude Code에서는 `deploy` 스킬("배포해줘")이 아래 절차에 설정 키 검사·jar 백업·헬스체크까지 붙여 실행한다.

### 1. 로컬에서 (프로젝트 루트)

**Windows (PowerShell)**
```powershell
./gradlew bootJar
scp -i "C:\key\popo-run-key.pem" build/libs/popo-run.jar ubuntu@15.165.158.249:~/
```

**macOS / Linux**
```bash
./gradlew bootJar
scp -i ~/key/popo-run-key.pem build/libs/popo-run.jar ubuntu@15.165.158.249:~/
```

> ⚠️ `application-prod.yml`은 PC마다 따로 있는 gitignore 파일이다. 다른 PC에서 빌드하기 전에
> `application-prod.yml.example`과 키가 같은지, `ddl-auto: validate`인지, 빈 값(`""`)이 없는지 확인한다.

### 2. EC2에서

```bash
# 서비스 중지 → 시작 (restart 대신)
sudo systemctl stop popo-run && sudo systemctl start popo-run

# 상태 확인
sudo systemctl status popo-run
```

> **restart 대신 stop → start (2026-09-11):** RAM 908MB 서버라 기존·신규 JVM이 잠깐이라도 같이 뜨면
> 메모리 부족으로 서버 전체가 먹통이 된다(2026-09-09 장애). 종료가 끝난 뒤 기동한다.

---

## 서버 상태 확인

```bash
# 앱 실행 상태
sudo systemctl status popo-run

# 앱 로그 실시간
sudo journalctl -u popo-run -f

# 최근 로그 100줄
sudo journalctl -u popo-run -n 100

# 8080 포트 프로세스 확인
lsof -i:8080

# 배포된 jar 파일 확인
ls -lh ~/popo-run.jar
```

---

## 서비스 제어

```bash
sudo systemctl start popo-run    # 시작
sudo systemctl stop popo-run     # 중지
sudo systemctl restart popo-run  # 재시작
```

---

## 서버 설정 파일

| 경로 | 내용 |
|------|------|
| `/etc/systemd/system/popo-run.service` | systemd 유닛 (jar 실행, `EnvironmentFile` 포함) |
| `/etc/popo-run.env` | AWS 자격증명 환경변수 (S3 프로필 이미지 업로드 + DB 백업 공용, chmod 600) |
| `/home/ubuntu/db-backup.sh` | DB 일일 백업 스크립트 (root 크론, 아래 "DB 백업 / 복원" 참고) |
| `/root/.my.cnf` | 백업용 DB 접속 자격증명 (chmod 600) |

> 유닛 파일이나 env 파일을 수정한 뒤에는 `sudo systemctl daemon-reload && sudo systemctl restart popo-run` 필요.
> env 파일 생성 절차는 `DEPLOY_GUIDE.md` 10단계 참고.

---

## 코스 카드 이미지 교체 (재배포 불필요)

홈 화면 코스 카드 이미지(`GET /course-guides`의 `imageUrl`)는 **S3에 있다.** 앱 서버가 아니라
S3가 직접 서빙하므로, 이미지를 바꿀 때 빌드·전송·재시작이 **전혀 필요 없다.**

| 항목 | 값 |
|------|-----|
| 버킷 | `runimages` (ap-northeast-2) |
| 키 | `course-guide/course-01.jpg` ~ `course-09.jpg` (**고정 — 이름이 곧 URL**) |
| URL | `https://runimages.s3.ap-northeast-2.amazonaws.com/course-guide/course-0N.jpg` |
| 규격 | 정사각(1:1) JPEG. 글자가 없는 **배경 사진** — 코스명·거리·시간은 앱이 API 값으로 그린다 |

**교체 방법** — AWS 콘솔 S3 → `runimages` → `course-guide/` → 같은 파일명으로 업로드(덮어쓰기).
객체에 `Cache-Control`이 없어 앱은 ETag로 재검증하므로 **덮어쓰면 바로 반영된다.**

> 파일명을 바꾸면 URL이 깨진다. 확장자를 `.jpg`가 아닌 것으로 바꾸려면
> `CourseGuideService.imageUrl()`도 함께 고쳐야 하므로 배포가 필요하다.

---

## Nginx 관리

```bash
# 상태 확인
sudo systemctl status nginx

# 설정 문법 검사
sudo nginx -t

# 재시작
sudo systemctl restart nginx

# 접근 로그
sudo tail -f /var/log/nginx/access.log

# 에러 로그
sudo tail -f /var/log/nginx/error.log
```

---

## API 호출 이력 (api_call_log)

> 모든 API 호출을 필터가 가로채 비동기로 적재한다. 경로·상태코드·응답시간·호출 IP·요청 파라미터·응답 본문을 남긴다.
> 제외 경로: `/actuator`, `/health`, `/swagger-ui`, `/v3/api-docs`, `/favicon.ico`
> `/auth/**` 요청 본문은 카카오 토큰이 담기므로 `***masked***`로 저장한다.

**추가로 남기는 값 (2026-09-02~)**
- `endpoint_description` — 그 호출이 어떤 기능인지 한글로 (예: `러닝 기록 저장`). 아래 `api_endpoint` 카탈로그에서 매칭. 핸들러에 닿지 못한 요청(404·인증 실패)은 비어 있다.
- `result` — `SUCCESS` / `FAIL` (HTTP 상태 `< 400`이면 SUCCESS). `status_code`는 그대로 함께 남는다.
- `caller` / `caller_id` — 로그인 후 호출이면 호출자 **닉네임**과 userId. 로그인 전(`/auth/**`)·비인증 호출은 둘 다 비어 있다. 닉네임은 이력 저장 시점에 userId로 조회해 채운다(변경돼도 최신값).

### API 엔드포인트 카탈로그 (api_endpoint)

> 앱이 시작될 때 컨트롤러 매핑을 스캔해 `method` + 경로 패턴(`/runs/{runId}`) + 한글 설명을 이 표에 자동으로 채운다(`ApiEndpointCatalogInitializer`). 설명 문구는 각 API의 `@Operation(summary = ...)`에서 가져오므로 **문구를 따로 관리하지 않는다** — Swagger 요약을 고치면 다음 배포에서 반영된다.
> 이번 기동에 없는 엔드포인트 행은 지워 표가 항상 현재 API 목록과 일치한다.

```bash
sudo mariadb -e "USE poporun; SELECT http_method, path_pattern, description FROM api_endpoint ORDER BY path_pattern;"
```

**보관기간 30일** — `ApiCallLogCleanupBatch`가 매일 04:40(KST)에 지운다. 호출 IP와 응답 본문(닉네임 등)이 한 행에 함께 있어 결합하면 개인 식별이 가능하므로 무기한 보관하지 않는다.

> ⚠️ **개인정보처리방침의 보관기간과 이 값(30일)이 어긋나지 않게 함께 관리할 것.** 기간을 바꾸려면 `ApiCallLogCleanupBatch.RETENTION_DAYS`와 방침을 같이 고쳐야 한다.

### 호출 IP가 127.0.0.1로 찍힐 때 (2026-09-01 해결)

Nginx 리버스 프록시 뒤라 앱의 `getRemoteAddr()`는 **프록시 자신(127.0.0.1)**이다. 실제 호출자를 알려면 Nginx가 헤더를 붙여줘야 한다.

```nginx
# /etc/nginx/sites-available/popo-run — location 블록 안
proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;   # ← 이게 빠져 있었다
```

```bash
sudo nginx -t && sudo systemctl reload nginx   # 앱 재배포 불필요
```

> 2026-08까지 `X-Real-IP`만 설정돼 있어 **13만 건이 전부 127.0.0.1로 기록됐다.** 앱도 `X-Real-IP` 폴백을 보도록 고쳐서, 설정이 다시 빠져도 IP를 잃지 않는다.

**확인**
```bash
sudo mariadb -e "USE poporun; SELECT client_ip, COUNT(*) c FROM api_call_log GROUP BY client_ip ORDER BY c DESC LIMIT 5;"
```

---

## ⚠️ ddl-auto가 해주지 않는 스키마 변경

> 운영은 `ddl-auto: update`로 돌아간다. **테이블·컬럼 추가는 자동으로 되지만, 아래 세 가지는 자동으로 반영되지 않는다.**
> 엔티티만 고치고 배포하면 **에러 없이 조용히 누락**되므로, 해당 변경을 했다면 배포 후 직접 확인해야 한다.

| 변경 | 자동 반영? | 대응 |
|------|-----------|------|
| 테이블·컬럼 추가 | ✅ 된다 | 없음 (예: 2026-09-02 `api_endpoint` 테이블 + `api_call_log`에 `endpoint_description`·`result`·`caller`·`caller_id` 4개 컬럼) |
| **기존 컬럼에 유니크 제약 추가** | ❌ **안 된다** | 아래 `ALTER` 수동 실행 |
| 컬럼 타입 변경 | ❌ 안 된다 | `ALTER` 수동 실행 (예: 2026-08 `notice.start_at` DATETIME→DATE) |
| 컬럼·테이블 삭제 | ❌ 안 된다 (의도된 안전장치) | 필요하면 수동 |

**확인 방법**

```bash
# 인덱스·제약 확인
sudo mariadb -e "USE poporun; SHOW INDEX FROM users;"
# 컬럼 타입 확인
sudo mariadb -e "USE poporun; DESCRIBE users;"
```

**실제 사례 (2026-08-31, 닉네임 유니크)** — 엔티티에 `@Column(unique = true)`를 넣고 배포했지만 인덱스가 생기지 않아, 애플리케이션 검사(409)만 동작하고 **동시 요청 방어가 빠진 상태**였다. 아래로 수동 적용했다.

```sql
-- 적용 전 중복이 없는지 먼저 확인 (있으면 ALTER가 실패한다)
SELECT nickname, COUNT(*) c FROM users GROUP BY nickname HAVING c > 1;

ALTER TABLE users ADD CONSTRAINT uk_users_nickname UNIQUE (nickname);
-- 되돌리려면: DROP INDEX uk_users_nickname ON users;
```

> 콜레이션이 `utf8mb4_unicode_ci`라 이 유니크 제약은 **대소문자를 구분하지 않는다** (`Runner`와 `runner`가 충돌).

**실제 사례 (2026-09-03, 디바이스 회원당 1행)** — `devices.user_id`에 유니크 제약이 없어, 앱이 토큰 갱신을 동시에 연타하면 "행 없음" 확인 후 동시 insert로 **한 회원에 여러 행**이 쌓였다. 그 뒤로 `findByUserId`가 `NonUniqueResultException` → `PUT /users/me/device`·`POST /auth/kakao` 디바이스 갱신이 영구 500. 엔티티에 `@UniqueConstraint`를 넣었지만 위와 같은 이유로 인덱스는 수동 적용해야 한다.

```sql
-- 적용 전 중복 확인 (있으면 ALTER가 실패한다). 중복이 있으면 회원당 1행만 남기고 삭제:
SELECT user_id, COUNT(*) c FROM devices GROUP BY user_id HAVING c > 1;
-- DELETE d FROM devices d JOIN (SELECT user_id, MIN(id) keep_id FROM devices GROUP BY user_id) k
--   ON d.user_id = k.user_id AND d.id <> k.keep_id;

ALTER TABLE devices ADD CONSTRAINT uk_devices_user_id UNIQUE (user_id);
-- 되돌리려면: DROP INDEX uk_devices_user_id ON devices;
```

---

## DB 백업 / 복원

> `poporun` DB를 매일 새벽 mysqldump로 떠서 **비공개 S3 버킷**에 올린다. EC2 한 대에 앱+DB가 같이 있어 인스턴스 장애 시 회원·러닝 기록이 유실되므로, 오프-인스턴스 백업을 둔다.
> 스크립트: `scripts/db-backup.sh` (저장소 버전관리). 서버에는 `/home/ubuntu/db-backup.sh`로 배치.

| 항목 | 값 |
|------|-----|
| 대상 DB | `poporun` |
| 저장 위치 | S3 `poporun-db-backup` (**비공개** — 퍼블릭 액세스 전부 차단) |
| 주기 | 매일 04:00 (root 크론) |
| 보관 | 7일 (S3 라이프사이클 규칙이 자동 만료) |
| 형식 | `poporun_YYYYMMDD_HHMM.sql.gz` |

> ⚠️ 프로필 이미지 버킷 `runimages`는 **읽기 공개**라 DB 덤프를 절대 여기 두지 않는다. 회원정보가 인터넷에 노출된다. 백업은 반드시 별도 비공개 버킷에.

### 최초 1회 설정

**① AWS 콘솔/CloudShell — 비공개 버킷 + 라이프사이클 + IAM 권한**

```bash
# 비공개 버킷 생성 + 퍼블릭 액세스 전부 차단
aws s3api create-bucket --bucket poporun-db-backup --region ap-northeast-2 \
  --create-bucket-configuration LocationConstraint=ap-northeast-2
aws s3api put-public-access-block --bucket poporun-db-backup \
  --public-access-block-configuration BlockPublicAcls=true,IgnorePublicAcls=true,BlockPublicPolicy=true,RestrictPublicBuckets=true

# 7일 지난 백업 자동 삭제 (보관 주기)
aws s3api put-bucket-lifecycle-configuration --bucket poporun-db-backup \
  --lifecycle-configuration '{"Rules":[{"ID":"expire-7-days","Status":"Enabled","Filter":{"Prefix":""},"Expiration":{"Days":7}}]}'

# 기존 IAM 사용자(popo-run-s3)에 백업 버킷 업로드 권한 추가 (기존 runimages 정책은 유지)
aws iam put-user-policy --user-name popo-run-s3 --policy-name poporun-db-backup-put \
  --policy-document '{"Version":"2012-10-17","Statement":[{"Effect":"Allow","Action":"s3:PutObject","Resource":"arn:aws:s3:::poporun-db-backup/*"}]}'
```

**② EC2 — AWS CLI 설치 + DB 자격증명 + 스크립트 + 크론**

```bash
# AWS CLI 설치 (백업 스크립트가 S3 업로드에 사용)
sudo apt update && sudo apt install -y awscli

# DB 접속 자격증명 (root 전용, 비밀번호를 명령줄에 노출하지 않기 위함)
sudo tee /root/.my.cnf > /dev/null <<'EOF'
[client]
user=poporun
password=여기에_poporun_DB_비밀번호
EOF
sudo chmod 600 /root/.my.cnf

# 스크립트 배치 (로컬에서 scp -i "C:\key\popo-run-key.pem" scripts/db-backup.sh ubuntu@15.165.158.249:~/ 로 전송)
chmod +x /home/ubuntu/db-backup.sh

# 수동 1회 실행으로 검증 (S3에 .sql.gz 생성 확인)
sudo /home/ubuntu/db-backup.sh

# root 크론 등록 — 매일 04:00
sudo crontab -e
# 아래 한 줄 추가:
# 0 4 * * * /home/ubuntu/db-backup.sh >> /var/log/poporun-db-backup.log 2>&1
```

> AWS 자격증명은 스크립트가 `/etc/popo-run.env`(앱과 공용)를 읽어 사용하므로 별도 설정 불필요.

### 백업 확인

```bash
# 최근 백업 목록 (CloudShell 또는 EC2)
aws s3 ls s3://poporun-db-backup/
# 크론 실행 로그
sudo tail -20 /var/log/poporun-db-backup.log
```

### 복원

```bash
# 1. 복원할 백업 다운로드
aws s3 cp s3://poporun-db-backup/poporun_YYYYMMDD_HHMM.sql.gz /tmp/

# 2. (권장) 임시 DB에 먼저 복원해 내용 검증 후 교체
sudo mariadb -e "CREATE DATABASE poporun_restore CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
gunzip < /tmp/poporun_YYYYMMDD_HHMM.sql.gz | sudo mariadb poporun_restore
# 테이블/행 수 확인 후 문제없으면 운영 DB에 반영

# 3. 운영 DB에 직접 복원 (덮어쓰기 — 주의)
gunzip < /tmp/poporun_YYYYMMDD_HHMM.sql.gz | sudo mariadb poporun
```

> ⚠️ 운영 DB 직접 복원은 현재 데이터를 덮어쓴다. 반드시 내용 확인 후 실행.

---

## 백오피스 접속 (관리자 권한 부여)

> 관리 화면: **`https://popo-run.ddns.net/backoffice/`** — 백엔드가 서빙하는 정적 HTML 페이지(`static/backoffice/index.html`)로,
> 카카오 로그인 후 공지·이벤트를 등록/수정/삭제한다. 별도 웹 서버나 프론트 프로젝트가 필요 없다.
> (화면 없이 직접 호출하려면 Swagger UI `https://popo-run.ddns.net/swagger-ui.html`도 그대로 쓸 수 있다.)
>
> `/admin/**`은 JWT의 `role` 클레임이 `ADMIN`이어야 하며, 일반 회원 토큰이면 `403`이다.
> 화면 경로(`/backoffice/`)는 공개다 — 브라우저 주소창 접근에는 토큰을 붙일 수 없기 때문. 페이지는 껍데기일 뿐이고
> 데이터는 전부 페이지 안의 JS가 ADMIN 토큰으로 `/admin/**`을 호출해야 읽힌다.

### 최초 1회 — 카카오 웹 로그인 설정

> 앱은 카카오 SDK가 준 액세스 토큰을 바로 보내지만, **웹은 인가 코드 방식**이라 설정이 다르다.
> (카카오 JavaScript SDK v2는 팝업 로그인 `Kakao.Auth.login()`을 제거했고 인가 코드 리다이렉트만 제공한다.
> 코드를 토큰으로 바꾸는 건 REST API 키가 필요해 **서버가 처리**한다 — 화면에는 카카오 키를 두지 않는다.)

1. [카카오 개발자 콘솔](https://developers.kakao.com/console/app) → 내 애플리케이션 → **앱 키 → REST API 키** 복사
   → `src/main/resources/application-prod.yml`의 `kakao.rest-api-key`에 입력 (gitignore 파일이라 저장소에 올라가지 않는다)
   ```yaml
   kakao:
     rest-api-key: "여기에 REST API 키"
     client-secret: "여기에 Client Secret"   # 콘솔에서 '사용 안 함'이면 빈 값으로 두면 된다
     redirect-uri: https://popo-run.ddns.net/backoffice/
   ```
2. 같은 앱 → **카카오 로그인** 활성화 → **Redirect URI**에 `https://popo-run.ddns.net/backoffice/` 등록
   *(로컬에서 열어볼 거면 `http://localhost:8080/backoffice/`도 함께 등록하고 `application-local.yml`의 redirect-uri를 맞춘다)*
   ⚠️ **경로까지 정확히** 등록해야 한다. 도메인만(`https://popo-run.ddns.net`) 등록하면 하위 경로가 자동 허용되지 않아 `KOE006`이 난다.
3. **카카오 로그인 → 보안 → Client Secret** 상태 확인
   - `사용함`이면 위 `client-secret`에 값을 넣어야 한다. 빠지면 토큰 교환이 `KOE010`(Bad client credentials)으로 거부된다.
   - `사용 안 함`이면 `client-secret`은 빈 값으로 두면 된다(비어 있으면 요청에 싣지 않는다).
4. 재배포 (yml이 jar에 포함되므로 빌드 → 전송 → 재시작 필요)

> `rest-api-key`가 비어 있어도 **서버는 정상 기동**한다. 카카오 로그인을 실제로 누를 때만
> `503 카카오 웹 로그인이 설정되지 않았습니다`가 뜬다. 그동안 개발용 테스트 로그인은 그대로 쓸 수 있다.
>
> ⚠️ Redirect URI는 콘솔 등록값과 `redirect-uri` 설정값이 **완전히 일치**해야 한다(끝의 `/`까지). 다르면 카카오가 인가 코드 교환을 거부한다.

### 진입 조건 (3단계 관문)

관리 화면은 **가입 창구가 아니다.** 로그인 시 아래를 차례로 통과해야만 화면에 들어간다.

| 관문 | 통과 못 하면 |
|------|--------------|
| 카카오 로그인 성공 | 카카오 오류 메시지 표시 |
| **앱에 가입된 회원**인가 | "앱에 가입된 계정이 아닙니다" → 로그인 화면에 머무름 |
| **role이 ADMIN**인가 | "관리자 권한이 없는 계정입니다" → 로그인 화면에 머무름 |

권한 확인은 로그인 직후 `GET /admin/notices` 호출로 이뤄지고, **성공해야만 토큰을 저장하고 화면을 띄운다.**
튕겨날 때는 카카오 세션까지 끊어 다른 계정으로 바로 재시도할 수 있고, 토큰이 남지 않는다.
저장된 토큰으로 재접속할 때도 같은 검사를 거치므로, 그 사이 권한이 회수됐으면 화면이 열리지 않는다.

### 1. 내 회원 ID 확인

`users`에 행이 있어야 권한을 줄 수 있다. 계정 생성은 **앱에서 카카오 로그인**으로 한다(백오피스에서는 가입 불가).

> 개발용 테스트 로그인(`POST /auth/test-login`, 백오피스의 "개발용 · 테스트 계정으로 로그인" 버튼)은
> 운영 배포 전 제거했다(2026-09-11). 지금은 **앱에서 실제 카카오 로그인으로 가입한 계정**만 쓸 수 있다.

가입한 뒤 응답의 `userId`를 쓰거나 DB에서 확인한다.

```sql
SELECT id, nickname, email, role FROM users ORDER BY id DESC;
```

> DB 접속은 DBeaver SSH 터널(`docs/DB_GUIDE.md`) 또는 서버에서 직접:
> `ssh -i "C:\key\popo-run-key.pem" ubuntu@15.165.158.249` → `mariadb -u poporun -p poporun`

### 2. 관리자 권한 부여

```sql
UPDATE users SET role = 'ADMIN' WHERE id = {회원ID};
```

### 3. 재로그인 (필수)

권한은 **로그인 시점에 JWT에 담기므로**, 위 UPDATE 후 반드시 다시 로그인해 새 토큰을 받아야 한다.
(기존 토큰에는 여전히 `role: USER`가 들어 있어 계속 `403`이 난다.)

### 4. 관리 화면 접속

`https://popo-run.ddns.net/backoffice/` → **카카오로 로그인** → 공지·이벤트 목록/등록/수정/삭제.

- 목록의 **상세** 버튼으로 게시물을 열고, 내용을 고친 뒤 **저장**하면 수정된다.
- "게시하기"를 체크하지 않으면 **초안**으로 저장되어 앱에 노출되지 않는다.
- 삭제는 복구 불가 — 앱에서 감추기만 하려면 상세에서 "게시하기"를 해제한다.
- 이벤트 기간은 **날짜 단위**(`yyyy-MM-dd`)다. 공지는 비워둔다.
- 권한 없는 계정으로 로그인하면 안내와 함께 로그인 화면으로 되돌아간다.

Swagger로 직접 호출해도 된다: `/swagger-ui.html` → **Authorize** → `Bearer {JWT}` → **백오피스 - 공지·이벤트** 태그.

토큰만 있으면 curl로도 된다:

```bash
curl -X POST https://popo-run.ddns.net/admin/notices \
  -H "Authorization: Bearer {JWT}" -H "Content-Type: application/json" \
  -d '{"type":"NOTICE","title":"공지 제목","content":"본문","published":true}'
```

### 확인 방법

| 증상 | 원인 |
|------|------|
| `401 인증이 필요합니다` | 토큰 없음/만료/위조 |
| `403 권한이 없습니다` | role이 USER — UPDATE를 안 했거나 **재로그인을 안 함** |
| "카카오 웹 로그인이 설정되지 않았습니다" (503) | `kakao.rest-api-key` 미설정 (위 "최초 1회" 참고) |
| 카카오 화면에서 `KOE006`(redirect_uri 불일치) | 콘솔의 Redirect URI와 `kakao.redirect-uri`가 다름 — **경로와 끝의 `/`까지** 일치시킬 것 (도메인만 등록하면 안 됨) |
| "유효하지 않은 카카오 토큰입니다" | 토큰 교환 실패. **원인은 서버 로그에 카카오 응답이 그대로 남는다** — `journalctl -u popo-run -n 100 \| grep "카카오 토큰 교환 실패"` 로 `error_code` 확인 |
| ↳ 로그에 `KOE010` | Client Secret이 `사용함`인데 `kakao.client-secret` 미설정(또는 값 불일치) |
| ↳ 로그에 `KOE320` | 인가 코드가 만료·재사용됨 — 로그인을 다시 시도 |
| "가입된 회원이 아닙니다" | 해당 카카오 계정이 `users`에 없음 — 앱에서 먼저 가입 |
| "관리자 권한이 없는 계정입니다" | role이 USER — UPDATE를 안 했거나 **재로그인을 안 함** |

```sql
-- 권한이 실제로 들어갔는지 확인
SELECT id, nickname, role FROM users WHERE role = 'ADMIN';
```

---

## 외부 헬스체크 모니터링 (UptimeRobot)

> 서버가 죽어도 알아챌 방법이 없던 문제(심사 기간 무중단 필요)를 무료 외부 모니터로 해결. `GET /health`를 5분마다 감시하고, 장애/복구 시 이메일로 알린다. 감시 서버가 우리 인프라 밖(외부)에 있어 EC2가 통째로 죽어도 알림이 온다.

| 항목 | 값 |
|------|-----|
| 서비스 | UptimeRobot (무료 플랜, 비용 0) |
| 모니터 종류 | Keyword monitoring |
| 감시 URL | `https://popo-run.ddns.net/health` |
| 키워드 | `success` (정상 응답 `{"success":true,...}`에 항상 존재) |
| 알림 조건 | **키워드가 없을 때**(keyword doesn't exist) 장애로 간주 |
| 감시 주기 | 5분 (무료 플랜 최소 간격) |
| 알림 채널 | 이메일 (`rlawlstjd910@gmail.com`) — Down / Up 양쪽 |

### 동작 원리

- 정상: `/health`가 `200` + 본문에 `success` → 키워드 존재 → Up(초록)
- 장애: 앱이 죽으면 Nginx가 `502`를 반환(본문에 `success` 없음) → 키워드 없음 → Down 알림
- HTTP 상태코드가 아니라 **본문 키워드**로 판정하므로, 200이지만 엉뚱한 페이지가 뜨는 경우까지 걸러낸다.

### 검증 이력 (2026-07-23)

`sudo systemctl stop popo-run`으로 앱을 내려 실제 장애를 재현 → **5분 5초 만에 Down 감지 + 이메일 도착**, `start` 후 다음 체크에서 Up 복구 + 복구 이메일 도착. 양방향 알림 정상 확인.

> 알림이 안 오는 것 같으면: UptimeRobot 대시보드에서 모니터가 초록인지, 키워드 조건이 "doesn't exist"인지, 이메일 알림 채널이 체크됐는지 확인. (조건이 "exists"면 정상일 때 알림이 오고 장애 때 조용해지므로 정반대로 동작한다.)

---

## EC2 리소스 확인

```bash
free -h   # 메모리
df -h     # 디스크
uptime    # 업타임/부하
top       # 프로세스 전체
```
