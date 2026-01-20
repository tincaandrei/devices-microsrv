package com.energy.monitoringservice.service;

import com.energy.monitoringservice.entity.HourlyConsumption;
import com.energy.monitoringservice.repository.HourlyConsumptionRepository;
import jakarta.transaction.Transactional;
import java.time.OffsetDateTime;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MeasurementAggregationService {

    private final HourlyConsumptionRepository repository;

    @Transactional
    public double recordMeasurement(UUID deviceId, OffsetDateTime timestamp, double value) {
        LocalDateTime hourStart = timestamp.toLocalDateTime()
                .withMinute(0)
                .withSecond(0)
                .withNano(0);
        HourlyConsumption existing = repository.findByDeviceIdAndHourStart(deviceId, hourStart);
        if (existing == null) {
            existing = new HourlyConsumption();
            existing.setDeviceId(deviceId);
            existing.setHourStart(hourStart);
            existing.setTotalKwh(value);
        } else {
            existing.setTotalKwh(existing.getTotalKwh() + value);
        }
        repository.save(existing);
        return existing.getTotalKwh();
    }
}
