package com.poporun.popo_run.user.controller;

import com.poporun.popo_run.common.response.ApiResponse;
import com.poporun.popo_run.user.dto.DeviceResponse;
import com.poporun.popo_run.user.dto.DeviceUpdateRequest;
import com.poporun.popo_run.user.dto.NicknameCheckResponse;
import com.poporun.popo_run.user.dto.UserMeResponse;
import com.poporun.popo_run.user.dto.UserUpdateRequest;
import com.poporun.popo_run.user.dto.UserWithdrawRequest;
import com.poporun.popo_run.user.dto.WithdrawalReasonResponse;
import com.poporun.popo_run.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "회원", description = "회원 정보 조회/수정")
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "내 정보 조회",
            description = "JWT 인증된 사용자의 정보(userId, 닉네임, 이름, 이메일, 프로필)를 반환합니다.")
    @GetMapping("/me")
    public ApiResponse<UserMeResponse> me(@AuthenticationPrincipal Long userId) {
        return ApiResponse.ok(userService.getMe(userId));
    }

    @Operation(summary = "내 정보 수정",
            description = "이름·이메일·닉네임·마케팅 수신 동의 중 보낸 필드만 갱신합니다 (null·빈 문자열은 무시). "
                    + "온보딩(기본정보 입력)과 마이페이지 수정 모두 이 API를 사용합니다.")
    @PatchMapping("/me")
    public ApiResponse<UserMeResponse> updateMe(@AuthenticationPrincipal Long userId,
                                                @Valid @RequestBody UserUpdateRequest request) {
        return ApiResponse.ok(userService.updateMe(userId, request));
    }

    @Operation(summary = "프로필 이미지 업로드",
            description = "프로필 이미지를 S3에 업로드하고 회원의 프로필 이미지 URL을 교체합니다. "
                    + "multipart/form-data의 image 필드로 전송 (jpg·png·webp, 최대 5MB). "
                    + "기존에 직접 업로드한 이미지는 삭제됩니다.")
    @PostMapping(value = "/me/profile-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UserMeResponse> updateProfileImage(@AuthenticationPrincipal Long userId,
                                                          @RequestPart("image") MultipartFile image) {
        return ApiResponse.ok(userService.updateProfileImage(userId, image));
    }

    @Operation(summary = "디바이스 정보 등록/갱신",
            description = "푸시 알림용 디바이스 토큰을 저장합니다. **없으면 등록하고 있으면 갱신**합니다(upsert). "
                    + "회원당 한 대만 보관하므로 마지막으로 등록한 기기가 푸시 대상이 됩니다.\n\n"
                    + "FCM 토큰은 앱 재설치·데이터 삭제·장기 미사용으로 수시로 바뀌므로, "
                    + "**앱은 토큰이 재발급될 때마다 이 API를 호출**해야 합니다. 로그인 시에만 갱신하면 죽은 토큰이 남습니다.")
    @PutMapping("/me/device")
    public ApiResponse<DeviceResponse> updateDevice(@AuthenticationPrincipal Long userId,
                                                    @Valid @RequestBody DeviceUpdateRequest request) {
        return ApiResponse.ok(userService.updateDevice(userId, request));
    }

    @Operation(summary = "탈퇴 사유 목록",
            description = "탈퇴 화면에 표시할 사유 목록을 **화면 문구까지 함께** 반환합니다. 배열 순서가 곧 노출 순서입니다. "
                    + "앱은 문구를 하드코딩하지 말고 이 API를 쓰세요 — 문구가 바뀌어도 앱을 다시 심사받을 필요가 없습니다. "
                    + "`detailInput`이 true인 항목을 고르면 직접 입력칸을 띄우고, 그 값을 탈퇴 요청의 `detail`에 담으면 됩니다.")
    @GetMapping("/withdrawal-reasons")
    public ApiResponse<List<WithdrawalReasonResponse>> getWithdrawalReasons() {
        return ApiResponse.ok(userService.getWithdrawalReasons());
    }

    @Operation(summary = "닉네임 중복 확인",
            description = "닉네임을 쓸 수 있는지 확인합니다. 앞뒤 공백은 무시하고, **대소문자도 구분하지 않습니다**"
                    + "(Runner와 runner는 같은 닉네임). 지금 내가 쓰고 있는 닉네임은 `available: true`로 응답합니다.\n\n"
                    + "⚠️ 이 결과는 **참고용**입니다 — 확인과 저장 사이에 다른 사람이 가져갈 수 있어, "
                    + "실제 저장(`PATCH /users/me`)이 409로 실패할 수 있습니다. 그 경우도 화면에서 처리해 주세요.")
    @GetMapping("/nickname/check")
    public ApiResponse<NicknameCheckResponse> checkNickname(@AuthenticationPrincipal Long userId,
                                                           @RequestParam String nickname) {
        return ApiResponse.ok(userService.checkNickname(userId, nickname));
    }

    @Operation(summary = "회원 탈퇴",
            description = "계정과 관련 데이터(디바이스·즐겨찾기·러닝 기록·알림·프로필 이미지)를 모두 삭제합니다. 복구 불가. "
                    + "**탈퇴 사유(`reason`)는 필수**이며, 기타(`OTHER`)를 고르면 `detail`에 직접 입력을 담습니다. "
                    + "사유는 개인 식별자 없이 통계용으로만 저장됩니다. 탈퇴 후 7일이 지나야 다시 가입할 수 있습니다.")
    @DeleteMapping("/me")
    public ApiResponse<Void> deleteMe(@AuthenticationPrincipal Long userId,
                                      @Valid @RequestBody UserWithdrawRequest request) {
        userService.deleteMe(userId, request);
        return ApiResponse.ok();
    }
}
