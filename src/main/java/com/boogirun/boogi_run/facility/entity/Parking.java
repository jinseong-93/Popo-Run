package com.boogirun.boogi_run.facility.entity;

import com.boogirun.boogi_run.facility.dto.ParkingApiResponse.Item;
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

// 부산 공영주차장 정보 (외부 API를 적재한 정적 데이터)
// 원본 615건 전부 적재. 좌표가 없는 항목(약 절반)은 lat/lng가 null이며, 주소만 보유.
@Entity
@Table(name = "parking")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Parking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String mgntNum;       // 주차장관리번호 (원본 식별자)
    private String name;          // 주차장명
    private String type;          // 유형 (노상/노외)
    private String roadAddress;   // 도로명주소
    private String jibunAddress;  // 지번주소
    private int capacity;         // 주차구획수
    private Double lat;           // 위도 (좌표 없는 항목은 null)
    private Double lng;           // 경도 (좌표 없는 항목은 null)

    // 출발/도착점 2km 이내인 갈맷길 구간들 (여러 구간에 걸칠 수 있어 다중)
    @ElementCollection
    @CollectionTable(name = "parking_section", joinColumns = @JoinColumn(name = "parking_id"))
    @Column(name = "section_id")
    private Set<String> sectionIds = new HashSet<>();

    @Builder
    private Parking(String mgntNum, String name, String type, String roadAddress,
                    String jibunAddress, int capacity, Double lat, Double lng) {
        this.mgntNum = mgntNum;
        this.name = name;
        this.type = type;
        this.roadAddress = roadAddress;
        this.jibunAddress = jibunAddress;
        this.capacity = capacity;
        this.lat = lat;
        this.lng = lng;
    }

    // 좌표 기반 구간 매칭 결과 반영 (적재 배치에서 호출). 매칭 안 되면 빈 집합.
    public void assignSections(Set<String> sectionIds) {
        this.sectionIds = sectionIds;
    }

    // 외부 API 항목을 엔티티로 변환 (전체 적재 — 좌표 없으면 lat/lng는 null)
    public static Parking from(Item item) {
        return Parking.builder()
                .mgntNum(item.mgntNum())
                .name(item.name())
                .type(item.type())
                .roadAddress(blankToNull(item.roadAddress()))
                .jibunAddress(blankToNull(item.jibunAddress()))
                .capacity(parseCount(item.capacity()))
                .lat(parseCoord(item.lat(), 34.5, 35.6))   // 위도 범위
                .lng(parseCoord(item.lng(), 128.5, 129.6)) // 경도 범위
                .build();
    }

    // 좌표값 파싱. 빈값/'-'/파싱불가/부산 범위밖(위도 34.5~35.6, 경도 128.5~129.6)은 null.
    // (레코드 자체는 적재하되, 잘못된 좌표로 엉뚱한 핀이 찍히는 것만 막는다)
    private static Double parseCoord(String value, double min, double max) {
        if (!StringUtils.hasText(value) || "-".equals(value.trim())) {
            return null;
        }
        try {
            double v = Double.parseDouble(value.trim());
            return (v >= min && v <= max) ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int parseCount(String value) {
        if (!StringUtils.hasText(value)) {
            return 0;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String blankToNull(String value) {
        if (!StringUtils.hasText(value) || "-".equals(value.trim())) {
            return null;
        }
        return value.trim();
    }
}
