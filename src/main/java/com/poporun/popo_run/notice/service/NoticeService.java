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
import com.poporun.popo_run.notification.repository.NotificationRepository;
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
    private final NotificationRepository notificationRepository;
    private final ImageS3Uploader imageS3Uploader;

    // 대표 이미지를 S3에 올리고 URL만 돌려준다. 게시물 저장과 분리돼 있어 작성 중에도 올릴 수 있다.
    public String uploadImage(MultipartFile image) {
        return imageS3Uploader.upload(IMAGE_KEY_DIR, image);
    }

    // 목록 — type이 없으면 공지·이벤트 전체, limit이 있으면 최신 n건만 (본문 제외)
    @Transactional(readOnly = true)
    public List<NoticeSummaryResponse> getList(NoticeType type, Integer limit) {
        List<Notice> notices = (type == null)
                ? noticeRepository.findAllByOrderByCreatedAtDesc()
                : noticeRepository.findByTypeOrderByCreatedAtDesc(type);
        return notices.stream()
                .limit(limit == null ? Long.MAX_VALUE : limit)
                .map(NoticeSummaryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public NoticeResponse getDetail(Long noticeId) {
        return noticeRepository.findById(noticeId)
                .map(NoticeResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    // 등록하면 즉시 앱에 노출되고, 그 시점에 전 회원에게 알림을 1회 발송한다.
    @Transactional
    public NoticeResponse create(NoticeCreateRequest request) {
        Notice notice = noticeRepository.save(request.toEntity(sanitize(request.content())));
        notifyMembers(notice);
        return NoticeResponse.from(notice);
    }

    // 수정은 알림을 다시 보내지 않는다 — 등록 시 이미 보냈다.
    @Transactional
    public NoticeResponse update(Long noticeId, NoticeUpdateRequest request) {
        Notice notice = noticeRepository.findById(noticeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        notice.update(request.type(), request.title(), sanitize(request.content()), request.imageUrl(),
                request.startAt(), request.endAt());
        return NoticeResponse.from(notice);
    }

    @Transactional
    public void delete(Long noticeId) {
        Notice notice = noticeRepository.findById(noticeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        // 이 게시물로 만들어진 알림도 함께 지운다 — 안 지우면 앱에서 탭할 때 404가 난다.
        notificationRepository.deleteByTargetId(noticeId);
        noticeRepository.delete(notice);
    }

    // 공지·이벤트 등록 → 현재 회원 전체에게 알림 생성
    private void notifyMembers(Notice notice) {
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
}
