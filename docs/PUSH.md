# 푸시 알림 (Kakao Push)

> 폰에 뜨는 푸시 알림 연동. 인앱 알림함(`notification/`)과는 별개 — 인앱 알림 중 **일부만** 폰 푸시로도 내보낸다.
> 현재 트리거: **이벤트 게시 시**뿐. 대상: **푸시 수신 동의 + 기기 토큰 등록** 회원.

---

## 왜 Kakao Push인가

폰 푸시의 전송망은 **APNs**(iOS)·**FCM**(Android) 둘뿐이고, 어느 방식이든 Firebase 프로젝트 + Apple 개발자 계정(APNs 키)이 필요하다. **Kakao Push**는 그 위에 얹힌 카카오 릴레이 계층으로:

- 백엔드에 새 의존성·자격증명 파일이 없다 — `RestClient` + **이미 있는 `kakao.admin-key`**(탈퇴 unlink에 쓰던 것).
- `bypass` 모드로 호출한다 → 토큰은 우리 `devices` 테이블이 소스이고, 발송 시 `push_token`을 그대로 실어 보낸다. 카카오는 APNs/FCM 중계만 한다.
- `users.id`(Long)를 그대로 카카오 푸시 `uuid`로 쓴다.

대가: 네트워크 홉 1개 추가, 전송 실패는 동기 응답이 아니라 `return_url` 웹훅(미구현), 문서·커뮤니티가 얇음. 공모전 규모에선 수용.

전체 비교는 이 결정을 내린 조사 문서 참고(제공사 후보: FCM 직접 vs Kakao Push).

---

## 1회 셋업 (사람이 하는 작업)

코드로 안 되는 부분. 순서대로.

### 1. Firebase 프로젝트

- Firebase 콘솔 → **프로젝트 생성**.
- 프로젝트 설정 → 서비스 계정 → **비공개 키 생성**(JSON). → 이 JSON을 **Kakao 콘솔에 업로드**(3번). 우리 서버·리포에는 두지 않는다(로컬 `C:\key\`에 보관).
- Android/iOS 앱 등록(`google-services.json` / `GoogleService-Info.plist`)은 프론트가 이 프로젝트에서 한다 → 아래 "프론트엔드 작업 A".

### 2. Apple APNs 키 (iOS)

- Apple Developer → Certificates, Identifiers & Profiles → Keys → **APNs Auth Key(.p8) 생성**.
- **Key ID · Team ID · 번들 ID**를 함께 메모. → Kakao 콘솔에 업로드(3번).

### 3. Kakao 개발자 콘솔 — Push 제품

- 내 애플리케이션 → **푸시(Push) 활성화**.
- **Android**: 1번의 Firebase 서비스 계정 JSON 업로드.
- **iOS**: 2번의 APNs .p8 키 + Key ID / Team ID / 번들 ID 등록. (인증서 비밀번호가 빈 문자열이면 안 됨.)
- (선택) 앱 → 어드민 키 → **호출 허용 IP**에 EC2 IP(`13.125.247.155`) 등록.
- `application-prod.yml`의 `kakao.admin-key`는 이미 있다(탈퇴 unlink용). 그대로 쓴다.

---

## 프론트엔드 작업 (RN 앱)

> 백엔드는 발송·동의·토큰 저장만 한다. 아래는 앱이 해야 하는 부분.

### A. Firebase 앱 등록 — 설정 파일 확보 *(테스트 필수)*

- 백엔드가 만든 **Firebase 프로젝트에 초대**받는다. (다른 Firebase 프로젝트를 이미 쓰고 있으면 어느 프로젝트로 통일할지 백엔드와 협의.)
- **Android 앱**(패키지명) 등록 → `google-services.json` → `android/app/`.
- **iOS 앱**(번들 ID) 등록 → `GoogleService-Info.plist` → Xcode 프로젝트에 추가.

### B. Apple APNs 자격증명 → 백엔드에 전달 *(iOS 테스트 필수)*

- **APNs 인증키 `.p8`** + **Key ID** + **Team ID** + **iOS 번들 ID**. (팀 계정 공용 키라 이미 만들어져 있을 수 있음 — `.p8`은 생성 시 1회만 다운로드되므로 원본 보관자가 공유.)
- Xcode: **Push Notifications** capability + **Background Modes → Remote notifications** 활성화.

### C. 토큰 등록 + 동의 *(테스트 필수)*

- `@react-native-firebase/app`, `@react-native-firebase/messaging` 설치 후 리빌드.
- 앱 시작/로그인 후:
  - OS 알림 권한 요청 (`messaging().requestPermission()` — iOS 필수, Android 13+ `POST_NOTIFICATIONS`).
  - `messaging().getToken()` → **`PUT /users/me/device { deviceToken, deviceOs: "ANDROID"|"IOS" }`**.
  - `messaging().onTokenRefresh(t => PUT /users/me/device …)` — 토큰이 바뀔 때마다. **이게 필수** (로그인만으로는 토큰 변경을 못 따라감).
  - (편의) `POST /auth/kakao`에도 `deviceToken`·`deviceOs`를 실어 최초 등록을 겸할 수 있음. 같은 upsert.
- **푸시 수신 동의** UI:
  - 가입 동의 화면 → `POST /auth/kakao`의 `consents.push`(boolean).
  - 마이페이지 토글 → `PATCH /users/me { pushAgreed: true|false }`. 현재값은 `GET /users/me`의 `pushAgreed`.

### D. 수신 · 딥링크 *(도착 확인 후)*

- 포그라운드: `messaging().onMessage(...)` — 앱이 직접 알림 UI 표시.
- 백그라운드/종료: 시스템이 트레이에 자동 표시(`notification` / `aps.alert` 기준).
- 탭: `onNotificationOpenedApp` / `getInitialNotification` → `remoteMessage.data`의 `type`·`target_id`로 화면 이동.
  - 이벤트 푸시: `type: "EVENT"`, `target_id: <noticeId>` → 이벤트 상세(`GET /notices/{noticeId}`).
- ⚠️ 푸시 페이로드에는 **개인 `notificationId`가 없다**(`type` + `target_id`만). 인앱 알림함의 읽음 처리(`PATCH /notifications/{id}/read`)는 알림함 화면에서 하던 대로.

> **최소 테스트 범위는 A·B·C.** D는 "푸시가 도착하는지" 확인 후 붙이면 된다.

---

## 런타임 흐름

```
[토큰 등록]
앱: 권한 허용 → getToken() → PUT /users/me/device
서버: devices 테이블 업서트 (유저당 1행)  ← 기존 코드

[발송] — 이벤트 게시 시
관리자: PATCH /admin/notices/{id} { published: true }  (초안 → 게시)
NoticeService.notifyPublished
  → NotificationService.notifyNoticePublished(noticeId, EVENT, title)
      → 인앱 알림 fan-out (Notification 행 전 회원 1건씩)  ← 기존
      → type == EVENT 이면 PushSender.sendEvent(noticeId, title)  ← 신규, @Async
          → 대상: pushAgreedAt != null  AND  devices 토큰 보유
          → 회원별 KakaoPushClient.send(userId, token, os, content)
              → POST https://kapi.kakao.com/v2/push/send
                 헤더 Authorization: KakaoAK {admin-key}
                 Content-Type: application/x-www-form-urlencoded  ← JSON 아님 (application/json이면 code:-2)
                 폼 필드 bypass=true
                         uuids=["{userId}"]                        ← JSON 배열을 문자열로
                         push_message={ for_fcm|for_apns:{ push_token, notification|message, custom_field } }  ← JSON을 문자열로
          → 실패는 건너뛰고 로그 (카카오/FCM 장애가 이벤트 게시를 막지 않도록)
카카오 → APNs/FCM → 기기
```

- **os 분기**: `DeviceOs.IOS` → `for_apns`(`message`=`"{제목}: {본문}"` 문자열 + `apns_env`), 그 외 → `for_fcm`(`notification`={title,body}). 한 기기라 한쪽만 채운다.
- **`apns_env`**: `kakao.push-apns-env` 설정값(`sandbox`|`production`, 카카오 기본 `production`). **개발 빌드 토큰은 `sandbox`** 라야 APNs가 전달한다 — 릴리스 빌드 전환 시 `production` 으로. (`@Value` 기본값은 `production`, 운영 yml 이 현재 `sandbox`)
- **딥링크 data**: `custom_field.type`(= `EVENT`), `custom_field.target_id`(= noticeId).
- **문구**: 인앱 알림과 동일 — 제목 `새 이벤트가 등록되었습니다`, 본문 = 공지 제목.

---

## 동의 게이팅

- `User.pushAgreedAt`(nullable). 이 값이 있는 회원에게만 발송.
- 가입 시: `POST /auth/kakao`의 `consents.push` → `User.agreeConsents(marketing, push)`.
- 가입 후 토글: `PATCH /users/me`의 `pushAgreed` → `User.updatePushConsent(...)`. `GET /users/me`에 `pushAgreed`로 조회.
- 마케팅 동의(`marketingAgreedAt`)와 **완전히 별개**다.

---

## 코드 위치

| | |
|---|---|
| `notification/push/KakaoPushClient.java` | 카카오 `/v2/push/send` 호출(bypass). **form-urlencoded**로 전송, `return_url`(설정 시) 포함. 어드민 키 없으면 스킵 |
| `notification/push/PushSender.java` | `@Async` fan-out. 동의+토큰 보유 회원 필터, 개별 실패 삼킴 |
| `notification/push/PushFeedbackController.java` | `POST /push/kakao/feedback` — 카카오 발송 실패 콜백 수신(공개, form-urlencoded) |
| `notification/push/PushFeedbackService.java` | 실패 토큰이 현재 `devices`의 그 토큰이면 삭제(FCM 대체 토큰 오면 갱신) |
| `notification/push/PushContent.java` | `{ title, body, type, targetId }` |
| `notification/service/NotificationService.java` | `notifyNoticePublished`에서 `type == EVENT`면 `pushSender.sendEvent(...)` |
| `user/entity/User.java` | `pushAgreedAt` + `agreeConsents(marketing, push)` + `updatePushConsent` |

설정 키: `kakao.admin-key` 재사용 + `kakao.push-return-url`(운영만, 비우면 콜백 미요청). `@EnableAsync`는 기존.

---

## 아직 안 된 것

- **죽은 토큰 정리** — ✅ `return_url` 웹훅(`POST /push/kakao/feedback`) 구현. 카카오가 실패 시 `userId`·`pushToken`(FCM bypass면 `newPushToken`)을 form-urlencoded로 POST → 그 토큰이면 삭제/갱신. **단 카카오는 실패 사유 문자열은 주지 않는다**(토큰만). 운영 배포 후 `kakao.push-return-url` 이 카카오 콘솔 허용 도메인/설정과 맞는지 확인 필요.
- **트리거 확대** — 공지·스탬프 등은 협의 후 `NotificationService`에 연결.
- **다기기** — `devices`는 유저당 1행. 여러 기기 동시 지원은 토큰 단위 행 분리 필요.
- **fan-out 배치** — 지금은 회원별 1콜. 회원 수가 크면 카카오 `uuids`(≤100/콜)로 묶는 최적화.

## 검증 방법

- 실기기(Android + iOS 각 1대)에서 `PUT /users/me/device`로 토큰 등록 + `pushAgreed=true` → 백오피스에서 이벤트 공지를 **초안→게시** 전환 → 두 기기에 알림 수신 확인.
- 앱을 백그라운드/포그라운드 각각에서 확인(트레이 알림 vs `onMessage`).
- 알림 탭 → `custom_field`로 이벤트 상세 화면 이동 확인.
