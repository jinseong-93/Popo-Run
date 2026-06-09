# 빌드 가이드

## 빌드 명령어

```powershell
./gradlew bootJar
```

## 빌드 결과물

| 항목 | 내용 |
|------|------|
| 경로 | `build/libs/` |
| 파일명 | `boogi-run.jar` |
| 전체 경로 | `C:\Users\user\Desktop\김진성\Boogi-Run\build\libs\boogi-run.jar` |

> `build.gradle`에 `archiveFileName = 'boogi-run.jar'` 설정으로 파일명 고정

## EC2 전송 명령어

```powershell
scp -i "C:\key\boogi-run-key.pem" "C:\Users\user\Desktop\김진성\Boogi-Run\build\libs\boogi-run.jar" ubuntu@13.125.247.155:~/
```

## 운영 서버

| 항목 | 값 |
|------|-----|
| 도메인 | `boogi-run.ddns.net` (no-ip.com) |
| 운영 URL | `https://boogi-run.ddns.net` |
| 헬스체크 | `https://boogi-run.ddns.net/health` |
