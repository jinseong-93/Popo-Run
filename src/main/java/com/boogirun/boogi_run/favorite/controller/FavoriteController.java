package com.boogirun.boogi_run.favorite.controller;

import com.boogirun.boogi_run.common.response.ApiResponse;
import com.boogirun.boogi_run.favorite.dto.FavoriteResponse;
import com.boogirun.boogi_run.favorite.service.FavoriteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "즐겨찾기", description = "갈맷길 구간 즐겨찾기 등록/해제/조회")
@RestController
@RequestMapping("/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    @Operation(summary = "내 즐겨찾기 목록",
            description = "즐겨찾기한 구간 목록을 최신 등록순으로 반환합니다 (구간의 코스 정보 포함).")
    @GetMapping
    public ApiResponse<List<FavoriteResponse>> getFavorites(@AuthenticationPrincipal Long userId) {
        return ApiResponse.ok(favoriteService.getFavorites(userId));
    }

    @Operation(summary = "즐겨찾기 등록",
            description = "구간을 즐겨찾기에 추가합니다. 이미 등록된 구간이면 에러 없이 성공 처리됩니다(멱등). 예: /favorites/1-1")
    @PostMapping("/{sectionId}")
    public ApiResponse<Void> addFavorite(@AuthenticationPrincipal Long userId,
                                         @PathVariable String sectionId) {
        favoriteService.addFavorite(userId, sectionId);
        return ApiResponse.ok();
    }

    @Operation(summary = "즐겨찾기 해제",
            description = "구간을 즐겨찾기에서 제거합니다. 등록되어 있지 않아도 에러 없이 성공 처리됩니다(멱등).")
    @DeleteMapping("/{sectionId}")
    public ApiResponse<Void> removeFavorite(@AuthenticationPrincipal Long userId,
                                            @PathVariable String sectionId) {
        favoriteService.removeFavorite(userId, sectionId);
        return ApiResponse.ok();
    }
}
