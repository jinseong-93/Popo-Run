package com.boogirun.boogi_run.user.controller;

import com.boogirun.boogi_run.auth.jwt.JwtProvider;
import com.boogirun.boogi_run.user.entity.User;
import com.boogirun.boogi_run.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private JwtProvider jwtProvider;

    @Test
    void 토큰_없이_보호된_API_호출시_401() throws Exception {
        mockMvc.perform(get("/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void 잘못된_토큰으로_호출시_401() throws Exception {
        mockMvc.perform(get("/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer garbage-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 유효한_토큰으로_내_정보를_조회한다() throws Exception {
        User user = userRepository.save(User.builder()
                .kakaoId(999999999L)
                .nickname("테스트러너")
                .profileImage(null)
                .build());
        String token = jwtProvider.createToken(user.getId());

        mockMvc.perform(get("/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.userId").value(user.getId()))
                .andExpect(jsonPath("$.data.nickname").value("테스트러너"));
    }

    @Test
    void 내_정보를_수정하면_보낸_필드만_갱신된다() throws Exception {
        User user = userRepository.save(User.builder()
                .kakaoId(999999998L)
                .nickname("테스트러너")
                .email("kakao@example.com")
                .profileImage(null)
                .build());
        String token = jwtProvider.createToken(user.getId());

        mockMvc.perform(patch("/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"홍길동\", \"nickname\": \"부기러너\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("홍길동"))
                .andExpect(jsonPath("$.data.nickname").value("부기러너"))
                .andExpect(jsonPath("$.data.email").value("kakao@example.com"));
    }

    @Test
    void 이메일_형식이_잘못되면_400() throws Exception {
        User user = userRepository.save(User.builder()
                .kakaoId(999999997L)
                .nickname("테스트러너")
                .profileImage(null)
                .build());
        String token = jwtProvider.createToken(user.getId());

        mockMvc.perform(patch("/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"not-an-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }
}
