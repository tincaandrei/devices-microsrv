package com.energy.monitoringservice.repository;

import com.energy.monitoringservice.entity.SyncedUser;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SyncedUserRepository extends JpaRepository<SyncedUser, UUID> {
}
