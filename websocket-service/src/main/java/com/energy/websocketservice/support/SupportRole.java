package com.energy.websocketservice.support;

import java.util.Locale;

public enum SupportRole {
    ADMIN,
    USER;

    public static SupportRole from(String role) {
        if (role == null) {
            return USER;
        }
        String normalized = role.toUpperCase(Locale.ROOT);
        return normalized.contains("ADMIN") ? ADMIN : USER;
    }
}
