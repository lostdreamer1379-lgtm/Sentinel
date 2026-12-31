package com.sentinel.backend.device;

import com.sentinel.core.device.DeviceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Web-layer request body for {@code POST /api/v1/devices}.
 *
 * <p>Distinct from {@code com.sentinel.core.device.RegisterDeviceCommand}
 * on purpose: this type carries Jakarta Bean Validation annotations
 * ({@code @NotBlank}, {@code @Size}), which sentinel-core must not depend
 * on. Request-shape validation ("was a name provided at all") happens here,
 * at the boundary; domain validation ("is this name non-blank after
 * trimming, per the aggregate's own rules") happens inside
 * {@code Device.register} regardless of which caller reaches it. The
 * controller converts this into a {@code RegisterDeviceCommand} before
 * calling the service.
 */
public record DeviceRegistrationRequest(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 4000) String description,
        @NotNull DeviceType deviceType,
        @Size(max = 200) String location,
        Set<String> tags
) {
}
