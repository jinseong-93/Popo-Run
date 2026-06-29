package com.boogirun.boogi_run.facility.service;

import com.boogirun.boogi_run.course.service.CourseSectionMatcher;
import com.boogirun.boogi_run.course.service.CourseSectionMatcher.SectionTrack;
import com.boogirun.boogi_run.facility.dto.CourseFacilitiesResponse;
import com.boogirun.boogi_run.facility.dto.ParkingResponse;
import com.boogirun.boogi_run.facility.dto.RestroomApiResponse.Item;
import com.boogirun.boogi_run.facility.dto.RestroomResponse;
import com.boogirun.boogi_run.facility.entity.Parking;
import com.boogirun.boogi_run.facility.entity.Restroom;
import com.boogirun.boogi_run.facility.repository.ParkingRepository;
import com.boogirun.boogi_run.facility.repository.RestroomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class FacilityService {

    private final RestroomApiClient restroomApiClient;
    private final RestroomRepository restroomRepository;
    private final ParkingApiClient parkingApiClient;
    private final ParkingRepository parkingRepository;
    private final CourseSectionMatcher courseSectionMatcher;

    // section(예: 2-2)이 있으면 해당 코스-구간 화장실만, 없으면 전체 반환 (DB 조회)
    @Transactional(readOnly = true)
    public List<RestroomResponse> getRestrooms(String section) {
        List<Restroom> restrooms = StringUtils.hasText(section)
                ? restroomRepository.findBySectionId(section)
                : restroomRepository.findAll();
        return restrooms.stream()
                .map(RestroomResponse::from)
                .toList();
    }

    // 특정 코스 구간의 편의시설(화장실+주차장)을 한 번에 반환
    @Transactional(readOnly = true)
    public CourseFacilitiesResponse getCourseFacilities(String section) {
        List<RestroomResponse> restrooms = restroomRepository.findBySectionId(section).stream()
                .map(RestroomResponse::from)
                .toList();
        List<ParkingResponse> parkings = parkingRepository.findBySectionId(section).stream()
                .map(ParkingResponse::from)
                .toList();
        return new CourseFacilitiesResponse(restrooms, parkings);
    }

    // 외부 API에서 화장실 정보를 받아 DB를 통째로 갱신 (배치/기동 시 호출)
    @Transactional
    public void refreshRestrooms() {
        List<Item> items = restroomApiClient.getRestrooms();
        if (items == null || items.isEmpty()) {
            log.warn("화장실 데이터가 비어 갱신을 건너뜀 (기존 데이터 유지)");
            return;
        }
        restroomRepository.deleteAllInBatch();
        restroomRepository.saveAll(items.stream().map(Restroom::from).toList());
        log.info("화장실 {}건 갱신 완료", items.size());
    }

    // 외부 API에서 공영주차장 정보를 받아 DB를 통째로 갱신 (전체 적재, 좌표 없는 항목은 lat/lng null)
    @Transactional
    public void refreshParkings() {
        var items = parkingApiClient.getParkings();
        if (items == null || items.isEmpty()) {
            log.warn("주차장 데이터가 비어 갱신을 건너뜀 (기존 데이터 유지)");
            return;
        }
        List<Parking> parkings = items.stream().map(Parking::from).toList();
        // 좌표 보유 주차장을 갈맷길 구간에 매칭 (출발/도착점 2km 이내 구간들, 중복 가능)
        List<SectionTrack> tracks = courseSectionMatcher.loadSectionTracks();
        long matched = 0;
        for (Parking parking : parkings) {
            if (parking.getLat() == null) {
                continue;
            }
            Set<String> sections = courseSectionMatcher.matchingSections(tracks, parking.getLat(), parking.getLng());
            parking.assignSections(sections);
            if (!sections.isEmpty()) {
                matched++;
            }
        }
        long withCoord = parkings.stream().filter(p -> p.getLat() != null).count();
        parkingRepository.deleteAll(); // @ElementCollection(parking_section)까지 정리되도록 일괄삭제 대신 사용
        parkingRepository.saveAll(parkings);
        log.info("주차장 {}건 갱신 완료 (좌표 보유 {}건, 구간 매칭 {}건)", parkings.size(), withCoord, matched);
    }
}
