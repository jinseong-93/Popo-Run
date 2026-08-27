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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoticeServiceTest {

    @Mock
    private NoticeRepository noticeRepository;
    @Mock
    private com.poporun.popo_run.notification.service.NotificationService notificationService;
    @Mock
    private ImageS3Uploader imageS3Uploader;

    @InjectMocks
    private NoticeService noticeService;

    private Notice notice(Long id, NoticeType type, boolean published) {
        Notice notice = Notice.builder()
                .type(type)
                .title("제목")
                .content("본문")
                .published(published)
                .build();
        ReflectionTestUtils.setField(notice, "id", id);
        return notice;
    }

    @Test
    void 공지를_등록하면_저장되고_상세가_반환된다() {
        when(noticeRepository.save(any(Notice.class))).thenAnswer(inv -> {
            Notice saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });

        NoticeResponse response = noticeService.create(new NoticeCreateRequest(
                NoticeType.NOTICE, "업데이트 안내", "본문입니다", null, null, null, true));

        assertEquals(1L, response.noticeId());
        assertEquals(NoticeType.NOTICE, response.type());
        assertEquals("업데이트 안내", response.title());
        assertTrue(response.published());
    }

    @Test
    void 이벤트는_기간과_이미지를_함께_저장한다() {
        LocalDate start = LocalDate.of(2026, 8, 1);
        LocalDate end = LocalDate.of(2026, 8, 31);
        when(noticeRepository.save(any(Notice.class))).thenAnswer(inv -> {
            Notice saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 2L);
            return saved;
        });

        NoticeResponse response = noticeService.create(new NoticeCreateRequest(
                NoticeType.EVENT, "여름 이벤트", "본문", "https://img.example.com/e.jpg", start, end, true));

        assertEquals(NoticeType.EVENT, response.type());
        assertEquals(start, response.startAt());
        assertEquals(end, response.endAt());
        assertEquals("https://img.example.com/e.jpg", response.imageUrl());
    }

    @Test
    void 앱_목록은_게시된_것만_조회한다() {
        when(noticeRepository.findByPublishedTrueOrderByCreatedAtDesc())
                .thenReturn(List.of(notice(1L, NoticeType.NOTICE, true)));

        List<NoticeSummaryResponse> responses = noticeService.getPublishedList(null, null);

        assertEquals(1, responses.size());
        verify(noticeRepository, never()).findAllByOrderByCreatedAtDesc();
    }

    @Test
    void 앱_목록에_type을_주면_해당_분류만_조회한다() {
        when(noticeRepository.findByTypeAndPublishedTrueOrderByCreatedAtDesc(NoticeType.EVENT))
                .thenReturn(List.of(notice(2L, NoticeType.EVENT, true)));

        List<NoticeSummaryResponse> responses = noticeService.getPublishedList(NoticeType.EVENT, null);

        assertEquals(NoticeType.EVENT, responses.get(0).type());
    }

    @Test
    void 목록_응답에는_본문이_없다() {
        when(noticeRepository.findByPublishedTrueOrderByCreatedAtDesc())
                .thenReturn(List.of(notice(1L, NoticeType.NOTICE, true)));

        // NoticeSummaryResponse에 content 필드 자체가 없다 — 상세에서만 반환
        NoticeSummaryResponse summary = noticeService.getPublishedList(null, null).get(0);

        assertEquals("제목", summary.title());
    }

    @Test
    void 앱_상세는_초안이면_404다() {
        when(noticeRepository.findById(1L)).thenReturn(Optional.of(notice(1L, NoticeType.NOTICE, false)));

        BusinessException e = assertThrows(BusinessException.class,
                () -> noticeService.getPublishedDetail(1L));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
    }

    @Test
    void 관리자_상세는_초안도_조회된다() {
        when(noticeRepository.findById(1L)).thenReturn(Optional.of(notice(1L, NoticeType.NOTICE, false)));

        NoticeResponse response = noticeService.get(1L);

        assertFalse(response.published());
        assertEquals("본문", response.content());
    }

    @Test
    void 관리자_목록은_초안도_포함한다() {
        when(noticeRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(notice(1L, NoticeType.NOTICE, false), notice(2L, NoticeType.EVENT, true)));

        List<NoticeSummaryResponse> responses = noticeService.getAll(null);

        assertEquals(2, responses.size());
    }

    @Test
    void 수정은_보낸_필드만_갱신한다() {
        Notice notice = notice(1L, NoticeType.NOTICE, false);
        when(noticeRepository.findById(1L)).thenReturn(Optional.of(notice));

        NoticeResponse response = noticeService.update(1L, new NoticeUpdateRequest(
                null, "새 제목", null, null, null, null, true));

        assertEquals("새 제목", response.title());
        assertEquals("본문", response.content());
        assertEquals(NoticeType.NOTICE, response.type());
        assertTrue(response.published());
    }

    @Test
    void 수정에_빈_문자열을_보내면_무시된다() {
        Notice notice = notice(1L, NoticeType.NOTICE, true);
        when(noticeRepository.findById(1L)).thenReturn(Optional.of(notice));

        NoticeResponse response = noticeService.update(1L, new NoticeUpdateRequest(
                null, " ", "", null, null, null, null));

        assertEquals("제목", response.title());
        assertEquals("본문", response.content());
    }

    @Test
    void 없는_게시물을_수정하면_404다() {
        when(noticeRepository.findById(99L)).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class,
                () -> noticeService.update(99L, new NoticeUpdateRequest(
                        null, "새 제목", null, null, null, null, null)));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
    }

    @Test
    void 삭제하면_리포지토리에서_제거된다() {
        Notice notice = notice(1L, NoticeType.NOTICE, true);
        when(noticeRepository.findById(1L)).thenReturn(Optional.of(notice));

        noticeService.delete(1L);

        verify(noticeRepository).delete(notice);
    }

    @Test
    void 없는_게시물을_삭제하면_404다() {
        when(noticeRepository.findById(99L)).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class, () -> noticeService.delete(99L));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
        verify(noticeRepository, never()).delete(any(Notice.class));
    }

    @Test
    void 대표_이미지를_업로드하면_notice_경로에_올리고_URL을_반환한다() {
        MockMultipartFile image = new MockMultipartFile("image", "event.jpg", "image/jpeg", new byte[]{1});
        when(imageS3Uploader.upload("notice", image))
                .thenReturn("https://runimages.s3.ap-northeast-2.amazonaws.com/notice/uuid.jpg");

        String url = noticeService.uploadImage(image);

        assertEquals("https://runimages.s3.ap-northeast-2.amazonaws.com/notice/uuid.jpg", url);
    }

    @Test
    void 공지는_이벤트_기간이_없다() {
        when(noticeRepository.save(any(Notice.class))).thenAnswer(inv -> {
            Notice saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });

        NoticeResponse response = noticeService.create(new NoticeCreateRequest(
                NoticeType.NOTICE, "공지", "본문", null, null, null, true));

        assertNull(response.startAt());
        assertNull(response.endAt());
        assertNull(response.imageUrl());
    }

    @Test
    void 본문의_script_태그는_저장_전에_제거된다() {
        when(noticeRepository.save(any(Notice.class))).thenAnswer(inv -> {
            Notice saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });

        NoticeResponse response = noticeService.create(new NoticeCreateRequest(
                NoticeType.NOTICE, "제목",
                "<p>안내</p><script>alert('xss')</script>", null, null, null, true));

        assertFalse(response.content().contains("script"));
        assertFalse(response.content().contains("alert"));
        assertTrue(response.content().contains("안내"));
    }

    @Test
    void 본문의_이벤트_핸들러_속성은_제거되고_서식_태그는_남는다() {
        when(noticeRepository.save(any(Notice.class))).thenAnswer(inv -> {
            Notice saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });

        NoticeResponse response = noticeService.create(new NoticeCreateRequest(
                NoticeType.NOTICE, "제목",
                "<b>굵게</b><img src=\"https://runimages.s3.amazonaws.com/notice/a.jpg\" onerror=\"alert(1)\">",
                null, null, null, true));

        assertTrue(response.content().contains("<b>굵게</b>"));
        assertTrue(response.content().contains("notice/a.jpg"));
        assertFalse(response.content().contains("onerror"));
    }

    @Test
    void 수정할_때도_본문이_필터링된다() {
        Notice existing = notice(1L, NoticeType.NOTICE, true);
        when(noticeRepository.findById(1L)).thenReturn(Optional.of(existing));

        NoticeResponse response = noticeService.update(1L, new NoticeUpdateRequest(
                null, null, "<p>수정</p><script>bad()</script>", null, null, null, null));

        assertFalse(response.content().contains("script"));
        assertTrue(response.content().contains("수정"));
    }
}
