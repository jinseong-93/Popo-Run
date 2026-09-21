package com.poporun.popo_run.stamp.dto;

import com.poporun.popo_run.stamp.entity.Stamp;
import com.poporun.popo_run.stamp.entity.StampType;
import com.poporun.popo_run.stamp.entity.UserStamp;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

// 스탬프 1개 + 내 획득 현황 (스탬프북 화면용)
public record StampResponse(
        @Schema(description = "스탬프 ID", example = "1")
        Long stampId,

        @Schema(description = "스탬프 종류", example = "COMPLETION")
        StampType type,

        @Schema(description = "묶인 갈맷길 구간 — 구간과 무관한 스탬프면 null", example = "1-1")
        String sectionId,

        @Schema(description = "이름", example = "1-1 구간 완주")
        String name,

        @Schema(description = "설명 (없으면 null)", example = "1코스")
        String description,

        @Schema(description = "뱃지 이미지 URL (없으면 null)")
        String imageUrl,

        @Schema(description = "내가 획득했는지", example = "true")
        boolean acquired,

        @Schema(description = "획득 횟수 — 미획득이면 0. 같은 구간을 다시 완주하면 올라간다", example = "5")
        int count,

        @Schema(description = "가장 최근 획득 시각 — 미획득이면 null", example = "2026-08-31T09:12:00")
        LocalDateTime acquiredAt
) {

    public static StampResponse of(Stamp stamp, UserStamp acquired) {
        return new StampResponse(
                stamp.getId(),
                stamp.getType(),
                stamp.getSectionId(),
                stamp.getName(),
                stamp.getDescription(),
                stamp.getImageUrl(),
                acquired != null,
                acquired == null ? 0 : acquired.getCount(),
                acquired == null ? null : acquired.getAcquiredAt());
    }
}
