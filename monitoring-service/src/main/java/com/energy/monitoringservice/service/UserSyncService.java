package com.energy.monitoringservice.service;

import com.energy.monitoringservice.entity.SyncedUser;
import com.energy.monitoringservice.repository.SyncedUserRepository;
import jakarta.transaction.Transactional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserSyncService {

    private final SyncedUserRepository repository;

    @Transactional
    public void upsertUser(UUID id, String firstName, String lastName, String email) {
        SyncedUser user = repository.findById(id).orElseGet(SyncedUser::new);
        user.setId(id);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(email);
        repository.save(user);
    }
}
