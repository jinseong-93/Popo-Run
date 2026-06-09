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

---

## 기능 개발 플로우

### 1. feature 브랜치 생성

```powershell
git checkout develop
git checkout -b feature/기능명
```

### 2. 작업 후 커밋

```powershell
git add 파일명
git commit -m "feat: 기능 설명"
```

### 3. develop 머지 후 push

```powershell
git checkout develop
git merge feature/기능명
git push origin develop
```

### 4. feature 브랜치 삭제

```powershell
git branch -d feature/기능명
```

---

## 배포 플로우 (기능 완성 후)

```powershell
git checkout main
git merge develop
git push origin main
```

---

## 현재 상태 확인

```powershell
git status
git log --oneline -10
git branch
```
