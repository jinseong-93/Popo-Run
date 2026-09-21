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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoticeServiceTest {

    @Mock
    private NoticeRepository noticeRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private ImageS3Uploader imageS3Uploader;

    @InjectMocks
    private NoticeService noticeService;

    private Notice notice(Long id, NoticeType type) {
        Notice notice = Notice.builder().type(type).title("제목").content("본문").build();
        ReflectionTestUtils.setField(notice, "id", id);
        return notice;
    }

    private NoticeCreateRequest createReq(NoticeType type, String title, String content,
                                         String imageUrl, LocalDate start, LocalDate end) {
        return new NoticeCreateRequest(type, title, content, imageUrl, start, end);
    }

    private void stubSave(long id) {
        when(noticeRepository.save(any(Notice.class))).thenAnswer(inv -> {
            Notice saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", id);
            return saved;
        });
    }

    @Test
    void 등록하면_저장되고_전_회원에게_알림이_발송된다() {
        stubSave(1L);

        NoticeResponse response = noticeService.create(
                createReq(NoticeType.NOTICE, "업데이트 안내", "본문입니다", null, null, null));

        assertEquals(1L, response.noticeId());
        assertEquals("업데이트 안내", response.title());
        verify(notificationService).notifyNoticePublished(eq(1L), eq(NotificationType.NOTICE), eq("업데이트 안내"));
    }

    @Test
    void 이벤트_등록은_EVENT_타입_알림이고_기간_이미지도_저장된다() {
        LocalDate start = LocalDate.of(2026, 8, 1);
        LocalDate end = LocalDate.of(2026, 8, 31);
        stubSave(2L);

        NoticeResponse response = noticeService.create(
                createReq(NoticeType.EVENT, "여름 이벤트", "본문", "https://img.example.com/e.jpg", start, end));

        assertEquals(NoticeType.EVENT, response.type());
        assertEquals(start, response.startAt());
        assertEquals("https://img.example.com/e.jpg", response.imageUrl());
        verify(notificationService).notifyNoticePublished(eq(2L), eq(NotificationType.EVENT), anyString());
    }

    @Test
    void 공지는_이벤트_기간이_없다() {
        stubSave(1L);

        NoticeResponse response = noticeService.create(
                createReq(NoticeType.NOTICE, "공지", "본문", null, null, null));

        assertNull(response.startAt());
        assertNull(response.endAt());
        assertNull(response.imageUrl());
    }

    @Test
    void 목록은_전체를_최신순으로_반환한다() {
        when(noticeRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(notice(2L, NoticeType.EVENT), notice(1L, NoticeType.NOTICE)));

        List<NoticeSummaryResponse> responses = noticeService.getList(null, null);

        assertEquals(2, responses.size());
    }

    @Test
    void 목록에_type을_주면_해당_분류만_조회한다() {
        when(noticeRepository.findByTypeOrderByCreatedAtDesc(NoticeType.EVENT))
                .thenReturn(List.of(notice(2L, NoticeType.EVENT)));

        List<NoticeSummaryResponse> responses = noticeService.getList(NoticeType.EVENT, null);

        assertEquals(NoticeType.EVENT, responses.get(0).type());
    }

    @Test
    void 목록에_limit을_주면_최신_n건만_반환한다() {
        when(noticeRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(notice(3L, NoticeType.NOTICE), notice(2L, NoticeType.NOTICE),
                        notice(1L, NoticeType.NOTICE)));

        assertEquals(2, noticeService.getList(null, 2).size());
    }

    @Test
    void 상세는_본문을_포함해_반환한다() {
        when(noticeRepository.findById(1L)).thenReturn(Optional.of(notice(1L, NoticeType.NOTICE)));

        NoticeResponse response = noticeService.getDetail(1L);

        assertEquals("본문", response.content());
    }

    @Test
    void 없는_게시물_상세는_404다() {
        when(noticeRepository.findById(99L)).thenReturn(Optional.empty());

        assertEquals(ErrorCode.NOT_FOUND,
                assertThrows(BusinessException.class, () -> noticeService.getDetail(99L)).getErrorCode());
    }

    @Test
    void 수정은_보낸_필드만_갱신하고_알림은_다시_보내지_않는다() {
        Notice notice = notice(1L, NoticeType.NOTICE);
        when(noticeRepository.findById(1L)).thenReturn(Optional.of(notice));

        NoticeResponse response = noticeService.update(1L, new NoticeUpdateRequest(
                null, "새 제목", null, null, null, null));

        assertEquals("새 제목", response.title());
        assertEquals("본문", response.content());
        verify(notificationService, never()).notifyNoticePublished(anyLong(), any(), anyString());
    }

    @Test
    void 수정에_빈_문자열을_보내면_무시된다() {
        Notice notice = notice(1L, NoticeType.NOTICE);
        when(noticeRepository.findById(1L)).thenReturn(Optional.of(notice));

        NoticeResponse response = noticeService.update(1L, new NoticeUpdateRequest(
                null, " ", "", null, null, null));

        assertEquals("제목", response.title());
        assertEquals("본문", response.content());
    }

    @Test
    void 없는_게시물을_수정하면_404다() {
        when(noticeRepository.findById(99L)).thenReturn(Optional.empty());

        assertEquals(ErrorCode.NOT_FOUND, assertThrows(BusinessException.class,
                () -> noticeService.update(99L, new NoticeUpdateRequest(null, "x", null, null, null, null)))
                .getErrorCode());
    }

    @Test
    void 삭제하면_게시물과_그_알림이_함께_제거된다() {
        Notice notice = notice(1L, NoticeType.NOTICE);
        when(noticeRepository.findById(1L)).thenReturn(Optional.of(notice));

        noticeService.delete(1L);

        verify(notificationRepository).deleteByTargetId(1L);
        verify(noticeRepository).delete(notice);
    }

    @Test
    void 없는_게시물을_삭제하면_404다() {
        when(noticeRepository.findById(99L)).thenReturn(Optional.empty());

        assertEquals(ErrorCode.NOT_FOUND,
                assertThrows(BusinessException.class, () -> noticeService.delete(99L)).getErrorCode());
        verify(noticeRepository, never()).delete(any(Notice.class));
    }

    @Test
    void 대표_이미지를_업로드하면_notice_경로에_올리고_URL을_반환한다() {
        MockMultipartFile image = new MockMultipartFile("image", "event.jpg", "image/jpeg", new byte[]{1});
        when(imageS3Uploader.upload("notice", image))
                .thenReturn("https://runimages.s3.ap-northeast-2.amazonaws.com/notice/uuid.jpg");

        assertEquals("https://runimages.s3.ap-northeast-2.amazonaws.com/notice/uuid.jpg",
                noticeService.uploadImage(image));
    }

    @Test
    void 본문의_script_태그는_저장_전에_제거된다() {
        stubSave(1L);

        NoticeResponse response = noticeService.create(createReq(NoticeType.NOTICE, "제목",
                "<p>안내</p><script>alert('xss')</script>", null, null, null));

        assertTrue(!response.content().contains("script") && !response.content().contains("alert"));
        assertTrue(response.content().contains("안내"));
    }

    @Test
    void 본문의_이벤트_핸들러_속성은_제거되고_이미지_태그는_남는다() {
        stubSave(1L);

        NoticeResponse response = noticeService.create(createReq(NoticeType.NOTICE, "제목",
                "<b>굵게</b><img src=\"https://runimages.s3.amazonaws.com/notice/a.jpg\" onerror=\"alert(1)\">",
                null, null, null));

        assertTrue(response.content().contains("<b>굵게</b>"));
        assertTrue(response.content().contains("notice/a.jpg"));
        assertTrue(!response.content().contains("onerror"));
    }

    @Test
    void 수정할_때도_본문이_필터링된다() {
        Notice existing = notice(1L, NoticeType.NOTICE);
        when(noticeRepository.findById(1L)).thenReturn(Optional.of(existing));

        NoticeResponse response = noticeService.update(1L, new NoticeUpdateRequest(
                null, null, "<p>수정</p><script>bad()</script>", null, null, null));

        assertTrue(!response.content().contains("script"));
        assertTrue(response.content().contains("수정"));
    }
}
