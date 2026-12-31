package com.sentinel.backend.incident;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IncidentAssignmentRequest(
        @NotBlank @Size(max = 200) String actor,
        @NotBlank @Size(max = 200) String assignee
) {
}
