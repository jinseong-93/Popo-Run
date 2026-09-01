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
   **이 스킬 파일의 스크립트를 그대로 실행할 것** — 기억에 있는 키 목록을 다시 타이핑하지 않는다.
   키 목록은 갱신되는데 기억은 갱신되지 않는다 (2026-09-01 장애의 직접 원인).
   설정 키를 추가·삭제했다면 `src/main/resources/application-prod.yml.example`도 같이 갱신한다.

```bash
python3 - <<'EOF'
import io, re, glob
def keys(path):
    out=set(); stack=[]
    for line in io.open(path, encoding='utf-8'):
        if not line.strip() or line.strip().startswith('#'): continue
        indent=len(line)-len(line.lstrip())
        m=re.match(r'^\s*([A-Za-z0-9_.-]+):', line)
        if not m: continue
        while stack and stack[-1][0]>=indent: stack.pop()
        stack.append((indent, m.group(1)))
        out.add('.'.join(k for _,k in stack))
    return out

have = keys('src/main/resources/application.yml') | keys('src/main/resources/application-prod.yml')
need = set()
for f in glob.glob('src/main/java/**/*.java', recursive=True):
    # 기본값이 없는 @Value만 — 없으면 스프링 기동 자체가 실패한다
    need |= set(re.findall(r'\$\{([A-Za-z0-9._-]+)\}', io.open(f, encoding='utf-8').read()))

missing = sorted(k for k in need if k not in have)
print('\n'.join('❌ 누락: ' + k for k in missing) or f'✅ 필수 키 {len(need)}개 모두 존재')
EOF
```

> **왜 넣었나 (2026-08-27):** 맥북의 `application-prod.yml`에 `kakao:` 블록이 통째로 없는 채로 빌드·배포돼
> **회원 탈퇴 시 카카오 unlink와 웹 탈퇴 페이지가 조용히 깨졌다.** 기동·헬스체크는 모두 정상이라
> 실제로 탈퇴를 눌러보기 전까지 아무도 몰랐다. 필요한 키 목록과 의미는 `docs/KAKAO_AUTH.md#환경변수` 참고.
>
> **코드에서 유도하는 방식으로 바꾼 이유 (2026-09-01):** 키 목록을 사람이 관리하니
> **목록 자체가 낡는다.** 약국 API가 추가되며 `nmc`가 필요해졌는데, 갱신 전 목록으로 검사한
> 배포가 나가 **운영이 기동 실패로 내려갔다**(재시작 루프 → 502). 이제 `@Value("${...}")` 중
> **기본값이 없는 것**(없으면 기동 실패하는 것)을 코드에서 긁어 yml과 대조하므로, 새 키가 생겨도
> 목록을 고칠 필요가 없다. 아래는 그전 방식의 기록이다.
>
> **블록 단위로 바꿨던 이유 (2026-08-31):** 약국 API(`nmc`)를 추가하면서 `base-url`·`service-key`가
> `galmaetgil`과 이름이 겹쳤다. 기존처럼 파일 전체를 검색하면 **`nmc.service-key`가 없어도
> `galmaetgil` 것이 잡혀 통과**한다 — 검사가 있는데 못 걸러내는 게 더 위험해서 블록 단위로 고쳤다.

## 절차

```powershell
# 1. 빌드 (테스트 포함)
./gradlew build

# 2. 기존 jar 백업 (롤백 수단 — 덮어쓰면 이전 버전이 사라진다)
ssh -i "{키}" ubuntu@13.125.247.155 "cp ~/popo-run.jar ~/popo-run.jar.bak"

# 3. jar 전송
scp -i "C:\key\popo-run-key.pem" "C:\Users\user\Desktop\KJS\Popo-Run\build\libs\popo-run.jar" ubuntu@13.125.247.155:~/

# 4. 서비스 재시작 + 상태 확인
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

## 롤백

배포 후 기동에 실패하면(재시작 루프 → 502) 백업본으로 되돌린다.

```bash
ssh -i "{키}" ubuntu@13.125.247.155 "cp ~/popo-run.jar.bak ~/popo-run.jar && sudo systemctl restart popo-run"
```

> **왜 필요한가 (2026-09-01):** 설정 누락으로 기동 실패한 jar을 올렸는데, 배포가 같은 경로에
> 덮어쓰는 방식이라 **이전 jar이 사라져 롤백할 수단이 없었다.** 값이 남아 있는 곳이 다른 PC의
> gitignore 파일뿐이라 복구가 길어졌다.

## 주의

- 빌드 전 `src/main/resources/application-prod.yml` 존재 확인 (gitignore 파일 — 없으면 서버 기동 실패).
- 결과(성공/실패, 헬스체크 응답)를 사용자에게 명확히 보고한다.
