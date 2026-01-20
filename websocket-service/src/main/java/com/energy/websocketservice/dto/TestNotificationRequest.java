package com.energy.websocketservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import lombok.Data;

@Data
public class TestNotificationRequest {
    @NotBlank
    private String deviceId;

    @NotBlank
    private String deviceName;

    private String userId;

    @NotNull
    private Double measuredValue;

    @NotNull
    private Double threshold;

    private OffsetDateTime timestamp;

    private String message;
}
