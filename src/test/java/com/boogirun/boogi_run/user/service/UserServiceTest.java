package com.boogirun.boogi_run.user.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.user.dto.UserMeResponse;
import com.boogirun.boogi_run.user.dto.UserUpdateRequest;
import com.boogirun.boogi_run.user.entity.User;
import com.boogirun.boogi_run.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private User user() {
        User user = User.builder()
                .kakaoId(123456789L)
                .nickname("카카오닉네임")
                .email("kakao@example.com")
                .profileImage(null)
                .build();
        ReflectionTestUtils.setField(user, "id", 1L);
        return user;
    }

    @Test
    void 세_필드를_모두_보내면_모두_갱신된다() {
        User user = user();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserMeResponse response = userService.updateMe(1L,
                new UserUpdateRequest("홍길동", "new@example.com", "부기러너"));

        assertEquals("홍길동", response.name());
        assertEquals("new@example.com", response.email());
        assertEquals("부기러너", response.nickname());
    }

    @Test
    void 보낸_필드만_갱신되고_나머지는_유지된다() {
        User user = user();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserMeResponse response = userService.updateMe(1L,
                new UserUpdateRequest(null, null, "부기러너"));

        assertEquals("부기러너", response.nickname());
        assertEquals("kakao@example.com", response.email());
        assertNull(response.name());
    }

    @Test
    void 빈_문자열은_무시된다() {
        User user = user();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserMeResponse response = userService.updateMe(1L,
                new UserUpdateRequest("홍길동", " ", ""));

        assertEquals("홍길동", response.name());
        assertEquals("kakao@example.com", response.email());
        assertEquals("카카오닉네임", response.nickname());
    }

    @Test
    void 없는_유저면_NOT_FOUND_예외가_발생한다() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class,
                () -> userService.updateMe(99L, new UserUpdateRequest("홍길동", null, null)));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
    }
}
