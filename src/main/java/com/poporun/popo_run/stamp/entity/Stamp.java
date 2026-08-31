package com.poporun.popo_run.stamp.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 스탬프 마스터 — "어떤 스탬프가 존재하는가".
 *
 * <p>완주 스탬프는 코스 데이터에서 파생 생성한다({@code StampService#syncCompletionStamps}).
 * {@code code}가 자연키라 몇 번을 다시 동기화해도 중복이 생기지 않는다.
 */
@Entity
@Table(name = "stamp",
        uniqueConstraints = @UniqueConstraint(name = "uk_stamp_code", columnNames = "code"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Stamp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 자연키 (예: COMPLETION:1-1). 동기화를 여러 번 돌려도 중복 생성되지 않게 하는 기준
    @Column(nullable = false, length = 50)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StampType type;

    // 구간에 묶인 스탬프면 구간 식별자, 구간과 무관한 스탬프면 null
    @Column(name = "section_id", length = 10)
    private String sectionId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 255)
    private String description;

    @Column(length = 500)
    private String imageUrl;

    @Builder
    private Stamp(String code, StampType type, String sectionId,
                  String name, String description, String imageUrl) {
        this.code = code;
        this.type = type;
        this.sectionId = sectionId;
        this.name = name;
        this.description = description;
        this.imageUrl = imageUrl;
    }

    // 구간 완주 스탬프의 자연키
    public static String completionCode(String sectionId) {
        return StampType.COMPLETION + ":" + sectionId;
    }
}
