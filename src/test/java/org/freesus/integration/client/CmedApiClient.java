/*
 * Price Calculator Standalone Service
 * Copyright (C) 2026 Carlos Sousa
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.freesus.integration.client;

import static org.freesus.integration.IntegrationTestConstants.*;

import java.time.Duration;
import java.util.List;

import org.freesus.integration.config.IntegrationTestConfig;
import org.freesus.integration.dto.CmedMedicationDTO;
import org.freesus.integration.dto.TokenResponse;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

import lombok.extern.slf4j.Slf4j;

/**
 * Client for ANVISA CMED API to fetch medication data for integration testing.
 * Uses OAuth2 authentication with client credentials.
 */
@Slf4j
@Component
public class CmedApiClient {

    private final WebClient webClient;
    private final IntegrationTestConfig config;
    private String cachedToken;

    public CmedApiClient(IntegrationTestConfig config) {
        this.config = config;
        this.webClient = createWebClient();
    }

    private WebClient createWebClient() {
        return WebClient.builder()
            .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(50 * 1024 * 1024)) // 50MB buffer for CMED response
            .build();
    }

    /**
     * Fetch medications from CMED API.
     * @return List of medications with price information
     */
    public List<CmedMedicationDTO> fetchMedications() {
        String token = getAccessToken();
        return fetchMedicationsWithToken(token);
    }

    private String getAccessToken() {
        if (cachedToken != null) {
            return cachedToken;
        }
        cachedToken = requestNewToken();
        return cachedToken;
    }

    private String requestNewToken() {
        log.info("Requesting access token from ANVISA auth server...");
        
        MultiValueMap<String, String> formData = buildTokenRequestBody();
        
        TokenResponse response = webClient.post()
            .uri(config.getAuth().getTokenUrl())
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body(BodyInserters.fromFormData(formData))
            .retrieve()
            .bodyToMono(TokenResponse.class)
            .timeout(Duration.ofSeconds(config.getHttp().getTimeoutSeconds()))
            .block();
        
        validateTokenResponse(response);
        log.info("Access token obtained successfully");
        return response.getAccessToken();
    }

    private MultiValueMap<String, String> buildTokenRequestBody() {
        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("grant_type", config.getAuth().getGrantType());
        formData.add("client_id", config.getAuth().getClientId());
        formData.add("username", config.getAuth().getUsername());
        formData.add("password", config.getAuth().getPassword());
        return formData;
    }

    private void validateTokenResponse(TokenResponse response) {
        if (response == null || response.getAccessToken() == null) {
            throw new IllegalStateException("Failed to obtain access token");
        }
    }

    private List<CmedMedicationDTO> fetchMedicationsWithToken(String token) {
        log.info("Fetching medications from CMED API...");
        
        List<CmedMedicationDTO> medications = webClient.get()
            .uri(config.getCmed().getApiUrl())
            .header(HEADER_AUTHORIZATION, BEARER_PREFIX + token)
            .header(HEADER_CONTENT_TYPE, CONTENT_TYPE_JSON)
            .retrieve()
            .bodyToMono(new ParameterizedTypeReference<List<CmedMedicationDTO>>() {})
            .timeout(Duration.ofSeconds(config.getHttp().getTimeoutSeconds()))
            .block();
        
        if (medications == null || medications.isEmpty()) {
            log.warn("Empty response from CMED API");
            return List.of();
        }
        log.info("Retrieved {} medications from CMED API", medications.size());
        return medications;
    }

    /**
     * Find a medication with a specific characteristic.
     */
    public CmedMedicationDTO findMedicationWithConfaz87(List<CmedMedicationDTO> medications) {
        return medications.stream()
            .filter(CmedMedicationDTO::isConfaz87)
            .filter(this::hasValidPf0)
            .findFirst()
            .orElse(null);
    }

    /**
     * Find a medication with hospital restriction.
     */
    public CmedMedicationDTO findMedicationWithHospitalRestriction(List<CmedMedicationDTO> medications) {
        return medications.stream()
            .filter(CmedMedicationDTO::isRestricaoHospitalar)
            .filter(this::hasValidPf0)
            .findFirst()
            .orElse(null);
    }

    /**
     * Find a medication with ICMS Zero.
     */
    public CmedMedicationDTO findMedicationWithIcmsZero(List<CmedMedicationDTO> medications) {
        return medications.stream()
            .filter(CmedMedicationDTO::isIcmsZero)
            .filter(this::hasValidPf0)
            .findFirst()
            .orElse(null);
    }

    /**
     * Find a standard medication without special flags.
     */
    public CmedMedicationDTO findStandardMedication(List<CmedMedicationDTO> medications) {
        return medications.stream()
            .filter(this::hasValidPf0)
            .filter(m -> !m.isConfaz87())
            .filter(m -> !m.isRestricaoHospitalar())
            .filter(m -> !m.isIcmsZero())
            .findFirst()
            .orElse(null);
    }

    private boolean hasValidPf0(CmedMedicationDTO medication) {
        return medication.getPf0() != null && 
               medication.getPf0().doubleValue() > 0;
    }
}
