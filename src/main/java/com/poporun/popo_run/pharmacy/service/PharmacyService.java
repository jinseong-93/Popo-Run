package com.poporun.popo_run.pharmacy.service;

import com.poporun.popo_run.course.service.CourseSectionMatcher;
import com.poporun.popo_run.course.service.CourseSectionMatcher.SectionTrack;
import com.poporun.popo_run.pharmacy.dto.PharmacyResponse;
import com.poporun.popo_run.pharmacy.entity.Pharmacy;
import com.poporun.popo_run.pharmacy.repository.PharmacyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PharmacyService {

    private final PharmacyApiClient pharmacyApiClient;
    private final PharmacyRepository pharmacyRepository;
    private final CourseSectionMatcher courseSectionMatcher;

    // 구간별 약국 (출발/도착점 2km 이내로 매칭된 것) — 적재 시 계산해둔 결과를 그대로 읽는다
    @Transactional(readOnly = true)
    public List<PharmacyResponse> getByCourse(String sectionId) {
        return pharmacyRepository.findBySectionId(sectionId).stream()
                .map(PharmacyResponse::from)
                .toList();
    }

    // 외부 API에서 부산 약국을 받아 DB를 통째로 갱신. 좌표 없는 항목은 적재하지 않는다.
    @Transactional
    public void refreshPharmacies() {
        var items = pharmacyApiClient.getPharmacies();
        if (items.isEmpty()) {
            log.warn("약국 데이터가 비어 갱신을 건너뜀 (기존 데이터 유지)");
            return;
        }
        List<Pharmacy> pharmacies = items.stream()
                .map(Pharmacy::from)
                .filter(Objects::nonNull)
                .toList();
        if (pharmacies.isEmpty()) {
            log.warn("좌표를 가진 약국이 없어 갱신을 건너뜀 (기존 데이터 유지)");
            return;
        }

        List<SectionTrack> tracks = courseSectionMatcher.loadSectionTracks();
        long matched = 0;
        for (Pharmacy pharmacy : pharmacies) {
            Set<String> sections = courseSectionMatcher.matchingSections(
                    tracks, pharmacy.getLat(), pharmacy.getLng());
            pharmacy.assignSections(sections);
            if (!sections.isEmpty()) {
                matched++;
            }
        }
        pharmacyRepository.deleteAll(); // @ElementCollection(pharmacy_section)까지 정리되도록 일괄삭제 대신 사용
        pharmacyRepository.saveAll(pharmacies);
        log.info("약국 {}건 갱신 완료 (수신 {}건, 좌표 없어 제외 {}건, 구간 매칭 {}건)",
                pharmacies.size(), items.size(), items.size() - pharmacies.size(), matched);
    }
}
