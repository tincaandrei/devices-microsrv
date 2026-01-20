package com.energy.websocketservice.support;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuthServiceClient {

    private final RestTemplate restTemplate;

    @Value("${services.auth.base-url:http://auth-service:8081}")
    private String authBaseUrl;

    public SupportChatIdentity validateToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String rawToken = token.startsWith("Bearer ") ? token.substring(7) : token;
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + rawToken);
        try {
            ResponseEntity<AuthValidationResponse> response = restTemplate.exchange(
                    authBaseUrl + "/auth/validate",
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    AuthValidationResponse.class
            );
            if (!response.getStatusCode().is2xxSuccessful()) {
                return null;
            }
            AuthValidationResponse body = response.getBody();
            if (body == null || !body.isValid()) {
                return null;
            }
            UUID credentialId = body.getCredentialId();
            if (credentialId == null) {
                return null;
            }
            SupportRole role = SupportRole.from(body.getRole());
            return new SupportChatIdentity(credentialId.toString(), body.getUsername(), role);
        } catch (RestClientException ex) {
            log.warn("Failed to validate support chat token: {}", ex.getMessage());
            return null;
        }
    }
}
