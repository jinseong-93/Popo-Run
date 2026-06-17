package com.boogirun.boogi_run.course.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 갈맷길 구간별 경로 좌표 (GPX 파싱 결과를 구간당 1행에 JSON으로 저장)
@Entity
@Table(name = "course_track")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CourseTrack {

    @Id
    private String section;  // 1-1

    @Column(nullable = false)
    private int pointCount;

    // [{"lat":35.31,"lng":129.26}, ...] 좌표 배열 JSON
    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String trackJson;

    @Builder
    public CourseTrack(String section, int pointCount, String trackJson) {
        this.section = section;
        this.pointCount = pointCount;
        this.trackJson = trackJson;
    }
}
