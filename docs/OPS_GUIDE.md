# 운영 가이드

> 서버 운영 중 자주 쓰는 명령어 모음
> 초기 EC2 세팅은 [DEPLOY_GUIDE.md](DEPLOY_GUIDE.md) 참고

## 서버 접속 (로컬 터미널)

**Windows (PowerShell)**
```powershell
ssh -i "C:\key\popo-run-key.pem" ubuntu@13.125.247.155
```

**macOS / Linux**
```bash
ssh -i ~/key/popo-run-key.pem ubuntu@13.125.247.155
```

---

## 재배포 (코드 변경 후)

### 1. 로컬에서

**Windows (PowerShell)**
```powershell
./gradlew bootJar
scp -i "C:\key\popo-run-key.pem" "C:\Users\user\Desktop\김진성\Popo-Run\build\libs\popo-run.jar" ubuntu@13.125.247.155:~/
```

**macOS / Linux**
```bash
./gradlew bootJar
scp -i ~/key/popo-run-key.pem build/libs/popo-run.jar ubuntu@13.125.247.155:~/
```

### 2. EC2에서

```bash
# 서비스 재시작
sudo systemctl restart popo-run

# 상태 확인
sudo systemctl status popo-run
```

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

# 스크립트 배치 (로컬에서 scp -i "C:\key\popo-run-key.pem" scripts/db-backup.sh ubuntu@13.125.247.155:~/ 로 전송)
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

## EC2 리소스 확인

```bash
free -h   # 메모리
df -h     # 디스크
uptime    # 업타임/부하
top       # 프로세스 전체
```
