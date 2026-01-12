package com.energy.monitoringservice.repository;

import com.energy.monitoringservice.entity.DeviceRecord;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceRecordRepository extends JpaRepository<DeviceRecord, UUID> {
}
