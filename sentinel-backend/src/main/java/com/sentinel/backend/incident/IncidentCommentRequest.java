package com.sentinel.backend.incident;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IncidentCommentRequest(
        @NotBlank @Size(max = 200) String author,
        @NotBlank @Size(max = 2000) String message
) {
}
