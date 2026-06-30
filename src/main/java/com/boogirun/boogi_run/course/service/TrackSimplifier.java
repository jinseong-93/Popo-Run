package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.course.dto.Point;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class TrackSimplifier {

    private static final double METERS_PER_DEG = 111_320.0;  // 위도 1도 ≈ 111.32km

    // Douglas-Peucker: 직선에서 허용오차(epsilon, m)보다 벗어나는 굴곡 점만 남긴다.
    // 균등 샘플링과 달리 곡선은 점을 살리고 직선은 버려, 확대해도 길을 가로지르지 않는다. 양 끝점은 항상 유지.
    public List<Point> simplify(List<Point> points, double epsilonMeters) {
        if (points.size() <= 2) {
            return points;
        }
        boolean[] keep = new boolean[points.size()];
        keep[0] = true;
        keep[points.size() - 1] = true;
        // 경도는 위도에 따라 실제 거리가 줄어듦 → 해당 위도의 cos로 축척 보정 (구간 범위가 좁아 첫 점 기준이면 충분)
        double lonScale = Math.cos(Math.toRadians(points.get(0).lat()));
        mark(points, 0, points.size() - 1, epsilonMeters, lonScale, keep);

        List<Point> result = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            if (keep[i]) {
                result.add(points.get(i));
            }
        }
        return result;
    }

    // [start, end] 구간에서 두 끝점을 이은 직선과 가장 먼 점이 epsilon을 넘으면 살리고 양쪽을 재귀
    private void mark(List<Point> pts, int start, int end, double epsilon, double lonScale, boolean[] keep) {
        double maxDist = -1;
        int farthest = -1;
        for (int i = start + 1; i < end; i++) {
            double d = perpDistanceMeters(pts.get(i), pts.get(start), pts.get(end), lonScale);
            if (d > maxDist) {
                maxDist = d;
                farthest = i;
            }
        }
        if (maxDist > epsilon) {
            keep[farthest] = true;
            mark(pts, start, farthest, epsilon, lonScale, keep);
            mark(pts, farthest, end, epsilon, lonScale, keep);
        }
    }

    // 점 p에서 직선 a-b까지의 수직거리(m). 위경도를 평면 미터로 환산해 외적/길이로 계산.
    private double perpDistanceMeters(Point p, Point a, Point b, double lonScale) {
        double px = (p.lng() - a.lng()) * lonScale * METERS_PER_DEG;
        double py = (p.lat() - a.lat()) * METERS_PER_DEG;
        double bx = (b.lng() - a.lng()) * lonScale * METERS_PER_DEG;
        double by = (b.lat() - a.lat()) * METERS_PER_DEG;

        double segLen = Math.hypot(bx, by);
        if (segLen == 0.0) {
            return Math.hypot(px, py);  // a == b
        }
        return Math.abs(bx * py - by * px) / segLen;
    }
}
