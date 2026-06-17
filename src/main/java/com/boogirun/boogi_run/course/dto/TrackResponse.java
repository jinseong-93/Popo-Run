package com.boogirun.boogi_run.course.dto;

import java.util.List;

// 갈맷길 구간 경로 (지도 polyline용 좌표 배열)
public record TrackResponse(
        String section,    // 1-1
        int pointCount,
        List<Point> track
) {
}
