package com.poporun.popo_run.pharmacy.dto;

import com.poporun.popo_run.pharmacy.entity.BusinessHour;
import com.poporun.popo_run.pharmacy.entity.Pharmacy;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

// 약국 정보 (앱 응답)
public record PharmacyResponse(
        @Schema(description = "약국명", example = "123약국")
        String name,
        @Schema(description = "주소", example = "부산광역시 서구 까치고개로 216-1 (아미동1가)")
        String address,
        @Schema(description = "전화번호 (없으면 null)", example = "051-241-0123")
        String tel,
        @Schema(description = "길 안내 (없으면 null)", example = "1호선 토성역 8번출구")
        String direction,
        @Schema(description = "출발/도착점 2km 이내로 매칭된 코스-구간들 (여러 구간에 걸칠 수 있음)",
                example = "[\"2-1\", \"2-2\"]")
        Set<String> sectionIds,
        @Schema(description = "요일별 영업시간. 키는 mon·tue·wed·thu·fri·sat·sun·holiday, "
                + "값은 {start, end} 4자리 시각. **정보가 없는 요일은 키 자체가 없다** "
                + "— 휴무라는 뜻이 아니라 원본에 시간 정보가 없다는 뜻이므로 '정보 없음'으로 표시할 것",
                example = "{\"mon\": {\"start\": \"0900\", \"end\": \"1800\"}}")
        Map<String, Hours> businessHours,
        @Schema(description = "위도", example = "35.0996")
        double lat,
        @Schema(description = "경도", example = "129.0195")
        double lng
) {

    public record Hours(
            @Schema(description = "시작 시각 (HHmm)", example = "0900") String start,
            @Schema(description = "종료 시각 (HHmm)", example = "1800") String end) {
    }

    public static PharmacyResponse from(Pharmacy pharmacy) {
        return new PharmacyResponse(
                pharmacy.getName(),
                pharmacy.getAddress(),
                pharmacy.getTel(),
                pharmacy.getDirection(),
                pharmacy.getSectionIds(),
                businessHours(pharmacy),
                pharmacy.getLat(),
                pharmacy.getLng());
    }

    // 정보가 있는 요일만 담는다 — 없는 요일을 null로 채우면 "쉰다"로 오해되기 쉽다
    private static Map<String, Hours> businessHours(Pharmacy pharmacy) {
        Map<String, Hours> hours = new LinkedHashMap<>();
        put(hours, "mon", pharmacy.getMonday());
        put(hours, "tue", pharmacy.getTuesday());
        put(hours, "wed", pharmacy.getWednesday());
        put(hours, "thu", pharmacy.getThursday());
        put(hours, "fri", pharmacy.getFriday());
        put(hours, "sat", pharmacy.getSaturday());
        put(hours, "sun", pharmacy.getSunday());
        put(hours, "holiday", pharmacy.getHoliday());
        return hours;
    }

    private static void put(Map<String, Hours> hours, String key, BusinessHour hour) {
        if (hour != null && hour.isPresent()) {
            hours.put(key, new Hours(hour.getStart(), hour.getEnd()));
        }
    }
}
