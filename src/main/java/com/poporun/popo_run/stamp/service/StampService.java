package com.poporun.popo_run.stamp.service;

import com.poporun.popo_run.course.entity.Course;
import com.poporun.popo_run.course.repository.CourseRepository;
import com.poporun.popo_run.notification.service.NotificationService;
import com.poporun.popo_run.stamp.dto.StampResponse;
import com.poporun.popo_run.stamp.entity.Stamp;
import com.poporun.popo_run.stamp.entity.StampType;
import com.poporun.popo_run.stamp.entity.UserStamp;
import com.poporun.popo_run.stamp.repository.StampRepository;
import com.poporun.popo_run.stamp.repository.UserStampRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StampService {

    private final StampRepository stampRepository;
    private final UserStampRepository userStampRepository;
    private final CourseRepository courseRepository;
    private final NotificationService notificationService;

    /**
     * 코스 데이터로부터 구간 완주 스탬프 마스터를 만든다. 이미 있는 구간은 건너뛰므로 몇 번을 돌려도 안전하다.
     *
     * <p>코스가 늘면 스탬프도 따라 늘어야 해서 공공데이터 적재 뒤에 함께 호출한다.
     */
    @Transactional
    public void syncCompletionStamps() {
        Set<String> existingCodes = stampRepository.findByType(StampType.COMPLETION).stream()
                .map(Stamp::getCode)
                .collect(Collectors.toSet());

        List<Stamp> created = courseRepository.findAll().stream()
                .filter(course -> !existingCodes.contains(Stamp.completionCode(course.getSectionId())))
                .map(StampService::completionStampOf)
                .toList();

        if (!created.isEmpty()) {
            stampRepository.saveAll(created);
            log.info("완주 스탬프 {}건 생성", created.size());
        }
    }

    /**
     * 이 러닝으로 획득한 스탬프를 지급하고 반환한다.
     *
     * <p><b>완주할 때마다 획득한다.</b> 이미 가진 스탬프면 행을 새로 만들지 않고 횟수를 1 올리고
     * 최근 획득 시각을 갱신한다 — 스탬프북이 "구간 완주 · 5회 · 최근 8/30"으로 보여주기 때문이다.
     *
     * <p>지금은 구간 완주 하나뿐이라 최대 1건이지만, 다른 종류가 추가되면 한 러닝에서 여러 개가
     * 나올 수 있어 목록으로 돌려준다.
     *
     * <p>완주 판정은 서버가 거리로 추측하지 않고 <b>앱이 보낸 값을 그대로 신뢰한다</b> —
     * GPS 오차·일시정지 때문에 실측 거리와 코스 거리가 늘 어긋나는데, 그걸 임계값으로 가르면
     * 실제로 완주한 사람이 뱃지를 못 받는 일이 생긴다. 코스 진행도는 앱이 이미 추적하고 있다.
     */
    @Transactional
    public List<StampResponse> awardForRun(Long userId, String sectionId, Long runId) {
        Stamp stamp = stampRepository.findByCode(Stamp.completionCode(sectionId)).orElse(null);
        if (stamp == null) {
            // 코스는 있는데 스탬프 마스터가 아직 없는 경우(동기화 전). 러닝 저장까지 막을 일은 아니다.
            log.warn("완주 스탬프 마스터 없음 (sectionId={})", sectionId);
            return List.of();
        }
        UserStamp acquired = userStampRepository.findByUserIdAndStampId(userId, stamp.getId())
                .orElse(null);
        if (acquired == null) {
            acquired = userStampRepository.save(UserStamp.builder()
                    .userId(userId)
                    .stampId(stamp.getId())
                    .runId(runId)
                    .build());
        } else {
            acquired.acquireAgain(runId);
        }
        notificationService.notifyStamp(userId, stamp.getName(), acquired.getCount());
        return List.of(StampResponse.of(stamp, acquired));
    }

    // 스탬프북 — 전체 스탬프에 내 획득 여부를 붙여서 반환한다 (미획득도 자리를 보여줘야 하므로 전체를 준다)
    @Transactional(readOnly = true)
    public List<StampResponse> getMyStamps(Long userId) {
        Map<Long, UserStamp> acquired = userStampRepository.findByUserId(userId).stream()
                .collect(Collectors.toMap(UserStamp::getStampId, Function.identity()));
        return stampRepository.findAllByOrderByTypeAscSectionIdAsc().stream()
                .map(stamp -> StampResponse.of(stamp, acquired.get(stamp.getId())))
                .toList();
    }

    private static Stamp completionStampOf(Course course) {
        return Stamp.builder()
                .code(Stamp.completionCode(course.getSectionId()))
                .type(StampType.COMPLETION)
                .sectionId(course.getSectionId())
                .name(course.getSectionName() + " 완주")
                .description(course.getCourseName())
                .build();
    }
}
