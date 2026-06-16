package com.boogirun.boogi_run.course.dto;

import com.boogirun.boogi_run.course.dto.GalmaetgilApiResponse.Item;

// 갈맷길 코스 구간 정보 (공공 API 필드를 의미 있는 이름으로 변환)
public record CourseResponse(
        String courseName,   // 코스명 (1코스)
        String courseType,   // 코스타입
        String sectionName,  // 구간명 (1-1 구간)
        String route,        // 전체 경유지
        String routeDetail,  // 구간 상세 (거리/시간)
        String difficulty,   // 난이도 (하/중/상)
        String imageUrl      // 코스 이미지 URL
) {

    public static CourseResponse from(Item item) {
        return new CourseResponse(
                item.kosNm(),
                item.kosType(),
                item.title(),
                item.kosTxt(),
                item.txt1(),
                item.txt2(),
                item.img());
    }
}
