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
}
