package com.boogirun.boogi_run.weather;

// 위경도(WGS84) → 기상청 단기예보 격자(nx, ny) 변환.
// 기상청 활용가이드의 Lambert Conformal Conic 투영 C 코드를 그대로 포팅.
public final class GridConverter {

    private static final double RE = 6371.00877;   // 지구 반경 (km)
    private static final double GRID = 5.0;         // 격자 간격 (km)
    private static final double SLAT1 = 30.0;       // 표준위도 1 (deg)
    private static final double SLAT2 = 60.0;       // 표준위도 2 (deg)
    private static final double OLON = 126.0;       // 기준점 경도 (deg)
    private static final double OLAT = 38.0;        // 기준점 위도 (deg)
    private static final double XO = 210.0 / GRID;  // 기준점 X 격자 (= 42)
    private static final double YO = 675.0 / GRID;  // 기준점 Y 격자 (= 135)

    public record Grid(int nx, int ny) {
    }

    private GridConverter() {
    }

    public static Grid toGrid(double lat, double lng) {
        double degrad = Math.PI / 180.0;
        double re = RE / GRID;
        double slat1 = SLAT1 * degrad;
        double slat2 = SLAT2 * degrad;
        double olon = OLON * degrad;
        double olat = OLAT * degrad;

        double sn = Math.tan(Math.PI * 0.25 + slat2 * 0.5) / Math.tan(Math.PI * 0.25 + slat1 * 0.5);
        sn = Math.log(Math.cos(slat1) / Math.cos(slat2)) / Math.log(sn);
        double sf = Math.tan(Math.PI * 0.25 + slat1 * 0.5);
        sf = Math.pow(sf, sn) * Math.cos(slat1) / sn;
        double ro = Math.tan(Math.PI * 0.25 + olat * 0.5);
        ro = re * sf / Math.pow(ro, sn);

        double ra = Math.tan(Math.PI * 0.25 + lat * degrad * 0.5);
        ra = re * sf / Math.pow(ra, sn);
        double theta = lng * degrad - olon;
        if (theta > Math.PI) {
            theta -= 2.0 * Math.PI;
        }
        if (theta < -Math.PI) {
            theta += 2.0 * Math.PI;
        }
        theta *= sn;

        int nx = (int) (ra * Math.sin(theta) + XO + 1.5);
        int ny = (int) (ro - ra * Math.cos(theta) + YO + 1.5);
        return new Grid(nx, ny);
    }
}
