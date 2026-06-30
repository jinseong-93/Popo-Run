package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.course.dto.Point;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class TrackSimplifierTest {

    private final TrackSimplifier trackSimplifier = new TrackSimplifier();

    @Test
    void 점이_2개이하면_그대로_반환한다() {
        List<Point> points = List.of(new Point(35.1, 129.1), new Point(35.2, 129.2));

        assertSame(points, trackSimplifier.simplify(points, 5.0));
    }

    @Test
    void 직선상의_점들은_양끝만_남긴다() {
        // 같은 위도에서 경도만 증가 → 모두 일직선 위 → 중간 점은 모두 제거
        List<Point> points = new ArrayList<>();
        for (int i = 0; i <= 10; i++) {
            points.add(new Point(35.1, 129.1 + i * 0.001));
        }

        List<Point> result = trackSimplifier.simplify(points, 5.0);

        assertEquals(2, result.size());
        assertEquals(points.get(0), result.get(0));
        assertEquals(points.get(10), result.get(1));
    }

    @Test
    void 허용오차를_벗어나는_굴곡은_살리고_안쪽은_버린다() {
        Point a = new Point(35.1, 129.1);
        Point mid = new Point(35.1001, 129.1005);  // 직선 a-b에서 약 11m 벗어남
        Point b = new Point(35.1, 129.101);
        List<Point> points = List.of(a, mid, b);

        // 11m > 5m → 굴곡으로 보고 유지
        assertEquals(3, trackSimplifier.simplify(points, 5.0).size());
        // 11m < 20m → 직선으로 보고 제거
        assertEquals(2, trackSimplifier.simplify(points, 20.0).size());
    }
}
