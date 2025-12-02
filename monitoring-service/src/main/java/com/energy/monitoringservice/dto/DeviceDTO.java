package com.energy.monitoringservice.dto;

import java.math.BigDecimal;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class DeviceDTO {
    private UUID id;
    private String name;
    private String description;
    private BigDecimal maximumConsumption;
    private BigDecimal powerConsumption;
    private UUID ownerId;
}
