package com.poporun.popo_run.notice.service;

import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.common.s3.ImageS3Uploader;
import com.poporun.popo_run.notice.dto.NoticeCreateRequest;
import com.poporun.popo_run.notice.dto.NoticeResponse;
import com.poporun.popo_run.notice.dto.NoticeSummaryResponse;
import com.poporun.popo_run.notice.dto.NoticeUpdateRequest;
import com.poporun.popo_run.notice.entity.Notice;
import com.poporun.popo_run.notice.entity.NoticeType;
import com.poporun.popo_run.notice.repository.NoticeRepository;
import com.poporun.popo_run.notification.entity.NotificationType;
import com.poporun.popo_run.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NoticeService {

    private static final String IMAGE_KEY_DIR = "notice";

    private final NoticeRepository noticeRepository;
    private final NotificationService notificationService;
    private final ImageS3Uploader imageS3Uploader;

    // 대표 이미지를 S3에 올리고 URL만 돌려준다. 게시물 저장과 분리돼 있어 작성 중에도 올릴 수 있다.
    public String uploadImage(MultipartFile image) {
        return imageS3Uploader.upload(IMAGE_KEY_DIR, image);
    }

    // 앱 — 게시된 게시물만. type이 없으면 공지·이벤트 전체, limit이 있으면 최신 n건만
    @Transactional(readOnly = true)
    public List<NoticeSummaryResponse> getPublishedList(NoticeType type, Integer limit) {
        List<Notice> notices = (type == null)
                ? noticeRepository.findByPublishedTrueOrderByCreatedAtDesc()
                : noticeRepository.findByTypeAndPublishedTrueOrderByCreatedAtDesc(type);
        return notices.stream()
                .limit(limit == null ? Long.MAX_VALUE : limit)
                .map(NoticeSummaryResponse::from)
                .toList();
    }

    // 앱 — 초안은 존재를 숨기고 404
    @Transactional(readOnly = true)
    public NoticeResponse getPublishedDetail(Long noticeId) {
        return noticeRepository.findById(noticeId)
                .filter(Notice::isPublished)
                .map(NoticeResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    // 백오피스 — 초안 포함 전체
    @Transactional(readOnly = true)
    public List<NoticeSummaryResponse> getAll(NoticeType type) {
        List<Notice> notices = (type == null)
                ? noticeRepository.findAllByOrderByCreatedAtDesc()
                : noticeRepository.findByTypeOrderByCreatedAtDesc(type);
        return notices.stream().map(NoticeSummaryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public NoticeResponse get(Long noticeId) {
        return noticeRepository.findById(noticeId)
                .map(NoticeResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    @Transactional
    public NoticeResponse create(NoticeCreateRequest request) {
        Notice notice = noticeRepository.save(request.toEntity(sanitize(request.content())));
        // 초안으로 저장했다면 알리지 않는다 — 게시로 바꾸는 시점에 update()에서 발송된다
        if (notice.isPublished()) {
            notifyPublished(notice);
        }
        return NoticeResponse.from(notice);
    }

    @Transactional
    public NoticeResponse update(Long noticeId, NoticeUpdateRequest request) {
        Notice notice = noticeRepository.findById(noticeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        boolean wasPublished = notice.isPublished();
        notice.update(request.type(), request.title(), sanitize(request.content()), request.imageUrl(),
                request.startAt(), request.endAt(), request.published());
        // 초안 → 게시로 바뀔 때만 알린다. 이미 게시된 글을 고쳤다고 다시 알리면 안 된다.
        if (!wasPublished && notice.isPublished()) {
            notifyPublished(notice);
        }
        return NoticeResponse.from(notice);
    }

    // 공지·이벤트 게시 → 현재 회원 전체에게 알림 생성
    private void notifyPublished(Notice notice) {
        NotificationType type = (notice.getType() == NoticeType.EVENT)
                ? NotificationType.EVENT
                : NotificationType.NOTICE;
        notificationService.notifyNoticePublished(notice.getId(), type, notice.getTitle());
    }

    // 본문 HTML을 화이트리스트로 거른다. 작성자는 ADMIN뿐이지만 저장된 HTML이 앱 WebView에서
    // 그대로 렌더되므로, script·이벤트 핸들러 등 실행 가능한 것은 남기지 않는다.
    // basicWithImages: b·i·strong·em·u·a[href]·ul·ol·li·p·br·img[src] 등 서식·이미지 태그만 허용
    private String sanitize(String content) {
        return content == null ? null : Jsoup.clean(content, Safelist.basicWithImages());
    }

    @Transactional
    public void delete(Long noticeId) {
        Notice notice = noticeRepository.findById(noticeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        noticeRepository.delete(notice);
    }
}
