package com.boogirun.boogi_run.favorite.dto;

import com.boogirun.boogi_run.course.entity.Course;
import com.boogirun.boogi_run.favorite.entity.CourseFavorite;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

// 내 즐겨찾기 목록용 — 즐겨찾기한 구간의 코스 정보 포함
public record FavoriteResponse(
        @Schema(description = "코스-구간 식별자", example = "1-1")
        String sectionId,
        @Schema(description = "코스명", example = "1코스")
        String courseName,
        @Schema(description = "구간명", example = "1-1 구간")
        String sectionName,
        @Schema(description = "구간 상세 (거리/시간)", example = "임랑 - (2.5km/50분) - 칠암")
        String routeDetail,
        @Schema(description = "난이도 (하/중/상)", example = "하")
        String difficulty,
        @Schema(description = "코스 이미지 URL", example = "https://.../tour0101.jpg")
        String imageUrl,
        @Schema(description = "즐겨찾기 등록 시각", example = "2026-07-13T14:00:00")
        LocalDateTime createdAt
) {

    public static FavoriteResponse of(CourseFavorite favorite, Course course) {
        return new FavoriteResponse(
                course.getSectionId(),
                course.getCourseName(),
                course.getSectionName(),
                course.getRouteDetail(),
                course.getDifficulty(),
                course.getImageUrl(),
                favorite.getCreatedAt());
    }
}
