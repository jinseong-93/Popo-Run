package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.course.dto.Point;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class TrackSimplifier {

    // 균등 간격으로 target개만 추려낸다 (첫/끝 점은 항상 유지). 지도 표시용으로 충분.
    public List<Point> simplify(List<Point> points, int target) {
        if (points.size() <= target) {
            return points;
        }
        List<Point> result = new ArrayList<>(target);
        double step = (double) (points.size() - 1) / (target - 1);
        for (int i = 0; i < target; i++) {
            result.add(points.get((int) Math.round(i * step)));
        }
        return result;
    }
}
