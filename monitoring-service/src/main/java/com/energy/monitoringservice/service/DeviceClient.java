package com.energy.monitoringservice.service;

import com.energy.monitoringservice.dto.DeviceDTO;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
@RequiredArgsConstructor
@Slf4j
public class DeviceClient {

    private final RestTemplate restTemplate;

    @Value("${services.device.base-url}")
    private String deviceServiceBaseUrl;

    public List<DeviceDTO> getDevicesByOwner(UUID ownerId, String roleHeader, UUID requesterId, String authorizationHeader) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set(HttpHeaders.AUTHORIZATION, authorizationHeader);
            if (roleHeader != null && !roleHeader.isBlank()) {
                headers.set("X-Role", roleHeader);
            }
            if (requesterId != null) {
                headers.set("X-User-Id", requesterId.toString());
            }
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            ResponseEntity<List<DeviceDTO>> response = restTemplate.exchange(
                    deviceServiceBaseUrl + "/devices/owner/" + ownerId,
                    HttpMethod.GET,
                    entity,
                    new ParameterizedTypeReference<List<DeviceDTO>>() {
                    }
            );
            return response.getBody() == null ? Collections.emptyList() : response.getBody();
        } catch (Exception ex) {
            log.warn("Failed to fetch devices for owner {}: {}", ownerId, ex.getMessage());
            return Collections.emptyList();
        }
    }
}
