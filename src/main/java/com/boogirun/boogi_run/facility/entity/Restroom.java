package com.boogirun.boogi_run.facility.entity;

import com.boogirun.boogi_run.facility.dto.RestroomApiResponse.Item;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.util.StringUtils;

// 갈맷길 화장실 정보 (외부 API를 1회 적재한 정적 데이터)
@Entity
@Table(name = "restroom")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Restroom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;  // 원본 데이터에 고유키가 없어 자체 채번

    private String name;          // 이름
    private String type;          // 구분 (공중화장실 등)
    private String roadAddress;   // 도로명주소
    private String jibunAddress;  // 지번주소
    private boolean unisex;       // 남녀공용 여부
    private String tel;           // 전화번호
    private String openTime;      // 이용가능시간
    private String alarmBell;     // 비상벨 여부
    private String sectionId;     // 코스-구간 (예: 2-2)
    private double lat;           // 위도
    private double lng;           // 경도

    @Builder
    private Restroom(String name, String type, String roadAddress, String jibunAddress,
                     boolean unisex, String tel, String openTime, String alarmBell,
                     String sectionId, double lat, double lng) {
        this.name = name;
        this.type = type;
        this.roadAddress = roadAddress;
        this.jibunAddress = jibunAddress;
        this.unisex = unisex;
        this.tel = tel;
        this.openTime = openTime;
        this.alarmBell = alarmBell;
        this.sectionId = sectionId;
        this.lat = lat;
        this.lng = lng;
    }

    // 외부 API 항목을 엔티티로 변환 (적재용)
    public static Restroom from(Item item) {
        return Restroom.builder()
                .name(item.name())
                .type(item.gbn())
                .roadAddress(item.roadAddr())
                .jibunAddress(item.jibunAddr())
                .unisex("Y".equalsIgnoreCase(item.bothSexes()))
                .tel(item.telNo())
                .openTime(item.openTime())
                .alarmBell(item.alarmBell())
                .sectionId(sectionId(item.course(), item.gugan()))
                .lat(parseCoord(item.lat()))
                .lng(parseCoord(item.lng()))
                .build();
    }

    private static String sectionId(String course, String gugan) {
        if (!StringUtils.hasText(course) || !StringUtils.hasText(gugan)) {
            return null;
        }
        return course.trim() + "-" + gugan.trim();
    }

    private static double parseCoord(String value) {
        if (!StringUtils.hasText(value)) {
            return 0.0;
        }
        return Double.parseDouble(value.trim());
    }
}
