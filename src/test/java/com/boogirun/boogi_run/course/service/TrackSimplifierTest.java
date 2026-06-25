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
    void 목표보다_많으면_target개로_솎고_양끝점을_유지한다() {
        List<Point> points = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            points.add(new Point(i, i));
        }

        List<Point> result = trackSimplifier.simplify(points, 200);

        assertEquals(200, result.size());
        assertEquals(points.get(0), result.get(0));        // 첫 점 유지
        assertEquals(points.get(999), result.get(199));    // 끝 점 유지
    }

    @Test
    void 목표보다_적으면_그대로_반환한다() {
        List<Point> points = List.of(new Point(1, 1), new Point(2, 2));

        assertSame(points, trackSimplifier.simplify(points, 200));
    }
}
