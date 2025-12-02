package com.energy.deviceservice.service;

import com.energy.deviceservice.entity.SyncedUser;
import com.energy.deviceservice.repository.SyncedUserRepository;
import jakarta.transaction.Transactional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserSyncService {

    private final SyncedUserRepository repository;

    @Transactional
    public void upsertUser(UUID userId, String firstName, String lastName, String email) {
        SyncedUser user = repository.findById(userId).orElseGet(SyncedUser::new);
        user.setId(userId);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(email);
        repository.save(user);
    }
}
