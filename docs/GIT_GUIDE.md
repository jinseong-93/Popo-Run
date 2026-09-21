# Git 가이드

## 브랜치 전략 (Git Flow)

```
main
 └── develop
       └── feature/기능명
```

| 브랜치 | 용도 |
|--------|------|
| `main` | 배포 완료된 안정 버전 |
| `develop` | 개발 통합 브랜치 |
| `feature/기능명` | 기능 개발 |

## 작업 방식 (하이브리드)

| 작업 종류 | 방식 |
|-----------|------|
| 문서 수정, 설정 변경 등 작은 작업 | develop에 직접 커밋 + push |
| 기능 개발 (며칠 걸리는 작업) | feature 브랜치 → PR → develop |

> **모든 작업의 기본 종착지는 `develop`까지다.** `main` 반영(릴리스)은 사용자가 직접 하거나, 사용자가 명시적으로 지시했을 때만 한다 (자동으로 `develop → main` 하지 않는다).

> **판단 기준**
> - **새 도메인 · 새 엔드포인트 · 기능 추가는 규모나 소요 시간과 무관하게 "기능 개발"** → feature 브랜치 + PR. (한 세션 안에 끝나도 마찬가지)
> - 문서/설정/오타/소규모 버그 수정만 develop 직접 커밋 + push.
> - develop이 빌드 안 되는 상태로 머물 수 있는 작업이면 feature 브랜치.
> - **애매하면 develop에 직접 push하지 말고, feature 브랜치로 가거나 먼저 확인할 것.**
> - **main에는 직접 push도, 자동 릴리스(develop → main)도 하지 않는다.** main 반영은 전적으로 사용자가 직접 하거나 명시적으로 지시한 경우에만 한다.

---

## 작은 작업 플로우 (develop 직접 push)

```bash
git checkout develop
git pull origin develop

# 작업 후
git diff                  # push 전 셀프 검토
git add 파일명
git commit -m "docs: 변경 설명"
git push origin develop
```

---

## 커밋 메시지 규칙

```
feat     : 새로운 기능
fix      : 버그 수정
docs     : 문서 수정
style    : 코드 포맷팅
refactor : 리팩토링
test     : 테스트 코드
chore    : 빌드/설정 변경
```

예시:
```
feat: 관광지 검색 API 추가
fix: 로그인 토큰 만료 버그 수정
docs: README 배포 방법 추가
```

> 형식: `타입: 요약`. 본문이 필요하면 빈 줄 뒤에 상세 설명을 덧붙인다.
> AI(Claude)가 만든 커밋은 메시지 끝에 아래 트레일러를 포함한다:
> ```
> Co-Authored-By: Claude <noreply@anthropic.com>
> ```

---

## 기능 개발 전체 플로우

### 1. feature 브랜치 생성

```bash
git checkout develop
git pull origin develop
git checkout -b feature/기능명
```

> 브랜치 생성 전 반드시 pull — 로컬 develop이 오래된 상태에서 작업을 시작하는 것을 방지

### 2. 작업 후 커밋

```bash
git add 파일명
git commit -m "feat: 기능 설명"
```

### 3. feature 브랜치 push

```bash
git push origin feature/기능명
```

### 4. PR 생성 (feature → develop)

```bash
gh pr create --title "feat: 기능 설명" --body "변경 내용 요약" --base develop
```

### 5. PR 머지 (+ feature 브랜치 자동 삭제)

```bash
gh pr merge --merge --delete-branch
```

> `--delete-branch`가 원격/로컬 feature 브랜치 삭제까지 처리

### 6. 로컬 develop 업데이트

```bash
git checkout develop
git pull origin develop
```

---

## main 반영 (릴리스)

> AI/기본 작업 플로우는 **develop까지만** 진행한다. `main`으로의 머지는 **사용자가 직접 하거나, 사용자가 명시적으로 "릴리스/main 반영"을 지시한 경우에만** 수행한다.
>
> 사용자가 지시했을 때의 참고 절차:
> ```bash
> gh pr create --base main --head develop --title "release: 배포 설명"
> gh pr merge --merge
> ```

> 참고: EC2 배포는 로컬에서 jar를 빌드해 전송하는 방식이라(자세한 절차는 `docs/OPS_GUIDE.md`) main 반영과는 별개다.

---

## 현재 상태 확인

```bash
git status
git log --oneline -10
git branch
```
