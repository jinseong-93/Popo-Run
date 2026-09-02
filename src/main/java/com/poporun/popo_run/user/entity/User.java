package com.poporun.popo_run.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long kakaoId;

    // 대소문자 무시는 DB 콜레이션(utf8mb4_unicode_ci)이 처리한다 — Runner와 runner는 같은 닉네임으로 본다
    @Column(nullable = false, unique = true)
    private String nickname;

    // 온보딩(기본정보 입력) 전에는 비어 있을 수 있음
    private String name;

    // 카카오 이메일 동의 시 가입 때 초기값으로 저장, 이후 사용자가 수정 가능
    private String email;

    private String profileImage;

    // 백오피스 권한 — 기존 회원(컬럼 추가 이전 가입)은 null이라 getRole()에서 USER로 취급
    @Enumerated(EnumType.STRING)
    private UserRole role;

    // 약관 동의 시각 — 필수 3종은 가입 시 함께 기록, 마케팅(선택)은 미동의면 null
    private LocalDateTime termsAgreedAt;

    private LocalDateTime privacyAgreedAt;

    private LocalDateTime locationAgreedAt;

    private LocalDateTime marketingAgreedAt;

    // 푸시 알림 수신 동의 — 미동의면 null. 마케팅 동의와 별개로 관리한다.
    // 이 값이 있는 회원에게만 서버가 푸시(FCM/APNs)를 발송한다.
    private LocalDateTime pushAgreedAt;

    // 코스 이탈 알림 on/off — 이탈 감지와 알림 표시는 앱이 한다.
    // 서버는 기기를 바꾸거나 앱을 다시 깔아도 설정이 유지되도록 값만 보관한다.
    @Column(nullable = false)
    private boolean courseDeviationAlert = true;

    @Column(nullable = false)
    private LocalDateTime lastLoginAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public User(Long kakaoId, String nickname, String email, String profileImage) {
        this.kakaoId = kakaoId;
        this.nickname = nickname;
        this.email = email;
        this.profileImage = profileImage;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.lastLoginAt = this.createdAt;
    }

    // 컬럼 추가 이전에 가입한 회원은 role이 null → 일반 사용자로 취급
    public UserRole getRole() {
        return role == null ? UserRole.USER : role;
    }

    public void updateLastLogin() {
        this.lastLoginAt = LocalDateTime.now();
    }

    public void updateProfileImage(String profileImage) {
        this.profileImage = profileImage;
    }

    // 가입 시 약관 동의 기록 — 필수 3종은 동의해야만 가입되므로 함께 기록, 마케팅·푸시는 동의한 경우만
    public void agreeConsents(boolean marketing, boolean push) {
        LocalDateTime now = LocalDateTime.now();
        this.termsAgreedAt = now;
        this.privacyAgreedAt = now;
        this.locationAgreedAt = now;
        this.marketingAgreedAt = marketing ? now : null;
        this.pushAgreedAt = push ? now : null;
    }

    // 마케팅 수신 동의는 가입 후에도 철회·재동의 가능 (미전송이면 변경 없음)
    public void updateMarketingConsent(Boolean agreed) {
        if (agreed == null) {
            return;
        }
        this.marketingAgreedAt = agreed ? LocalDateTime.now() : null;
    }

    // 푸시 수신 동의도 가입 후 철회·재동의 가능 (미전송이면 변경 없음)
    public void updatePushConsent(Boolean agreed) {
        if (agreed == null) {
            return;
        }
        this.pushAgreedAt = agreed ? LocalDateTime.now() : null;
    }

    // 코스 이탈 알림 on/off (미전송이면 변경 없음)
    public void updateCourseDeviationAlert(Boolean enabled) {
        if (enabled == null) {
            return;
        }
        this.courseDeviationAlert = enabled;
    }

    // 보낸 필드만 갱신 (null·빈 문자열은 무시). 닉네임 중복 검사는 서비스에서 미리 한다
    public void updateProfile(String name, String email, String nickname) {
        if (name != null && !name.isBlank()) {
            this.name = name;
        }
        if (email != null && !email.isBlank()) {
            this.email = email;
        }
        if (nickname != null && !nickname.isBlank()) {
            // 앞뒤 공백은 저장하지 않는다 — " 러너"와 "러너"가 다른 닉네임이 되면 사용자가 헷갈린다
            this.nickname = nickname.trim();
        }
    }
}
