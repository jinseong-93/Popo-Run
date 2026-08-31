package com.poporun.popo_run.bath.entity;

import com.poporun.popo_run.bath.TmConverter;
import com.poporun.popo_run.bath.dto.BathApiResponse.Item;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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
 * 부산 목욕장업 (행정안전부 표준데이터를 적재한 정적 데이터).
 *
 * <p>원본 좌표가 EPSG:5174라 적재할 때 {@link TmConverter}로 WGS84로 바꿔 저장한다.
 * 매번 변환하지 않도록 결과만 들고 있는다.
 */
@Entity
@Table(name = "bath")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Bath {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String managementNo;  // 관리번호 (원본 고유키)
    private String name;          // 사업장명
    private String roadAddress;   // 도로명주소
    private String jibunAddress;  // 지번주소
    private String tel;           // 전화번호 (없으면 null)
    private String businessType;  // 업태 (공동탕업 / 찜질시설서비스영업 등)
    private boolean sweatRoom;    // 찜질시설 유무
    private double lat;           // 위도 (WGS84로 변환한 값)
    private double lng;           // 경도 (WGS84로 변환한 값)

    // 출발/도착점 2km 이내인 갈맷길 구간들 (주차장·약국과 같은 기준)
    @ElementCollection
    @CollectionTable(name = "bath_section", joinColumns = @JoinColumn(name = "bath_id"))
    @Column(name = "section_id")
    private Set<String> sectionIds = new HashSet<>();

    @Builder
    private Bath(String managementNo, String name, String roadAddress, String jibunAddress,
                 String tel, String businessType, boolean sweatRoom, double lat, double lng) {
        this.managementNo = managementNo;
        this.name = name;
        this.roadAddress = roadAddress;
        this.jibunAddress = jibunAddress;
        this.tel = tel;
        this.businessType = businessType;
        this.sweatRoom = sweatRoom;
        this.lat = lat;
        this.lng = lng;
    }

    public void assignSections(Set<String> sectionIds) {
        this.sectionIds = sectionIds;
    }

    /**
     * 외부 API 항목을 엔티티로 변환. <b>좌표가 없거나 변환 결과가 부산 범위를 벗어나면 null</b>.
     * 지도에 핀을 찍는 용도라 좌표 없는 업소는 적재하지 않는다(약국과 같은 기준).
     */
    public static Bath from(Item item) {
        Double x = parseDouble(item.tmX());
        Double y = parseDouble(item.tmY());
        if (x == null || y == null) {
            return null;
        }
        TmConverter.LatLng p = TmConverter.toWgs84(x, y);
        if (p.lat() < 34.5 || p.lat() > 35.6 || p.lng() < 128.5 || p.lng() > 129.6) {
            return null;
        }
        return Bath.builder()
                .managementNo(item.managementNo())
                .name(item.name())
                .roadAddress(blankToNull(item.roadAddress()))
                .jibunAddress(blankToNull(item.jibunAddress()))
                .tel(blankToNull(item.tel()))
                .businessType(blankToNull(item.businessType()))
                .sweatRoom("Y".equalsIgnoreCase(item.sweatRoom()))
                .lat(p.lat())
                .lng(p.lng())
                .build();
    }

    private static Double parseDouble(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Double.parseDouble(value.trim());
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
