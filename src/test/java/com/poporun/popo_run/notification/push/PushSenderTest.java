package com.poporun.popo_run.notification.push;

import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.notification.entity.NotificationType;
import com.poporun.popo_run.user.entity.Device;
import com.poporun.popo_run.user.entity.DeviceOs;
import com.poporun.popo_run.user.entity.User;
import com.poporun.popo_run.user.repository.DeviceRepository;
import com.poporun.popo_run.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PushSenderTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private DeviceRepository deviceRepository;
    @Mock
    private KakaoPushClient kakaoPushClient;

    @InjectMocks
    private PushSender pushSender;

    private User user(long id, boolean pushAgreed) {
        User u = User.builder().kakaoId(id).nickname("u" + id).build();
        ReflectionTestUtils.setField(u, "id", id);
        if (pushAgreed) {
            ReflectionTestUtils.setField(u, "pushAgreedAt", LocalDateTime.now());
        }
        return u;
    }

    private Device device(User owner, String token, DeviceOs os) {
        return Device.builder().user(owner).token(token).os(os).build();
    }

    @Test
    void 푸시_동의하고_기기가_있는_회원에게만_보낸다() {
        User agreed = user(1L, true);
        User notAgreed = user(2L, false);
        User agreedNoDevice = user(3L, true);
        when(userRepository.findAll()).thenReturn(List.of(agreed, notAgreed, agreedNoDevice));
        when(deviceRepository.findAll()).thenReturn(List.of(
                device(agreed, "tok-1", DeviceOs.ANDROID),
                device(notAgreed, "tok-2", DeviceOs.IOS)));

        pushSender.sendEvent(7L, "가을 러닝 챌린지");

        verify(kakaoPushClient).send(eq(1L), eq("tok-1"), eq(DeviceOs.ANDROID), any(PushContent.class));
        verify(kakaoPushClient, never()).send(eq(2L), any(), any(), any());
        verify(kakaoPushClient, never()).send(eq(3L), any(), any(), any());
    }

    @Test
    void 한_건이_실패해도_나머지_발송은_계속한다() {
        User u1 = user(1L, true);
        User u2 = user(2L, true);
        when(userRepository.findAll()).thenReturn(List.of(u1, u2));
        when(deviceRepository.findAll()).thenReturn(List.of(
                device(u1, "tok-1", DeviceOs.ANDROID),
                device(u2, "tok-2", DeviceOs.IOS)));
        doThrow(new BusinessException(ErrorCode.EXTERNAL_API_ERROR))
                .when(kakaoPushClient).send(eq(1L), any(), any(), any());

        pushSender.sendEvent(7L, "가을 러닝 챌린지");

        verify(kakaoPushClient).send(eq(2L), eq("tok-2"), eq(DeviceOs.IOS), any(PushContent.class));
    }

    @Test
    void 이벤트_푸시_내용은_인앱_알림과_같은_문구다() {
        User u1 = user(1L, true);
        when(userRepository.findAll()).thenReturn(List.of(u1));
        when(deviceRepository.findAll()).thenReturn(List.of(device(u1, "tok-1", DeviceOs.ANDROID)));

        pushSender.sendEvent(7L, "가을 러닝 챌린지");

        var captor = org.mockito.ArgumentCaptor.forClass(PushContent.class);
        verify(kakaoPushClient).send(eq(1L), any(), any(), captor.capture());
        PushContent c = captor.getValue();
        org.junit.jupiter.api.Assertions.assertEquals("새 이벤트가 등록되었습니다", c.title());
        org.junit.jupiter.api.Assertions.assertEquals("가을 러닝 챌린지", c.body());
        org.junit.jupiter.api.Assertions.assertEquals(NotificationType.EVENT, c.type());
        org.junit.jupiter.api.Assertions.assertEquals(7L, c.targetId());
    }
}
