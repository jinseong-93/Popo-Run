package com.poporun.popo_run.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
// 회원당 1행 — 동시 등록 레이스로 중복이 쌓이면 findByUserId가 NonUniqueResultException으로 터진다
@Table(name = "devices", uniqueConstraints = @UniqueConstraint(name = "uk_devices_user_id", columnNames = "user_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Device {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeviceOs os;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public Device(User user, String token, DeviceOs os) {
        this.user = user;
        this.token = token;
        this.os = os;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    // 앱 재설치/기기 변경으로 푸시 토큰이 바뀌면 갱신
    public void updateToken(String token, DeviceOs os) {
        this.token = token;
        this.os = os;
    }
}
