package com.poporun.popo_run.pharmacy.entity;

import com.poporun.popo_run.pharmacy.dto.PharmacyApiResponse.Item;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.Set;

/**
 * 부산 약국 정보 (국립중앙의료원 API를 적재한 정적 데이터).
 *
 * <p>원본이 WGS84 위경도를 그대로 주므로 좌표 변환이 없다. 좌표는 100% 채워져 오지만,
 * 값이 깨진 항목이 섞일 수 있어 부산 범위를 벗어나면 적재하지 않는다.
 */
@Entity
@Table(name = "pharmacy")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Pharmacy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String hpid;          // 기관 식별자 (원본 고유키)
    private String name;          // 약국명
    private String address;       // 주소
    private String tel;           // 전화번호 (없으면 null)
    private String direction;     // 길 안내 (없으면 null)
    private double lat;           // 위도
    private double lng;           // 경도

    @Embedded
    @AttributeOverrides({@AttributeOverride(name = "start", column = @Column(name = "mon_start")),
                         @AttributeOverride(name = "end", column = @Column(name = "mon_end"))})
    private BusinessHour monday;

    @Embedded
    @AttributeOverrides({@AttributeOverride(name = "start", column = @Column(name = "tue_start")),
                         @AttributeOverride(name = "end", column = @Column(name = "tue_end"))})
    private BusinessHour tuesday;

    @Embedded
    @AttributeOverrides({@AttributeOverride(name = "start", column = @Column(name = "wed_start")),
                         @AttributeOverride(name = "end", column = @Column(name = "wed_end"))})
    private BusinessHour wednesday;

    @Embedded
    @AttributeOverrides({@AttributeOverride(name = "start", column = @Column(name = "thu_start")),
                         @AttributeOverride(name = "end", column = @Column(name = "thu_end"))})
    private BusinessHour thursday;

    @Embedded
    @AttributeOverrides({@AttributeOverride(name = "start", column = @Column(name = "fri_start")),
                         @AttributeOverride(name = "end", column = @Column(name = "fri_end"))})
    private BusinessHour friday;

    @Embedded
    @AttributeOverrides({@AttributeOverride(name = "start", column = @Column(name = "sat_start")),
                         @AttributeOverride(name = "end", column = @Column(name = "sat_end"))})
    private BusinessHour saturday;

    @Embedded
    @AttributeOverrides({@AttributeOverride(name = "start", column = @Column(name = "sun_start")),
                         @AttributeOverride(name = "end", column = @Column(name = "sun_end"))})
    private BusinessHour sunday;

    @Embedded
    @AttributeOverrides({@AttributeOverride(name = "start", column = @Column(name = "hol_start")),
                         @AttributeOverride(name = "end", column = @Column(name = "hol_end"))})
    private BusinessHour holiday;

    // 출발/도착점 2km 이내인 갈맷길 구간들 (주차장과 같은 기준 — 여러 구간에 걸칠 수 있어 다중)
    @ElementCollection
    @CollectionTable(name = "pharmacy_section", joinColumns = @JoinColumn(name = "pharmacy_id"))
    @Column(name = "section_id")
    private Set<String> sectionIds = new HashSet<>();

    @Builder
    private Pharmacy(String hpid, String name, String address, String tel, String direction,
                     double lat, double lng, BusinessHour monday, BusinessHour tuesday,
                     BusinessHour wednesday, BusinessHour thursday, BusinessHour friday,
                     BusinessHour saturday, BusinessHour sunday, BusinessHour holiday) {
        this.hpid = hpid;
        this.name = name;
        this.address = address;
        this.tel = tel;
        this.direction = direction;
        this.lat = lat;
        this.lng = lng;
        this.monday = monday;
        this.tuesday = tuesday;
        this.wednesday = wednesday;
        this.thursday = thursday;
        this.friday = friday;
        this.saturday = saturday;
        this.sunday = sunday;
        this.holiday = holiday;
    }

    // 좌표 기반 구간 매칭 결과 반영 (적재 배치에서 호출). 매칭 안 되면 빈 집합.
    public void assignSections(Set<String> sectionIds) {
        this.sectionIds = sectionIds;
    }

    /**
     * 외부 API 항목을 엔티티로 변환. <b>좌표가 없거나 부산 범위를 벗어나면 null을 반환</b>한다 —
     * 지도에 핀을 찍는 용도라 좌표 없는 약국은 적재할 이유가 없다(주차장과 다른 점).
     */
    public static Pharmacy from(Item item) {
        Double lat = parseCoord(item.lat(), 34.5, 35.6);
        Double lng = parseCoord(item.lng(), 128.5, 129.6);
        if (lat == null || lng == null) {
            return null;
        }
        return Pharmacy.builder()
                .hpid(item.hpid())
                .name(item.name())
                .address(blankToNull(item.address()))
                .tel(blankToNull(item.tel()))
                .direction(blankToNull(item.direction()))
                .lat(lat)
                .lng(lng)
                .monday(BusinessHour.of(item.mondayStart(), item.mondayEnd()))
                .tuesday(BusinessHour.of(item.tuesdayStart(), item.tuesdayEnd()))
                .wednesday(BusinessHour.of(item.wednesdayStart(), item.wednesdayEnd()))
                .thursday(BusinessHour.of(item.thursdayStart(), item.thursdayEnd()))
                .friday(BusinessHour.of(item.fridayStart(), item.fridayEnd()))
                .saturday(BusinessHour.of(item.saturdayStart(), item.saturdayEnd()))
                .sunday(BusinessHour.of(item.sundayStart(), item.sundayEnd()))
                .holiday(BusinessHour.of(item.holidayStart(), item.holidayEnd()))
                .build();
    }

    private static Double parseCoord(String value, double min, double max) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            double v = Double.parseDouble(value.trim());
            return (v >= min && v <= max) ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String blankToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
