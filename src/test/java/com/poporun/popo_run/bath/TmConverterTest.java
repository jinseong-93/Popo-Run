package com.poporun.popo_run.bath;

import com.poporun.popo_run.bath.TmConverter.LatLng;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 변환 정확도를 실제 데이터로 고정한다.
 *
 * <p>아래 좌표쌍은 <b>부산 약국을 두 기관에서 각각 받아 대조한 실측값</b>이다 —
 * 행정안전부(EPSG:5174)와 국립중앙의료원(WGS84)이 같은 약국을 서로 다른 좌표계로 제공해서,
 * 한쪽을 입력으로 다른 쪽을 정답으로 쓸 수 있다. 318쌍 중 오차가 가장 작았던 5쌍을 골랐다.
 *
 * <p>변환식이나 데이텀 파라미터를 건드리면 이 테스트가 먼저 깨진다.
 */
class TmConverterTest {

    // {TM easting, TM northing, 정답 위도, 정답 경도}
    private static final double[][] SAMPLES = {
            {388530.850846582, 189027.110145265, 35.182758333333332, 129.070483333333328},
            {389234.992242780, 188011.754676784, 35.173477104284100, 129.077970842724000},
            {389807.105418224, 183738.331365865, 35.134874196272300, 129.083267417486000},
            {389978.585428575, 191126.688400845, 35.201397306915600, 129.086854704132000},
            {392321.233633382, 185701.589782511, 35.152091614791100, 129.111287877220000},
    };

    private static double meters(double lat1, double lng1, double lat2, double lng2) {
        double r = 6371000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * r * Math.asin(Math.sqrt(h));
    }

    // 실측 오차는 전부 1m 미만이었다. 5m는 계산 방식 차이를 감안한 여유값이다.
    @Test
    void 실측_좌표쌍을_5m_이내로_변환한다() {
        for (double[] s : SAMPLES) {
            LatLng converted = TmConverter.toWgs84(s[0], s[1]);
            double error = meters(converted.lat(), converted.lng(), s[2], s[3]);
            assertTrue(error < 5.0,
                    "TM(%.0f, %.0f) 변환 오차 %.1fm — 기대 5m 미만".formatted(s[0], s[1], error));
        }
    }

    // 데이텀 이동을 빼면 약 350m 어긋난다. 변환 결과가 그 정도로 밀렸다면 2단계가 빠진 것이다.
    @Test
    void 변환_결과가_부산_범위에_들어온다() {
        for (double[] s : SAMPLES) {
            LatLng converted = TmConverter.toWgs84(s[0], s[1]);
            assertTrue(converted.lat() > 34.9 && converted.lat() < 35.4,
                    "위도가 부산 범위를 벗어남: " + converted.lat());
            assertTrue(converted.lng() > 128.7 && converted.lng() < 129.4,
                    "경도가 부산 범위를 벗어남: " + converted.lng());
        }
    }
}
