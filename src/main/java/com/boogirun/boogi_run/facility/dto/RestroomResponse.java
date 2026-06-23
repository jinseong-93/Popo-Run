package com.boogirun.boogi_run.facility.dto;

import com.boogirun.boogi_run.facility.entity.Restroom;

// 갈맷길 화장실 정보 (앱 응답)
public record RestroomResponse(
        String name,          // 이름
        String type,          // 구분 (공중화장실 등)
        String roadAddress,   // 도로명주소
        String jibunAddress,  // 지번주소
        boolean unisex,       // 남녀공용 여부
        String tel,           // 전화번호
        String openTime,      // 이용가능시간
        String alarmBell,     // 비상벨 여부
        String sectionId,     // 코스-구간 (예: 2-2)
        double lat,           // 위도
        double lng            // 경도
) {

    public static RestroomResponse from(Restroom restroom) {
        return new RestroomResponse(
                restroom.getName(),
                restroom.getType(),
                restroom.getRoadAddress(),
                restroom.getJibunAddress(),
                restroom.isUnisex(),
                restroom.getTel(),
                restroom.getOpenTime(),
                restroom.getAlarmBell(),
                restroom.getSectionId(),
                restroom.getLat(),
                restroom.getLng());
    }
}
