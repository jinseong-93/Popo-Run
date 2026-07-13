# 운영 가이드

> 서버 운영 중 자주 쓰는 명령어 모음
> 초기 EC2 세팅은 [DEPLOY_GUIDE.md](DEPLOY_GUIDE.md) 참고

## 서버 접속 (로컬 터미널)

**Windows (PowerShell)**
```powershell
ssh -i "C:\key\boogi-run-key.pem" ubuntu@13.125.247.155
```

**macOS / Linux**
```bash
ssh -i ~/key/boogi-run-key.pem ubuntu@13.125.247.155
```

---

## 재배포 (코드 변경 후)

### 1. 로컬에서

**Windows (PowerShell)**
```powershell
./gradlew bootJar
scp -i "C:\key\boogi-run-key.pem" "C:\Users\user\Desktop\김진성\Boogi-Run\build\libs\boogi-run.jar" ubuntu@13.125.247.155:~/
```

**macOS / Linux**
```bash
./gradlew bootJar
scp -i ~/key/boogi-run-key.pem build/libs/boogi-run.jar ubuntu@13.125.247.155:~/
```

### 2. EC2에서

```bash
# 서비스 재시작
sudo systemctl restart boogi-run

# 상태 확인
sudo systemctl status boogi-run
```

---

## 서버 상태 확인

```bash
# 앱 실행 상태
sudo systemctl status boogi-run

# 앱 로그 실시간
sudo journalctl -u boogi-run -f

# 최근 로그 100줄
sudo journalctl -u boogi-run -n 100

# 8080 포트 프로세스 확인
lsof -i:8080

# 배포된 jar 파일 확인
ls -lh ~/boogi-run.jar
```

---

## 서비스 제어

```bash
sudo systemctl start boogi-run    # 시작
sudo systemctl stop boogi-run     # 중지
sudo systemctl restart boogi-run  # 재시작
```

---

## 서버 설정 파일

| 경로 | 내용 |
|------|------|
| `/etc/systemd/system/boogi-run.service` | systemd 유닛 (jar 실행, `EnvironmentFile` 포함) |
| `/etc/boogi-run.env` | AWS 자격증명 환경변수 (S3 프로필 이미지 업로드용, chmod 600) |

> 유닛 파일이나 env 파일을 수정한 뒤에는 `sudo systemctl daemon-reload && sudo systemctl restart boogi-run` 필요.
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

## EC2 리소스 확인

```bash
free -h   # 메모리
df -h     # 디스크
uptime    # 업타임/부하
top       # 프로세스 전체
```
