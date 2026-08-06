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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NoticeService {

    private static final String IMAGE_KEY_DIR = "notice";

    private final NoticeRepository noticeRepository;
    private final ImageS3Uploader imageS3Uploader;

    // 대표 이미지를 S3에 올리고 URL만 돌려준다. 게시물 저장과 분리돼 있어 작성 중에도 올릴 수 있다.
    public String uploadImage(MultipartFile image) {
        return imageS3Uploader.upload(IMAGE_KEY_DIR, image);
    }

    // 앱 — 게시된 게시물만. type이 없으면 공지·이벤트 전체
    @Transactional(readOnly = true)
    public List<NoticeSummaryResponse> getPublishedList(NoticeType type) {
        List<Notice> notices = (type == null)
                ? noticeRepository.findByPublishedTrueOrderByCreatedAtDesc()
                : noticeRepository.findByTypeAndPublishedTrueOrderByCreatedAtDesc(type);
        return notices.stream().map(NoticeSummaryResponse::from).toList();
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
        return NoticeResponse.from(noticeRepository.save(request.toEntity()));
    }

    @Transactional
    public NoticeResponse update(Long noticeId, NoticeUpdateRequest request) {
        Notice notice = noticeRepository.findById(noticeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        notice.update(request.type(), request.title(), request.content(), request.imageUrl(),
                request.startAt(), request.endAt(), request.published());
        return NoticeResponse.from(notice);
    }

    @Transactional
    public void delete(Long noticeId) {
        Notice notice = noticeRepository.findById(noticeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        noticeRepository.delete(notice);
    }
}
