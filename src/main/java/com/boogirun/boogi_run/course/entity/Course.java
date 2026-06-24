package com.boogirun.boogi_run.course.entity;

import com.boogirun.boogi_run.course.dto.GalmaetgilApiResponse.Item;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 갈맷길 코스 정보 (외부 API를 배치로 적재한 데이터). 경로 좌표는 CourseTrack에 별도 저장.
@Entity
@Table(name = "course")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Course {

    @Id
    private String sectionId;     // 1-1 (구간 식별자)

    private String courseName;    // 1코스 (kosNm)
    private String courseType;    // 코스타입 (kosType)
    private String sectionName;   // 1-1 구간 (title)

    @Column(length = 1000)
    private String route;         // 전체 경유지 (kosTxt)

    private String routeDetail;   // 구간 상세 거리/시간 (txt1)
    private String difficulty;    // 난이도 (txt2)
    private String imageUrl;      // 코스 이미지 URL (img)

    @Builder
    private Course(String sectionId, String courseName, String courseType, String sectionName,
                   String route, String routeDetail, String difficulty, String imageUrl) {
        this.sectionId = sectionId;
        this.courseName = courseName;
        this.courseType = courseType;
        this.sectionName = sectionName;
        this.route = route;
        this.routeDetail = routeDetail;
        this.difficulty = difficulty;
        this.imageUrl = imageUrl;
    }

    // 외부 API 항목을 엔티티로 변환 (적재용)
    public static Course from(Item item) {
        return Course.builder()
                .sectionId(item.title().split(" ")[0])  // "1-1 구간" → "1-1"
                .courseName(item.kosNm())
                .courseType(item.kosType())
                .sectionName(item.title())
                .route(item.kosTxt())
                .routeDetail(item.txt1())
                .difficulty(item.txt2())
                .imageUrl(item.img())
                .build();
    }
}
