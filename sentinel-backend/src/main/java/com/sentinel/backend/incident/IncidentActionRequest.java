package com.sentinel.backend.incident;

import jakarta.validation.constraints.Size;

public record IncidentActionRequest(
        @Size(max = 2000) String note
) {
}
