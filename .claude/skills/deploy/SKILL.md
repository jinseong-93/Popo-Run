---
name: deploy
description: EC2 운영 서버 재배포 — jar 빌드 → scp 전송 → systemd 재시작 → 헬스체크. "배포해줘", "재배포", "서버에 올려줘" 요청 시 사용.
---

# EC2 재배포

> 상세 배경은 `docs/OPS_GUIDE.md` 참고. 초기 세팅은 `docs/DEPLOY_GUIDE.md`.

## 사전 확인

1. `git status`로 미커밋 변경이 있는지 확인하고, 있으면 사용자에게 알린다 (배포되는 코드와 리포 상태가 다를 수 있음).
2. 현재 브랜치를 확인해 사용자가 의도한 코드인지 알린다 (보통 develop).

## 절차

```powershell
# 1. 빌드 (테스트 포함)
./gradlew build

# 2. jar 전송
scp -i "C:\key\boogi-run-key.pem" "C:\Users\user\Desktop\김진성\Boogi-Run\build\libs\boogi-run.jar" ubuntu@13.125.247.155:~/

# 3. 서비스 재시작 + 상태 확인
ssh -i "C:\key\boogi-run-key.pem" ubuntu@13.125.247.155 "sudo systemctl restart boogi-run && sleep 5 && sudo systemctl status boogi-run --no-pager -l | head -20"
```

## 배포 후 검증

```powershell
# 헬스체크 (success: true 확인)
curl.exe https://boogi-run.ddns.net/health
```

- 실패(502 등) 시 로그 확인: `ssh ... "sudo journalctl -u boogi-run -n 100 --no-pager"`
- 배치 적재 데이터 스키마가 바뀐 배포라면, 해당 테이블 재적재 필요 여부를 사용자에게 알린다
  (예: `course_track`은 비어 있을 때만 적재 → 테이블 비우고 재시작해야 반영).

## 주의

- 빌드 전 `src/main/resources/application-prod.yml` 존재 확인 (gitignore 파일 — 없으면 서버 기동 실패).
- 결과(성공/실패, 헬스체크 응답)를 사용자에게 명확히 보고한다.
