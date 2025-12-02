package com.energy.monitoringservice.dto;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class HourlyConsumptionDTO {
    int hour;
    double consumptionKwh;
}
