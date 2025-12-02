package com.energy.monitoringservice.service;

import com.energy.monitoringservice.dto.DeviceDTO;
import com.energy.monitoringservice.dto.HourlyConsumptionDTO;
import com.energy.monitoringservice.repository.HourlyConsumptionRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

@Service
@RequiredArgsConstructor
public class MonitoringQueryService {

    private final HourlyConsumptionRepository hourlyConsumptionRepository;
    private final DeviceClient deviceClient;

    public List<HourlyConsumptionDTO> getDayForUser(LocalDate date, UUID userId, String roleHeader, String authorizationHeader) {
        List<DeviceDTO> devices = deviceClient.getDevicesByOwner(userId, roleHeader, userId, authorizationHeader);
        if (CollectionUtils.isEmpty(devices)) {
            return emptyDay();
        }
        List<UUID> deviceIds = devices.stream()
                .map(DeviceDTO::getId)
                .toList();
        return getDayForDevices(date, deviceIds);
    }

    public List<HourlyConsumptionDTO> getDayForDevice(LocalDate date, UUID deviceId) {
        return getDayForDevices(date, List.of(deviceId));
    }

    private List<HourlyConsumptionDTO> getDayForDevices(LocalDate date, List<UUID> deviceIds) {
        if (CollectionUtils.isEmpty(deviceIds)) {
            return emptyDay();
        }
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = start.plusDays(1);
        Map<Integer, Double> totalsByHour = hourlyConsumptionRepository
                .findAllByDeviceIdInAndHourStartBetween(deviceIds, start, end)
                .stream()
                .collect(Collectors.groupingBy(
                        row -> row.getHourStart().getHour(),
                        Collectors.summingDouble(row -> row.getTotalKwh())
                ));

        List<HourlyConsumptionDTO> result = new ArrayList<>();
        IntStream.range(0, 24).forEach(hour -> result.add(
                HourlyConsumptionDTO.builder()
                        .hour(hour)
                        .consumptionKwh(totalsByHour.getOrDefault(hour, 0.0))
                        .build()
        ));
        return result;
    }

    private List<HourlyConsumptionDTO> emptyDay() {
        List<HourlyConsumptionDTO> result = new ArrayList<>();
        IntStream.range(0, 24).forEach(hour -> result.add(
                HourlyConsumptionDTO.builder()
                        .hour(hour)
                        .consumptionKwh(0.0)
                        .build()
        ));
        return result;
    }
}
