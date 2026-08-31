package com.poporun.popo_run.bath.service;

import com.poporun.popo_run.bath.dto.BathResponse;
import com.poporun.popo_run.bath.entity.Bath;
import com.poporun.popo_run.bath.repository.BathRepository;
import com.poporun.popo_run.course.service.CourseSectionMatcher;
import com.poporun.popo_run.course.service.CourseSectionMatcher.SectionTrack;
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
public class BathService {

    private final BathApiClient bathApiClient;
    private final BathRepository bathRepository;
    private final CourseSectionMatcher courseSectionMatcher;

    // 구간별 목욕장 (출발/도착점 2km 이내) — 적재 시 계산해둔 결과를 그대로 읽는다
    @Transactional(readOnly = true)
    public List<BathResponse> getByCourse(String sectionId) {
        return bathRepository.findBySectionId(sectionId).stream()
                .map(BathResponse::from)
                .toList();
    }

    // 외부 API에서 부산 목욕장을 받아 DB를 통째로 갱신. 좌표 없는 항목은 적재하지 않는다.
    @Transactional
    public void refreshBaths() {
        var items = bathApiClient.getBaths();
        if (items.isEmpty()) {
            log.warn("목욕장 데이터가 비어 갱신을 건너뜀 (기존 데이터 유지)");
            return;
        }
        List<Bath> baths = items.stream()
                .map(Bath::from)
                .filter(Objects::nonNull)
                .toList();
        if (baths.isEmpty()) {
            log.warn("좌표를 가진 목욕장이 없어 갱신을 건너뜀 (기존 데이터 유지)");
            return;
        }

        List<SectionTrack> tracks = courseSectionMatcher.loadSectionTracks();
        long matched = 0;
        for (Bath bath : baths) {
            Set<String> sections = courseSectionMatcher.matchingSections(tracks, bath.getLat(), bath.getLng());
            bath.assignSections(sections);
            if (!sections.isEmpty()) {
                matched++;
            }
        }
        bathRepository.deleteAll(); // @ElementCollection(bath_section)까지 정리되도록 일괄삭제 대신 사용
        bathRepository.saveAll(baths);
        log.info("목욕장 {}건 갱신 완료 (수신 {}건, 좌표 없어 제외 {}건, 구간 매칭 {}건)",
                baths.size(), items.size(), items.size() - baths.size(), matched);
    }
}
