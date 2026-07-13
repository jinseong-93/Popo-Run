package com.boogirun.boogi_run.favorite.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// 회원의 갈맷길 구간 즐겨찾기 (같은 구간 중복 등록은 유니크 제약으로 차단)
@Entity
@Table(name = "course_favorite",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "section_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CourseFavorite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "section_id", nullable = false)
    private String sectionId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public CourseFavorite(Long userId, String sectionId) {
        this.userId = userId;
        this.sectionId = sectionId;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
