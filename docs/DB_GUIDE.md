# DB 가이드

> MariaDB 설치, 계정/스키마 설정, 로컬 접속 방법

## DB 정보

| 항목 | 값 |
|------|-----|
| 종류 | MariaDB 11.x |
| Host | EC2 localhost (외부 직접 접속 불가) |
| Port | `3306` |
| Database | `boogirun` |
| Username | `boogirun` |

---

## EC2 MariaDB 초기 설치

```bash
sudo apt install -y mariadb-server
sudo systemctl start mariadb
sudo systemctl enable mariadb
```

보안 설정:
```bash
sudo mariadb-secure-installation
```

| 질문 | 입력 |
|------|------|
| Enter current password for root | 그냥 Enter |
| Switch to unix_socket authentication | `n` |
| Change the root password | `y` → 비밀번호 설정 |
| Remove anonymous users | `y` |
| Disallow root login remotely | `y` |
| Remove test database | `y` |
| Reload privilege tables | `y` |

---

## DB 및 유저 생성

```bash
sudo mariadb -u root -p
```

```sql
CREATE DATABASE boogirun CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'boogirun'@'localhost' IDENTIFIED BY '비밀번호';
GRANT ALL PRIVILEGES ON boogirun.* TO 'boogirun'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

---

## DBeaver 접속 (SSH 터널링)

> 3306 포트를 외부에 열지 않고 SSH를 통해 안전하게 접속

### Main 탭

| 항목 | 값 |
|------|-----|
| Server Host | `localhost` |
| Port | `3306` |
| Database | `boogirun` |
| Username | `boogirun` |
| Password | `boogi` |

### SSH 탭

- `Use SSH Tunnel` 체크

| 항목 | 값 |
|------|-----|
| Host/IP | `13.125.247.155` |
| Port | `22` |
| User Name | `ubuntu` |
| Authentication Method | `Public Key` |
| Private Key (Windows) | `C:\key\boogi-run-key.pem` |
| Private Key (macOS) | `~/key/boogi-run-key.pem` |

---

## Spring Boot 연결 설정

`src/main/resources/application-prod.yml` (gitignore 처리됨)

```yaml
spring:
  datasource:
    url: jdbc:mariadb://localhost:3306/boogirun?characterEncoding=UTF-8&serverTimezone=Asia/Seoul
    username: boogirun
    password: boogi
    driver-class-name: org.mariadb.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
```
