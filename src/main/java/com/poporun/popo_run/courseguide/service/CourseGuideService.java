package com.poporun.popo_run.courseguide.service;

import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.courseguide.dto.CourseGuideDetailResponse;
import com.poporun.popo_run.courseguide.dto.CourseGuideSummaryResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 홈 화면 "어디로 달려볼까요?" 코스 카드 1~9.
 *
 * <p>기존 {@code course} 도메인(구간 단위, 공공데이터, 일일 배치)과 별개인 <b>편집용 소개 콘텐츠</b>다.
 * 9개로 고정이고 자주 바뀌지 않아 DB 없이 여기에 둔다 — 수정은 재배포로 반영한다.
 */
@Service
public class CourseGuideService {

    private record Guide(int courseNo, String name, String route, double distanceKm,
                         int durationHours, String terrain, String catchphrase, String description) {
    }

    private static final List<Guide> GUIDES = List.of(
            new Guide(1, "갈맷길 1코스", "임랑 → 송정", 27.5, 9, "해안길",
                    "동해에서 시작하는 첫 러닝",
                    "임랑부터 송정까지 해수욕장을 잇는 부산 갈맷길의 출발점. 일출과 파도 소리를 벗 삼아 달리는 평탄한 해안 코스예요."),
            new Guide(2, "갈맷길 2코스", "송정 → 오륙도", 23.4, 8, "해안길",
                    "부산의 얼굴을 달리다",
                    "해운대·광안리·이기대·오륙도까지, 갈맷길에서 가장 인기 있는 바다 절경 구간. 낮엔 파란 바다, 밤엔 광안대교 야경이 함께합니다."),
            new Guide(3, "갈맷길 3코스", "오륙도 → 영도", 42.0, 14, "도심길",
                    "산복도로와 흰여울, 부산의 시간",
                    "신선대·UN기념공원·흰여울문화마을·태종대로 이어지는 부산 근현대사를 관통하는 코스. 바다와 도심 골목을 동시에 달립니다."),
            new Guide(4, "갈맷길 4코스", "감천 → 다대포 → 낙동강하굿둑", 36.7, 12, "해안길",
                    "노을을 향해 서쪽으로",
                    "송도·몰운대를 지나 다대포 낙조로 마무리되는 길. 부산에서 가장 아름다운 일몰을 향해 달리는 코스예요."),
            new Guide(5, "갈맷길 5코스", "낙동강하굿둑 → 가덕도", 44.2, 15, "강변·해안길",
                    "섬으로 이어지는 가장 서쪽 길",
                    "을숙도 철새와 낙동강 하구를 지나 가덕도까지. 갈맷길 최장 구간으로, 도전을 원하는 러너를 위한 섬길입니다."),
            new Guide(6, "갈맷길 6코스", "낙동강하굿둑 → 금정산성", 44.9, 13, "강변·숲길",
                    "강을 따라, 산으로 오르다",
                    "생태공원의 평탄한 강변길에서 금정산성 숲길까지. 강바람과 산 공기를 한 번에 담는, 갈맷길에서 가장 긴 코스예요."),
            new Guide(7, "갈맷길 7코스", "금정산성 → 상현마을", 22.0, 7, "숲길",
                    "금정산 숲으로 드는 길",
                    "금정산성과 천년고찰 범어사를 잇는 산속 트레일. 도심을 벗어나 초록 사이를 달리고 싶은 날에 어울립니다."),
            new Guide(8, "갈맷길 8코스", "상현마을 → 회동수원지", 18.3, 6, "숲길",
                    "도심 속 호수 둘레를 가볍게",
                    "회동수원지 물길을 따라 걷는 가장 짧고 편안한 코스. 부담 없이 시작하기 좋은 입문 러닝 구간이에요."),
            new Guide(9, "갈맷길 9코스", "회동수원지 → 기장", 19.8, 7, "숲길",
                    "아홉산 임도에서 완주를 마무리",
                    "철마천을 따라 아홉산·일광산을 휘감는 숲길. 전국 두 번째 공인 MTB 코스이자, 원앙이 쉬어가는 고즈넉한 마무리 코스입니다.")
    );

    // 카드 이미지는 S3(runimages/course-guide/)에 고정 키로 올려두고 URL만 내려준다.
    // 파일명이 고정이라 교체는 같은 키에 덮어쓰면 되고, 재배포가 필요 없다.
    private final String imageBaseUrl;

    public CourseGuideService(@Value("${aws.s3.bucket}") String bucket,
                              @Value("${aws.region}") String region) {
        this.imageBaseUrl = "https://" + bucket + ".s3." + region + ".amazonaws.com/course-guide/";
    }

    public List<CourseGuideSummaryResponse> getList() {
        return GUIDES.stream()
                .map(g -> new CourseGuideSummaryResponse(g.courseNo(), g.name(), g.route(),
                        g.distanceKm(), g.durationHours(), g.terrain(), imageUrl(g.courseNo())))
                .toList();
    }

    public CourseGuideDetailResponse getDetail(int courseNo) {
        return GUIDES.stream()
                .filter(g -> g.courseNo() == courseNo)
                .findFirst()
                .map(g -> new CourseGuideDetailResponse(g.courseNo(), g.name(), g.route(),
                        g.distanceKm(), g.durationHours(), g.terrain(), g.catchphrase(),
                        g.description(), imageUrl(g.courseNo())))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private String imageUrl(int courseNo) {
        return imageBaseUrl + String.format("course-%02d.jpg", courseNo);
    }
}
