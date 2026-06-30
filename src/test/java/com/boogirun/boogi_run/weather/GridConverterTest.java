package com.boogirun.boogi_run.weather;

import com.boogirun.boogi_run.weather.GridConverter.Grid;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GridConverterTest {

    @Test
    void 기상청_가이드_예시값과_일치한다() {
        // 가이드 C코드 예시: lon=126.929810, lat=37.488201 → X=59, Y=125
        assertThat(GridConverter.toGrid(37.488201, 126.929810))
                .isEqualTo(new Grid(59, 125));
    }

    @Test
    void 서울시청_좌표는_60_127격자다() {
        // 서울시청 (37.5665, 126.9780) → 기상청 격자 60, 127 (공식 예보지점 좌표)
        assertThat(GridConverter.toGrid(37.5665, 126.9780))
                .isEqualTo(new Grid(60, 127));
    }

    @Test
    void 부산_갈맷길_광안리_좌표를_부산격자로_변환한다() {
        // 광안리(약 35.1537, 129.1185) → 부산권 격자여야 함 (nx 95~100, ny 73~78)
        Grid g = GridConverter.toGrid(35.1537, 129.1185);
        System.out.println("[광안리 출발점] 격자 nx=" + g.nx() + ", ny=" + g.ny());
        assertThat(g.nx()).isBetween(95, 100);
        assertThat(g.ny()).isBetween(73, 78);
    }
}
