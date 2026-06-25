package com.boogirun.boogi_run.facility.service;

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

@Slf4j
@Service
@RequiredArgsConstructor
public class FacilityService {

    private final RestroomApiClient restroomApiClient;
    private final RestroomRepository restroomRepository;
    private final ParkingApiClient parkingApiClient;
    private final ParkingRepository parkingRepository;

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
        long withCoord = parkings.stream().filter(p -> p.getLat() != null).count();
        parkingRepository.deleteAllInBatch();
        parkingRepository.saveAll(parkings);
        log.info("주차장 {}건 갱신 완료 (좌표 보유 {}건)", parkings.size(), withCoord);
    }
}
