# EC2 초기 배포 가이드

> EC2 서버를 처음 세팅할 때 한 번만 수행하는 절차
> 운영 중 재배포/서버 관리는 [OPS_GUIDE.md](OPS_GUIDE.md) 참고

## 서버 정보

| 항목 | 값 |
|------|-----|
| EC2 퍼블릭 IP | `15.165.158.249` |
| 키 페어 경로 (Windows) | `C:\key\popo-run-key.pem` |
| 키 페어 경로 (macOS) | `~/key/popo-run-key.pem` |
| OS | Ubuntu 26.04 LTS |
| 도메인 | `popo-run.ddns.net` (no-ip.com) |
| 운영 URL | `https://popo-run.ddns.net` |

---

## 아키텍처

```
클라이언트 (React Native)
        ↓ HTTPS
    Nginx (80/443)          ← 리버스 프록시 + SSL 종료
        ↓ HTTP
  Spring Boot (8080)
        ↓
    MariaDB (3306)
```

- **Nginx**: 외부 요청을 받아 Spring Boot로 전달. HTTPS 인증서(Let's Encrypt)도 여기서 처리
- **systemd**: EC2 재부팅 시 자동으로 Spring Boot 재시작
- **no-ip.com**: 도메인 → EC2 IP 매핑 (DuckDNS 장애로 대체)

---

## 1단계 — EC2 접속 (로컬 터미널)

**Windows (PowerShell)**
```powershell
ssh -i "C:\key\popo-run-key.pem" ubuntu@15.165.158.249
```

**macOS / Linux**
```bash
ssh -i ~/key/popo-run-key.pem ubuntu@15.165.158.249
```

> 처음 접속 시 "Are you sure you want to continue connecting?" → `yes` 입력
>
> 키 파일 권한 오류 발생 시:
> - Windows:
>   ```powershell
>   icacls "C:\key\popo-run-key.pem" /inheritance:r /grant:r "$($env:USERNAME):(R)"
>   ```
> - macOS / Linux:
>   ```bash
>   chmod 400 ~/key/popo-run-key.pem
>   ```

---

## 2단계 — Java 설치 + 타임존 (EC2)

```bash
sudo apt update && sudo apt install -y openjdk-17-jdk
java -version
# openjdk version "17.0.x" 확인

# ⚠️ 타임존을 한국으로. 안 하면 EC2 기본값이 UTC라
#    앱의 LocalDateTime.now()·MariaDB NOW()·크론이 전부 9시간 어긋난다.
sudo timedatectl set-timezone Asia/Seoul
timedatectl   # Time zone: Asia/Seoul (KST, +0900) 확인
```

> 이미 운영 중인데 UTC로 돌고 있었다면: `sudo timedatectl set-timezone Asia/Seoul` 후
> `sudo systemctl restart mariadb && sudo systemctl restart popo-run`. 그 시점 이전 레코드는
> UTC 값으로 남는다(백필하지 않는 한). — 2026-09-09에 이 방식으로 전환.

---

## 3단계 — Nginx 설치 (EC2)

```bash
sudo apt install -y nginx
sudo systemctl start nginx
sudo systemctl enable nginx
```

---

## 4단계 — jar 빌드 및 전송 (로컬)

> ⚠️ 빌드 전 `src/main/resources/application-prod.yml`이 있어야 합니다 (gitignore라 새 환경에선 직접 생성). 빠지면 서버 기동 실패.
> 필요 설정:
> - `spring.datasource` — EC2 MariaDB (`localhost:3306/poporun`, 계정 `poporun`)
> - `spring.jpa` — `ddl-auto: update`, `show-sql: false`
> - `jwt.secret` (운영용 랜덤 32자 이상), `jwt.expiration`
> - `galmaetgil.base-url`, `galmaetgil.service-key` (공공데이터 발급 인증키)

빌드 결과물: `build/libs/popo-run.jar`

**Windows (PowerShell)**
```powershell
./gradlew bootJar
scp -i "C:\key\popo-run-key.pem" "C:\Users\user\Desktop\KJS\Popo-Run\build\libs\popo-run.jar" ubuntu@15.165.158.249:~/
```

**macOS / Linux**
```bash
./gradlew bootJar
scp -i ~/key/popo-run-key.pem build/libs/popo-run.jar ubuntu@15.165.158.249:~/
```

---

## 5단계 — 도메인 등록 (no-ip.com)

1. `https://www.noip.com` 접속 → 이메일로 회원가입
2. 로그인 후 **Dynamic DNS** → **No-IP Hostnames** 클릭
3. **Create Hostname** 클릭
   - Hostname: `popo-run`
   - Domain: `ddns.net`
   - IP: `15.165.158.249`
4. **Create Hostname** 클릭

> 주의: 무료 플랜은 30일마다 이메일로 갱신 확인 필요. 공모전 심사 전에 미리 갱신할 것

---

## 6단계 — MariaDB 설치 (EC2)

```bash
sudo apt install -y mariadb-server
sudo systemctl start mariadb
sudo systemctl enable mariadb
```

> DB 계정/스키마 생성, DBeaver 접속 설정은 [DB_GUIDE.md](DB_GUIDE.md) 참고

---

## 7단계 — Nginx 설정 (EC2)

```bash
sudo nano /etc/nginx/sites-available/popo-run
```

아래 내용 작성:

```nginx
server {
    listen 80;
    server_name popo-run.ddns.net;

    location / {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-Proto $scheme;   # 원래 프로토콜(https) 전달 — Swagger 등 HTTPS 인식용
    }
}
```

저장: `Ctrl+O` → Enter → `Ctrl+X`

```bash
sudo rm /etc/nginx/sites-enabled/default
sudo ln -s /etc/nginx/sites-available/popo-run /etc/nginx/sites-enabled/
sudo nginx -t
sudo systemctl restart nginx
```

---

## 8단계 — HTTPS 인증서 발급 (EC2)

```bash
sudo apt install -y certbot python3-certbot-nginx
sudo certbot --nginx -d popo-run.ddns.net
```

이메일 입력 → 약관 동의(Y) → 자동 설정 완료

확인: `https://popo-run.ddns.net/health`

> 인증서 만료일: 2026-10-13 (certbot이 자동 갱신)
>
> certbot 자동 적용 실패 시: Nginx 설정의 `server_name`을 `popo-run.ddns.net`으로 수정 후 재실행
> ```bash
> sudo certbot --nginx -d popo-run.ddns.net
> # 1: Attempt to reinstall this existing certificate 선택
> ```

---

## 9단계 — 백그라운드 실행 설정 (EC2)

SSH 종료 후에도 서버가 계속 실행되도록 systemd 서비스로 등록

### 9-0. 스왑 (RAM 1GB 인스턴스면 필수)

RAM 908MB에 MariaDB + JVM + Nginx가 같이 떠서 여유가 수십 MB뿐이다. 스왑이 없으면
배포 시(구/신 JVM 순간 공존) OOM-kill → 서버 전체 무응답. 2026-09-11에 이걸로 장애.

```bash
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile
sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
echo 'vm.swappiness=10' | sudo tee /etc/sysctl.d/99-swap.conf && sudo sysctl -p /etc/sysctl.d/99-swap.conf
```

### 9-1. systemd 서비스

```bash
sudo nano /etc/systemd/system/popo-run.service
```

아래 내용 작성:

```ini
[Unit]
Description=Popo Run Spring Boot App
After=network.target

[Service]
User=ubuntu
# JVM 튜닝: 힙 상한 고정 + SerialGC(1~2 vCPU엔 G1보다 가벼움)
# + TieredStopAtLevel=1(C2 JIT 생략 → 기동 CPU 스파이크 42s→20s)
# + ExitOnOutOfMemoryError(OOM 시 좀비로 안 남고 즉시 죽어 재시작)
ExecStart=/usr/bin/java -Xms128m -Xmx256m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:+ExitOnOutOfMemoryError -Dspring.profiles.active=prod -jar /home/ubuntu/popo-run.jar
Restart=always

[Install]
WantedBy=multi-user.target
```

저장: `Ctrl+O` → Enter → `Ctrl+X`

```bash
sudo systemctl daemon-reload
sudo systemctl start popo-run
sudo systemctl enable popo-run
sudo systemctl status popo-run
# Active: active (running) 확인
```

---

## 10단계 — S3 프로필 이미지 저장소 설정

프로필 이미지 업로드(`POST /users/me/profile-image`)는 S3에 저장합니다. 최초 1회 설정:

### 10-1. S3 버킷 생성
1. AWS 콘솔 → S3 → 버킷 만들기: 이름 `runimages` (실제 적용된 버킷명), 리전 `ap-northeast-2`
   (버킷명을 바꾸면 `application.yml`의 `aws.s3.bucket`과 아래 정책의 `Resource`도 함께 수정)
2. "퍼블릭 액세스 차단" 해제 후 버킷 정책으로 **읽기만** 공개:

```json
{
  "Version": "2012-10-17",
  "Statement": [{
    "Effect": "Allow",
    "Principal": "*",
    "Action": "s3:GetObject",
    "Resource": "arn:aws:s3:::runimages/*"
  }]
}
```

### 10-2. IAM 사용자 (최소 권한)
1. IAM → 사용자 생성 (예: `popo-run-s3`) → 액세스 키 발급
2. 인라인 정책으로 해당 버킷의 쓰기/삭제만 허용:

```json
{
  "Version": "2012-10-17",
  "Statement": [{
    "Effect": "Allow",
    "Action": ["s3:PutObject", "s3:DeleteObject"],
    "Resource": "arn:aws:s3:::runimages/*"
  }]
}
```

### 10-3. EC2에 자격증명 주입 (systemd 환경변수 파일)

```bash
sudo nano /etc/popo-run.env
```

```ini
AWS_ACCESS_KEY_ID=발급받은_액세스_키
AWS_SECRET_ACCESS_KEY=발급받은_시크릿_키
```

```bash
sudo chmod 600 /etc/popo-run.env   # 소유자만 읽기 (키 노출 방지)
```

`popo-run.service`의 `[Service]` 섹션에 한 줄 추가:

```ini
EnvironmentFile=/etc/popo-run.env
```

```bash
sudo systemctl daemon-reload
sudo systemctl restart popo-run
```

> ⚠️ AWS 액세스 키는 절대 Git에 올리지 않는다 (yml 하드코딩 금지). 로컬에서 업로드를 테스트하려면 같은 환경변수를 로컬에도 설정.

---

## 트러블슈팅

| 증상 | 원인 | 해결 |
|------|------|------|
| SSH 접속 시 `bad permissions` | 키 파일 권한 과다 | `icacls` 로 권한 제한 |
| `502 Bad Gateway` | Spring Boot 미실행 | `sudo systemctl start popo-run` |
| certbot 자동 적용 실패 | `server_name _` 로 설정됨 | `server_name popo-run.ddns.net` 으로 수정 후 재발급 |
| 8080 포트 직접 접속 불가 | EC2 보안 그룹 미설정 | AWS 콘솔 → 보안 그룹 → 인바운드 8080 추가 |
