package com.sentinel.backend.device;

import jakarta.validation.constraints.Size;

/** Web-layer request body for {@code PUT /api/v1/devices/{id}}. */
public record DeviceUpdateRequest(
        @Size(max = 4000) String description,
        @Size(max = 200) String location
) {
}
