package com.sentinel.backend.incident;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IncidentActionRequest(
        @NotBlank @Size(max = 200) String actor,
        @Size(max = 2000) String note
) {
}
