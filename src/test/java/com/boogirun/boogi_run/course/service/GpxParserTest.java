package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.course.dto.Point;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GpxParserTest {

    private final GpxParser gpxParser = new GpxParser();

    @Test
    void trkpt_좌표를_추출하고_6자리로_반올림한다() {
        String gpx = "<gpx><trk><trkseg>"
                + "<trkpt lat=\"35.315959295482756\" lon=\"129.26213856800447\"><ele>13</ele></trkpt>"
                + "<trkpt lat=\"35.244598123\" lon=\"129.221069456\"></trkpt>"
                + "</trkseg></trk></gpx>";

        List<Point> points = gpxParser.parse(gpx);

        assertEquals(2, points.size());
        assertEquals(35.315959, points.get(0).lat());
        assertEquals(129.262139, points.get(0).lng());
        assertEquals(35.244598, points.get(1).lat());
        assertEquals(129.221069, points.get(1).lng());
    }

    @Test
    void trkpt가_없으면_빈_리스트를_반환한다() {
        assertTrue(gpxParser.parse("<gpx></gpx>").isEmpty());
    }

    @Test
    void wpt_웨이포인트는_트랙에서_제외한다() {
        // 실제 GPX는 </trk> 뒤에 인증대 등 <wpt>를 두는데, 이를 트랙 점으로 넣으면 경로가 튄다.
        String gpx = "<gpx><trk><trkseg>"
                + "<trkpt lat=\"35.180697\" lon=\"129.204736\"></trkpt>"
                + "</trkseg></trk>"
                + "<wpt lat=\"35.244551\" lon=\"129.221068\"><name>기장군청 인증대</name></wpt>"
                + "</gpx>";

        List<Point> points = gpxParser.parse(gpx);

        assertEquals(1, points.size());
        assertEquals(35.180697, points.get(0).lat());
        assertEquals(129.204736, points.get(0).lng());
    }
}
