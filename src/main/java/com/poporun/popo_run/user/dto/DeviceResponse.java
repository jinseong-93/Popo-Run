package com.poporun.popo_run.user.dto;

import com.poporun.popo_run.user.entity.Device;
import com.poporun.popo_run.user.entity.DeviceOs;
import io.swagger.v3.oas.annotations.media.Schema;

// 등록된 디바이스 정보 (토큰 자체는 되돌려주지 않는다 — 앱이 이미 가진 값이고 노출할 이유가 없다)
public record DeviceResponse(
        @Schema(description = "디바이스 OS", example = "ANDROID")
        DeviceOs deviceOs,

        @Schema(description = "이번 요청으로 새로 등록됐으면 true, 기존 정보를 갱신했으면 false", example = "true")
        boolean created
) {

    public static DeviceResponse of(Device device, boolean created) {
        return new DeviceResponse(device.getOs(), created);
    }
}
