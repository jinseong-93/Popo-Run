package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.course.dto.Point;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class GpxParser {

    // GPX의 <trkpt lat="..." lon="..."> 좌표만 추출.
    // <wpt>(코스 인증대 등 웨이포인트)도 lat/lon을 갖지만 트랙 경로가 아니므로 <trkpt로 한정한다.
    private static final Pattern TRKPT = Pattern.compile("<trkpt\\s+lat=\"([0-9.]+)\"\\s+lon=\"([0-9.]+)\"");

    public List<Point> parse(String gpxContent) {
        List<Point> points = new ArrayList<>();
        Matcher matcher = TRKPT.matcher(gpxContent);
        while (matcher.find()) {
            double lat = round6(Double.parseDouble(matcher.group(1)));
            double lng = round6(Double.parseDouble(matcher.group(2)));
            points.add(new Point(lat, lng));
        }
        return points;
    }

    // 소수점 6자리(~0.1m)면 충분하므로 응답 크기를 줄이기 위해 반올림
    private double round6(double value) {
        return Math.round(value * 1_000_000d) / 1_000_000d;
    }
}
