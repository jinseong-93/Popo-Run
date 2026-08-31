package com.poporun.popo_run.bath;

/**
 * EPSG:5174(Bessel 1841 / 보정 중부원점 TM) → WGS84 위경도 변환.
 *
 * <p>행정안전부 표준데이터(목욕장업 등)가 이 좌표계로 좌표를 준다. 두 단계다 —
 * ① TM 역투영으로 Bessel 타원체 위경도를 얻고, ② 지오센트릭 3-파라미터 이동으로 WGS84로 옮긴다.
 * <b>②를 빼면 약 350m 어긋난다</b>(실측값, 아래 참고).
 *
 * <p><b>정확도 검증:</b> 부산 약국 318곳을 행정안전부(TM)와 국립중앙의료원(WGS84) 양쪽에서 받아
 * 대조했다. 오차 중앙값 4.2m, 75%가 10m 이내, 92%가 100m 이내. 데이텀 이동을 빼면 중앙값이
 * 347.8m로 튀어 이 단계가 필수임을 확인했다. 검증에 쓴 좌표쌍은 {@code TmConverterTest}에 남겼다.
 *
 * <p>라이브러리(proj4j) 대신 직접 구현했다. 어차피 EPSG:5174의 towgs84 파라미터를 지정하고
 * 그 값이 맞는지 검증해야 하는데, 그 검증을 이미 마쳤으므로 의존성만 늘어난다.
 * 기상청 격자 변환({@code GridConverter})도 같은 방식으로 직접 구현돼 있다.
 */
public final class TmConverter {

    // Bessel 1841 타원체
    private static final double A = 6377397.155;
    private static final double F = 1 / 299.1528128;
    private static final double E2 = 2 * F - F * F;
    private static final double EP2 = E2 / (1 - E2);

    // EPSG:5174 투영 파라미터 (보정 중부원점)
    private static final double K0 = 1.0;
    private static final double FALSE_EASTING = 200000.0;
    private static final double FALSE_NORTHING = 500000.0;
    private static final double LAT_ORIGIN = Math.toRadians(38.0);
    private static final double LON_ORIGIN = Math.toRadians(127.0028902777778);

    // Bessel(한국측지계) → WGS84 지오센트릭 이동량 (m). 여러 파라미터 셋 중 실측 오차가 가장 작았다.
    private static final double DX = -146.43;
    private static final double DY = 507.89;
    private static final double DZ = 681.46;

    // WGS84 타원체
    private static final double A_WGS = 6378137.0;
    private static final double F_WGS = 1 / 298.257223563;
    private static final double E2_WGS = 2 * F_WGS - F_WGS * F_WGS;

    private static final double M0 = meridianArc(LAT_ORIGIN);

    public record LatLng(double lat, double lng) {
    }

    private TmConverter() {
    }

    public static LatLng toWgs84(double easting, double northing) {
        double x = easting - FALSE_EASTING;
        double y = northing - FALSE_NORTHING;

        // ① TM 역투영 → Bessel 타원체 위경도
        double m = M0 + y / K0;
        double mu = m / (A * (1 - E2 / 4 - 3 * E2 * E2 / 64 - 5 * Math.pow(E2, 3) / 256));
        double e1 = (1 - Math.sqrt(1 - E2)) / (1 + Math.sqrt(1 - E2));
        double phi1 = mu
                + (3 * e1 / 2 - 27 * Math.pow(e1, 3) / 32) * Math.sin(2 * mu)
                + (21 * e1 * e1 / 16 - 55 * Math.pow(e1, 4) / 32) * Math.sin(4 * mu)
                + (151 * Math.pow(e1, 3) / 96) * Math.sin(6 * mu)
                + (1097 * Math.pow(e1, 4) / 512) * Math.sin(8 * mu);

        double cosPhi1 = Math.cos(phi1);
        double sinPhi1 = Math.sin(phi1);
        double c1 = EP2 * cosPhi1 * cosPhi1;
        double t1 = Math.tan(phi1) * Math.tan(phi1);
        double n1 = A / Math.sqrt(1 - E2 * sinPhi1 * sinPhi1);
        double r1 = A * (1 - E2) / Math.pow(1 - E2 * sinPhi1 * sinPhi1, 1.5);
        double d = x / (n1 * K0);

        double lat = phi1 - (n1 * Math.tan(phi1) / r1) * (d * d / 2
                - (5 + 3 * t1 + 10 * c1 - 4 * c1 * c1 - 9 * EP2) * Math.pow(d, 4) / 24
                + (61 + 90 * t1 + 298 * c1 + 45 * t1 * t1 - 252 * EP2 - 3 * c1 * c1) * Math.pow(d, 6) / 720);
        double lng = LON_ORIGIN + (d
                - (1 + 2 * t1 + c1) * Math.pow(d, 3) / 6
                + (5 - 2 * c1 + 28 * t1 - 3 * c1 * c1 + 8 * EP2 + 24 * t1 * t1) * Math.pow(d, 5) / 120) / cosPhi1;

        return besselToWgs84(lat, lng);
    }

    // ② Bessel 위경도 → 지오센트릭 좌표 → 이동 → WGS84 위경도
    private static LatLng besselToWgs84(double lat, double lng) {
        double n = A / Math.sqrt(1 - E2 * Math.sin(lat) * Math.sin(lat));
        double x = n * Math.cos(lat) * Math.cos(lng) + DX;
        double y = n * Math.cos(lat) * Math.sin(lng) + DY;
        double z = n * (1 - E2) * Math.sin(lat) + DZ;

        double p = Math.sqrt(x * x + y * y);
        double phi = Math.atan2(z, p * (1 - E2_WGS));
        // 높이를 모르는 상태라 반복으로 수렴시킨다 (부산 위도에서 5회면 mm 단위로 안정)
        for (int i = 0; i < 8; i++) {
            double nw = A_WGS / Math.sqrt(1 - E2_WGS * Math.sin(phi) * Math.sin(phi));
            double h = p / Math.cos(phi) - nw;
            phi = Math.atan2(z, p * (1 - E2_WGS * nw / (nw + h)));
        }
        return new LatLng(Math.toDegrees(phi), Math.toDegrees(Math.atan2(y, x)));
    }

    private static double meridianArc(double phi) {
        return A * ((1 - E2 / 4 - 3 * E2 * E2 / 64 - 5 * Math.pow(E2, 3) / 256) * phi
                - (3 * E2 / 8 + 3 * E2 * E2 / 32 + 45 * Math.pow(E2, 3) / 1024) * Math.sin(2 * phi)
                + (15 * E2 * E2 / 256 + 45 * Math.pow(E2, 3) / 1024) * Math.sin(4 * phi)
                - (35 * Math.pow(E2, 3) / 3072) * Math.sin(6 * phi));
    }
}
