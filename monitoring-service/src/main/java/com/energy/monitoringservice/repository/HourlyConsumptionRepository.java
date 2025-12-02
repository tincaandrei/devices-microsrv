package com.energy.monitoringservice.repository;

import com.energy.monitoringservice.entity.HourlyConsumption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HourlyConsumptionRepository extends JpaRepository<HourlyConsumption, UUID> {
    List<HourlyConsumption> findAllByDeviceIdInAndHourStartBetween(Iterable<UUID> deviceIds, LocalDateTime start, LocalDateTime end);
    HourlyConsumption findByDeviceIdAndHourStart(UUID deviceId, LocalDateTime hourStart);
}
