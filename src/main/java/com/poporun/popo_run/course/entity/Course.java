package com.poporun.popo_run.course.entity;

import com.poporun.popo_run.course.dto.GalmaetgilApiResponse.Item;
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

    // 앱 노출 여부 — 기본 true. 실기기 테스트 코스(T-*)처럼 지우지 않고 숨기고 싶을 때 false로 내린다.
    // 일일 배치(refreshCourses)가 지우지 않는 T-* 행에만 수동으로 false를 준다 — 배치가 매일 갱신하는
    // 일반 코스는 Course.from()에서 항상 true로 새로 저장되므로 이 값이 초기화될 일이 없다.
    @Column(nullable = false)
    private boolean enabled;

    @Builder
    private Course(String sectionId, String courseName, String courseType, String sectionName,
                   String route, String routeDetail, String difficulty, String imageUrl, Boolean enabled) {
        this.sectionId = sectionId;
        this.courseName = courseName;
        this.courseType = courseType;
        this.sectionName = sectionName;
        this.route = route;
        this.routeDetail = routeDetail;
        this.difficulty = difficulty;
        this.imageUrl = imageUrl;
        // 빌더에서 안 건드리면 null → 기본 노출(true). 명시적으로 false를 준 경우만 숨긴다.
        this.enabled = enabled == null || enabled;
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
