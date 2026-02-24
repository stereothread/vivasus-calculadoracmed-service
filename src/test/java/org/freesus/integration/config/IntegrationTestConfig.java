/*
 * Price Calculator Standalone Service
 * Copyright (C) 2026 Carlos Sousa
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.freesus.integration.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties for integration tests.
 * Reads from application-test.yaml under 'integration' prefix.
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "integration")
public class IntegrationTestConfig {

    private CmedConfig cmed = new CmedConfig();
    private AuthConfig auth = new AuthConfig();
    private HttpConfig http = new HttpConfig();

    @Getter
    @Setter
    public static class CmedConfig {
        private String apiUrl;
    }

    @Getter
    @Setter
    public static class AuthConfig {
        private String tokenUrl;
        private String clientId;
        private String username;
        private String password;
        private String grantType;
    }

    @Getter
    @Setter
    public static class HttpConfig {
        private int timeoutSeconds;
    }
}
