package com.energy.monitoringservice.service;

import com.energy.monitoringservice.entity.DeviceRecord;
import com.energy.monitoringservice.repository.DeviceRecordRepository;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DeviceSyncService {

    private final DeviceRecordRepository repository;

    @Transactional
    public DeviceRecord upsertDevice(UUID id, String name, BigDecimal maximumConsumption, BigDecimal powerConsumption) {
        DeviceRecord device = repository.findById(id).orElseGet(DeviceRecord::new);
        device.setId(id);
        device.setName(name != null ? name : "Device " + id);
        device.setMaximumConsumption(maximumConsumption);
        device.setPowerConsumption(powerConsumption);
        return repository.save(device);
    }

    @Transactional
    public DeviceRecord ensureDeviceExists(UUID id) {
        return repository.findById(id)
                .orElseGet(() -> {
                    DeviceRecord record = new DeviceRecord();
                    record.setId(id);
                    record.setName("Device " + id);
                    return repository.save(record);
                });
    }
}
