---
name: deploy
description: EC2 운영 서버 재배포 — jar 빌드 → scp 전송 → systemd 재시작 → 헬스체크. "배포해줘", "재배포", "서버에 올려줘" 요청 시 사용.
---

# EC2 재배포

> 상세 배경은 `docs/OPS_GUIDE.md` 참고. 초기 세팅은 `docs/DEPLOY_GUIDE.md`.

## 사전 확인

1. `git status`로 미커밋 변경이 있는지 확인하고, 있으면 사용자에게 알린다 (배포되는 코드와 리포 상태가 다를 수 있음).
2. 현재 브랜치를 확인해 사용자가 의도한 코드인지 알린다 (보통 develop).
3. **`application-prod.yml`의 필수 키가 모두 있는지 확인한다.** 파일 존재 여부만으로는 부족하다 —
   키가 빠져도 코드가 기본값(빈 문자열)을 쓰는 탓에 **서버는 정상 기동하고 헬스체크도 통과**한다.
   빠진 키가 있으면 빌드하지 말고 사용자에게 알린다. (값은 절대 출력하지 않는다 — 키 이름만)

```bash
Y=src/main/resources/application-prod.yml
for b in spring jwt galmaetgil kakao nmc; do
  grep -qE "^$b:" "$Y" || echo "❌ 누락: $b 블록"
done
# base-url·service-key는 galmaetgil과 nmc 양쪽에 있다. 파일 전체를 검색하면
# 한쪽이 빠져도 다른 쪽이 잡혀 통과하므로, 블록을 잘라내 그 안에서만 확인한다.
while IFS= read -r line; do
  set -- $line; b=$1; shift
  body=$(awk -v p="^$b:" '$0~p{f=1;next} /^[^[:space:]#]/{f=0} f' "$Y")
  for k in "$@"; do
    printf '%s\n' "$body" | grep -qE "^[[:space:]]*$k:" || echo "❌ 누락: $b.$k"
  done
done <<'BLOCKS'
spring url
jwt secret
galmaetgil base-url service-key
kakao rest-api-key client-secret redirect-uri withdraw-redirect-uri admin-key
nmc base-url service-key
BLOCKS
```

> **왜 넣었나 (2026-08-27):** 맥북의 `application-prod.yml`에 `kakao:` 블록이 통째로 없는 채로 빌드·배포돼
> **회원 탈퇴 시 카카오 unlink와 웹 탈퇴 페이지가 조용히 깨졌다.** 기동·헬스체크는 모두 정상이라
> 실제로 탈퇴를 눌러보기 전까지 아무도 몰랐다. 필요한 키 목록과 의미는 `docs/KAKAO_AUTH.md#환경변수` 참고.
>
> **블록 단위로 바꾼 이유 (2026-08-31):** 약국 API(`nmc`)를 추가하면서 `base-url`·`service-key`가
> `galmaetgil`과 이름이 겹쳤다. 기존처럼 파일 전체를 검색하면 **`nmc.service-key`가 없어도
> `galmaetgil` 것이 잡혀 통과**한다 — 검사가 있는데 못 걸러내는 게 더 위험해서 블록 단위로 고쳤다.

## 절차

```powershell
# 1. 빌드 (테스트 포함)
./gradlew build

# 2. jar 전송
scp -i "C:\key\popo-run-key.pem" "C:\Users\user\Desktop\KJS\Popo-Run\build\libs\popo-run.jar" ubuntu@13.125.247.155:~/

# 3. 서비스 재시작 + 상태 확인
ssh -i "C:\key\popo-run-key.pem" ubuntu@13.125.247.155 "sudo systemctl restart popo-run && sleep 5 && sudo systemctl status popo-run --no-pager -l | head -20"
```

## 배포 후 검증

```powershell
# 헬스체크 (success: true 확인)
curl.exe https://popo-run.ddns.net/health
```

- 실패(502 등) 시 로그 확인: `ssh ... "sudo journalctl -u popo-run -n 100 --no-pager"`
- 배치 적재 데이터 스키마가 바뀐 배포라면, 해당 테이블 재적재 필요 여부를 사용자에게 알린다
  (예: `course_track`은 비어 있을 때만 적재 → 테이블 비우고 재시작해야 반영).

## 주의

- 빌드 전 `src/main/resources/application-prod.yml` 존재 확인 (gitignore 파일 — 없으면 서버 기동 실패).
- 결과(성공/실패, 헬스체크 응답)를 사용자에게 명확히 보고한다.
