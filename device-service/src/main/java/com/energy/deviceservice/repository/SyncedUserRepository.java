package com.energy.deviceservice.repository;

import com.energy.deviceservice.entity.SyncedUser;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SyncedUserRepository extends JpaRepository<SyncedUser, UUID> {
    boolean existsByEmail(String email);
}
