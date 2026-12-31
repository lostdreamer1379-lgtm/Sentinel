package com.sentinel.backend.device;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Web-layer request body for {@code PATCH /api/v1/devices/{id}/name}. */
public record DeviceRenameRequest(@NotBlank @Size(max = 200) String name) {
}
