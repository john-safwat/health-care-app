package com.elevate.health_care.features.telemedicine.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendMessageRequest(
        @NotBlank @Size(max = 4000) String content,
        @Size(max = 500) String attachmentUrl
) {}
