# 로컬 개발 환경 가이드

> DB가 EC2에 있으므로, 로컬 서버 실행 전 SSH 터널을 먼저 열어야 합니다.

## 아키텍처

```
로컬 Spring Boot (8080)
        ↓
  SSH 터널 (localhost:3306)
        ↓
  EC2 MariaDB (3306)
```

---

## 1단계 — SSH 터널 열기

터미널 창 하나를 열고 아래 명령어 실행 (개발하는 동안 계속 열어둘 것):

**Windows (PowerShell)**
```powershell
ssh -i "C:\key\popo-run-key.pem" -L 3306:localhost:3306 ubuntu@15.165.158.249 -N
```

**macOS / Linux**
```bash
ssh -i ~/key/popo-run-key.pem -L 3306:localhost:3306 ubuntu@15.165.158.249 -N
```

> 이 창을 닫으면 DB 연결이 끊어집니다.

---

## 2단계 — 로컬 서버 실행

다른 터미널에서:

**Windows (PowerShell)**
```powershell
./gradlew bootRun --args='--spring.profiles.active=local'
```

**macOS / Linux**
```bash
./gradlew bootRun --args='--spring.profiles.active=local'
```

---

## 프로필 설정

| 프로필 | 설정 파일 | 용도 |
|--------|-----------|------|
| `local` | `application-local.yml` | 로컬 개발 (SSH 터널 통해 EC2 DB 접속) |
| `prod` | `application-prod.yml` | EC2 운영 서버 |

`application-local.yml` 위치: `src/main/resources/`

> `application-local.yml`은 `.gitignore`에 포함되어 있어 GitHub에 올라가지 않습니다.
> 새 PC에서 작업 시 직접 생성해야 합니다.

### AWS 자격증명 (프로필 이미지 업로드 테스트 시)

프로필 이미지 업로드(`POST /users/me/profile-image`)는 S3 키가 필요합니다. 환경변수 없이도 서버 기동은 되고, 업로드 호출 시에만 503으로 실패합니다.

```powershell
# Windows — 영구 등록 (새 터미널/IDE 재시작 후 적용)
setx AWS_ACCESS_KEY_ID "액세스키ID"
setx AWS_SECRET_ACCESS_KEY "비밀키"
```

키 발급 절차는 `DEPLOY_GUIDE.md` 10-2 참고. **키를 yml이나 코드에 넣지 말 것.**

### application-local.yml 내용

```yaml
spring:
  datasource:
    url: jdbc:mariadb://localhost:3306/poporun?characterEncoding=UTF-8&serverTimezone=Asia/Seoul
    username: poporun
    password: popo
    driver-class-name: org.mariadb.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: validate   # SSH 터널로 운영 DB에 붙으므로 스키마를 절대 바꾸지 않는다
    show-sql: true
```

> ⚠️ **`ddl-auto`는 반드시 `validate`.** 로컬 서버는 터널로 **운영 DB**에 붙는다 — `update`면 로컬 실행만으로
> 운영 스키마가 바뀐다. 엔티티에 컬럼을 추가했다면 서버 기동 전에 DB에 `ALTER TABLE`을 먼저 적용해야 한다
> (안 하면 기동 시 스키마 검증 실패).

---

## 트러블슈팅

| 증상 | 원인 | 해결 |
|------|------|------|
| `Communications link failure` | SSH 터널 미실행 | 1단계 터널 먼저 실행 |
| `Access denied for user` | DB 계정 오류 | `application-local.yml` 비밀번호 확인 |
| 터널 연결 끊김 | 네트워크 불안정 | 터널 명령어 재실행 |
| 이미지 업로드만 503 | AWS 환경변수 미설정 | 위 "AWS 자격증명" 섹션대로 설정 후 서버 재시작 |
