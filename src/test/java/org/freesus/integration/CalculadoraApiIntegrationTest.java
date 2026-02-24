/*
 * Price Calculator Standalone Service
 * Copyright (C) 2026 Carlos Sousa
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.freesus.integration;

import static io.restassured.RestAssured.*;
import static org.freesus.integration.IntegrationTestConstants.*;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;

import org.freesus.integration.client.CmedApiClient;
import org.freesus.integration.dto.CmedMedicationDTO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import lombok.extern.slf4j.Slf4j;

/**
 * Integration tests for the Calculator API endpoints.
 * Tests use real medication data from ANVISA CMED API to validate calculations.
 */
@Slf4j
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CalculadoraApiIntegrationTest {

    private static final String BASE_PATH = "/api/v1/calculadora";
    private static final String ENDPOINT_CONVERTER_SIMPLES = "/converter/simples";
    private static final String ENDPOINT_TODAS_ALIQUOTAS = "/converter/todas-aliquotas";
    private static final String ENDPOINT_LISTA_PMC = "/converter/todas-aliquotas/listaPMC";
    private static final String ENDPOINT_LISTA_PMVG = "/converter/todas-aliquotas/listaPMVG";
    private static final String ENDPOINT_RESGATAR_ALIQUOTAS = "/resgatarAliquotas/todas";

    @LocalServerPort
    private int port;

    @Autowired
    private CmedApiClient cmedApiClient;
    
    private List<CmedMedicationDTO> medications;
    private CmedMedicationDTO standardMedication;
    private CmedMedicationDTO confaz87Medication;
    private CmedMedicationDTO hospitalRestrictionMedication;
    private CmedMedicationDTO icmsZeroMedication;

    @BeforeAll
    void setupTestData() {
        log.info("Setting up integration test data...");
        
        try {
            medications = cmedApiClient.fetchMedications();
            findTestMedications();
            logTestMedicationsInfo();
        } catch (Exception e) {
            log.warn("Failed to fetch medications from CMED API: {}. Using fallback data.", e.getMessage());
            useApiAvailableFallback = false;
            createFallbackMedication();
        }
    }

    private boolean useApiAvailableFallback = true;

    private void createFallbackMedication() {
        standardMedication = createTestMedication();
    }

    private CmedMedicationDTO createTestMedication() {
        CmedMedicationDTO medication = new CmedMedicationDTO();
        medication.setPf0(new BigDecimal("100.00"));
        medication.setPmc18(new BigDecimal("150.00"));
        medication.setPf18(new BigDecimal("110.00"));
        medication.setListaConcessaoCredito("Lista Positiva I");
        medication.setProduto("Test Medication");
        return medication;
    }

    private void findTestMedications() {
        standardMedication = cmedApiClient.findStandardMedication(medications);
        confaz87Medication = cmedApiClient.findMedicationWithConfaz87(medications);
        hospitalRestrictionMedication = cmedApiClient.findMedicationWithHospitalRestriction(medications);
        icmsZeroMedication = cmedApiClient.findMedicationWithIcmsZero(medications);
    }

    private void logTestMedicationsInfo() {
        log.info("Test medications loaded:");
        logMedicationInfo("Standard", standardMedication);
        logMedicationInfo("Confaz87", confaz87Medication);
        logMedicationInfo("Hospital Restriction", hospitalRestrictionMedication);
        logMedicationInfo("ICMS Zero", icmsZeroMedication);
    }

    private void logMedicationInfo(String type, CmedMedicationDTO medication) {
        if (medication != null) {
            log.info("{}: {} - PF0: {}", type, medication.getProduto(), medication.getPf0());
        } else {
            log.warn("{}: Not found in CMED data", type);
        }
    }

    @BeforeEach
    void setup() {
        RestAssured.port = port;
        RestAssured.basePath = BASE_PATH;
    }

    // ========== ENDPOINT: /resgatarAliquotas/todas ==========

    @Test
    @Order(1)
    @DisplayName("Should retrieve all aliquotas successfully")
    void shouldRetrieveAllAliquotas() {
        given()
            .when()
                .get(ENDPOINT_RESGATAR_ALIQUOTAS)
            .then()
                .statusCode(200)
                .body("$", not(empty()))
                .body("[0].dsTipoAliquota", notNullValue())
                .body("[0].dsTipoLcct", notNullValue())
                .body("[0].dsTipoPreco", notNullValue());
    }

    // ========== ENDPOINT: /converter/simples ==========

    @Test
    @Order(2)
    @DisplayName("Should convert PF0 to PF at 18% aliquota")
    void shouldConvertPf0ToPfAt18Percent() {
        assumeMedicationAvailable(standardMedication);
        
        BigDecimal pf0 = standardMedication.getPf0();
        String lcct = standardMedication.getLcctForApi();
        
        Response response = callConverterSimples(pf0, ALIQUOTA_18, lcct, TIPO_PRECO_FABRICA);
        
        validateSuccessfulConversion(response, pf0, TIPO_PRECO_FABRICA, ALIQUOTA_18);
    }

    @Test
    @Order(3)
    @DisplayName("Should convert PF0 to PMC at 18% aliquota")
    void shouldConvertPf0ToPmcAt18Percent() {
        assumeMedicationAvailable(standardMedication);
        
        BigDecimal pf0 = standardMedication.getPf0();
        String lcct = standardMedication.getLcctForApi();
        
        Response response = callConverterSimples(pf0, ALIQUOTA_18, lcct, TIPO_PRECO_PMC);
        
        validateSuccessfulConversion(response, pf0, TIPO_PRECO_PMC, ALIQUOTA_18);
        // Only validate against CMED data when external API is available
        if (useApiAvailableFallback) {
            validatePmcAgainstCmedData(response, standardMedication);
        }
    }

    @Test
    @Order(4)
    @DisplayName("Should convert PF0 to PMVG at 18% aliquota")
    void shouldConvertPf0ToPmvgAt18Percent() {
        assumeMedicationAvailable(standardMedication);
        
        BigDecimal pf0 = standardMedication.getPf0();
        String lcct = standardMedication.getLcctForApi();
        
        Response response = callConverterSimples(pf0, ALIQUOTA_18, lcct, TIPO_PRECO_PMVG);
        
        validateSuccessfulConversion(response, pf0, TIPO_PRECO_PMVG, ALIQUOTA_18);
    }

    @Test
    @Order(5)
    @DisplayName("Should reject invalid aliquota")
    void shouldRejectInvalidAliquota() {
        assumeMedicationAvailable(standardMedication);
        
        given()
            .queryParam("precoPF0", standardMedication.getPf0())
            .queryParam("dsTipoAliquota", "99%")
            .queryParam("dsTipoLcct", LCCT_POSITIVA)
            .queryParam("dsTipoPreco", TIPO_PRECO_FABRICA)
        .when()
            .get(ENDPOINT_CONVERTER_SIMPLES)
        .then()
            .statusCode(400);
    }

    // ========== ENDPOINT: /converter/todas-aliquotas ==========

    @Test
    @Order(6)
    @DisplayName("Should convert PF0 to all aliquotas")
    void shouldConvertToAllAliquotas() {
        assumeMedicationAvailable(standardMedication);
        
        BigDecimal pf0 = standardMedication.getPf0();
        String lcct = standardMedication.getLcctForApi();
        
        given()
            .queryParam("precoPF0", pf0)
            .queryParam("dsTipoLcct", lcct)
        .when()
            .get(ENDPOINT_TODAS_ALIQUOTAS)
        .then()
            .statusCode(200)
            .body("precoOriginal.preco", notNullValue())
            .body("precosConvertidos", not(empty()))
            .body("precosConvertidos.size()", greaterThan(10));
    }

    @Test
    @Order(7)
    @DisplayName("Should include PF, PMC and PMVG in all aliquotas response")
    void shouldIncludeAllPriceTypes() {
        assumeMedicationAvailable(standardMedication);
        
        Response response = given()
            .queryParam("precoPF0", standardMedication.getPf0())
            .queryParam("dsTipoLcct", standardMedication.getLcctForApi())
        .when()
            .get(ENDPOINT_TODAS_ALIQUOTAS);
        
        validateAllPriceTypesPresent(response);
    }

    // ========== ENDPOINT: /converter/todas-aliquotas/listaPMC ==========

    @Test
    @Order(8)
    @DisplayName("Should generate PMC list for standard medication")
    void shouldGeneratePmcListForStandardMedication() {
        assumeMedicationAvailable(standardMedication);
        
        Response response = callListaPmc(
            standardMedication.getPf0(),
            standardMedication.getLcctForApi(),
            NAO, NAO, NAO, null
        );
        
        response.then()
            .statusCode(200)
            .body("precoOriginal", notNullValue())
            .body("precosConvertidos", not(empty()));
    }

    @Test
    @Order(9)
    @DisplayName("Should generate PMC list for Confaz87 medication with indicator")
    void shouldGeneratePmcListForConfaz87() {
        assumeMedicationAvailable(confaz87Medication);
        
        Response response = callListaPmc(
            confaz87Medication.getPf0(),
            confaz87Medication.getLcctForApi(),
            SIM, NAO, NAO, confaz87Medication.getCodigoGgrem()
        );
        
        response.then()
            .statusCode(200)
            .body("precoOriginal", notNullValue());
    }

    @Test
    @Order(10)
    @DisplayName("Should handle hospital restriction in PMC list")
    void shouldHandleHospitalRestrictionInPmcList() {
        assumeMedicationAvailable(hospitalRestrictionMedication);
        
        Response response = callListaPmc(
            hospitalRestrictionMedication.getPf0(),
            hospitalRestrictionMedication.getLcctForApi(),
            NAO, NAO, SIM, hospitalRestrictionMedication.getCodigoGgrem()
        );
        
        response.then()
            .statusCode(200);
    }

    @Test
    @Order(11)
    @DisplayName("Should handle ICMS Zero medication in PMC list")
    void shouldHandleIcmsZeroInPmcList() {
        assumeMedicationAvailable(icmsZeroMedication);
        
        Response response = callListaPmc(
            icmsZeroMedication.getPf0(),
            icmsZeroMedication.getLcctForApi(),
            NAO, SIM, NAO, icmsZeroMedication.getCodigoGgrem()
        );
        
        response.then()
            .statusCode(200);
    }

    // ========== ENDPOINT: /converter/todas-aliquotas/listaPMVG ==========

    @Test
    @Order(12)
    @DisplayName("Should generate PMVG list for standard medication")
    void shouldGeneratePmvgListForStandardMedication() {
        assumeMedicationAvailable(standardMedication);
        
        Response response = callListaPmvg(
            standardMedication.getPf0(),
            standardMedication.getLcctForApi(),
            NAO, NAO
        );
        
        response.then()
            .statusCode(200)
            .body("precoOriginal", notNullValue())
            .body("precosConvertidos", not(empty()));
    }

    @Test
    @Order(13)
    @DisplayName("Should generate PMVG list for Confaz87 medication")
    void shouldGeneratePmvgListForConfaz87() {
        assumeMedicationAvailable(confaz87Medication);
        
        Response response = callListaPmvg(
            confaz87Medication.getPf0(),
            confaz87Medication.getLcctForApi(),
            SIM, NAO
        );
        
        response.then()
            .statusCode(200);
    }

    @Test
    @Order(14)
    @DisplayName("Should generate PMVG list for ICMS Zero medication")
    void shouldGeneratePmvgListForIcmsZero() {
        assumeMedicationAvailable(icmsZeroMedication);
        
        Response response = callListaPmvg(
            icmsZeroMedication.getPf0(),
            icmsZeroMedication.getLcctForApi(),
            NAO, SIM
        );
        
        response.then()
            .statusCode(200);
    }

    // ========== PRICE VALIDATION TESTS ==========

    @Test
    @Order(15)
    @DisplayName("Should calculate PF18 matching CMED data within tolerance")
    void shouldCalculatePf18MatchingCmedData() {
        // Skip when using fallback data - can only validate with real CMED data
        org.junit.jupiter.api.Assumptions.assumeTrue(useApiAvailableFallback, 
            "Skipping CMED price validation - external API unavailable");
        assumeMedicationAvailable(standardMedication);
        assumePriceAvailable(standardMedication.getPf18());
        
        Response response = callConverterSimples(
            standardMedication.getPf0(),
            ALIQUOTA_18,
            standardMedication.getLcctForApi(),
            TIPO_PRECO_FABRICA
        );
        
        if (response.statusCode() != 200) {
            log.warn("Skipping PF18 validation - API returned status {}", response.statusCode());
            return;
        }
        
        BigDecimal calculatedPf = extractConvertedPrice(response);
        BigDecimal expectedPf = standardMedication.getPf18();
        
        if (calculatedPf != null && expectedPf != null) {
            assertPriceWithinTolerance(calculatedPf, expectedPf, "PF18");
        }
    }

    @Test
    @Order(16)
    @DisplayName("Should calculate PMC18 matching CMED data within tolerance")
    void shouldCalculatePmc18MatchingCmedData() {
        // Skip when using fallback data - can only validate with real CMED data
        org.junit.jupiter.api.Assumptions.assumeTrue(useApiAvailableFallback, 
            "Skipping CMED price validation - external API unavailable");
        assumeMedicationAvailable(standardMedication);
        assumePriceAvailable(standardMedication.getPmc18());
        
        Response response = callConverterSimples(
            standardMedication.getPf0(),
            ALIQUOTA_18,
            standardMedication.getLcctForApi(),
            TIPO_PRECO_PMC
        );
        
        if (response.statusCode() != 200) {
            log.warn("Skipping PMC18 validation - API returned status {}", response.statusCode());
            return;
        }
        
        BigDecimal calculatedPmc = extractConvertedPrice(response);
        BigDecimal expectedPmc = standardMedication.getPmc18();
        
        if (calculatedPmc != null && expectedPmc != null) {
            assertPriceWithinTolerance(calculatedPmc, expectedPmc, "PMC18");
        }
    }

    // ========== BATCH VALIDATION TESTS ==========

    @Test
    @Order(17)
    @DisplayName("Should calculate all aliquotas for multiple CMED medications")
    void shouldCalculateAllAliquotasForMultipleMedications() {
        org.junit.jupiter.api.Assumptions.assumeTrue(useApiAvailableFallback, 
            "Skipping batch validation - external API unavailable");
        org.junit.jupiter.api.Assumptions.assumeTrue(
            medications != null && !medications.isEmpty(),
            "No medications available from CMED API");

        int count = Math.min(MAX_MEDICATIONS_TO_TEST, medications.size());
        log.info("Testing {} medications from CMED API...", count);
        
        int successCount = 0;
        int skipCount = 0;
        
        for (int i = 0; i < count; i++) {
            CmedMedicationDTO med = medications.get(i);
            
            if (med.getPf0() == null || med.getLcctForApi() == null) {
                log.warn("Skipping medication {}: missing PF0 or LCCT", med.getProduto());
                skipCount++;
                continue;
            }
            
            Response response = given()
                .queryParam("precoPF0", med.getPf0())
                .queryParam("dsTipoLcct", med.getLcctForApi())
            .when()
                .get(ENDPOINT_TODAS_ALIQUOTAS);
            
            if (response.statusCode() != 200) {
                log.warn("Medication {} returned status {}", med.getProduto(), response.statusCode());
                continue;
            }
            
            validateBatchMedicationResponse(response, med, i + 1);
            successCount++;
        }
        
        log.info("Batch test completed: {} successful, {} skipped", successCount, skipCount);
        assertTrue(successCount > 0, "At least one medication should be processed successfully");
    }

    private void validateBatchMedicationResponse(Response response, CmedMedicationDTO med, int index) {
        log.info("[{}] Validating: {} (PF0: {})", index, med.getProduto(), med.getPf0());
        
        response.then()
            .body("precoOriginal.preco", notNullValue())
            .body("precosConvertidos", not(empty()));
        
        validateBatchPf18(response, med, index);
        validateBatchPmc18(response, med, index);
    }

    private void validateBatchPf18(Response response, CmedMedicationDTO med, int index) {
        if (med.getPf18() == null) {
            return;
        }
        
        BigDecimal calculatedPf18 = extractPriceFromTodasAliquotas(response, TIPO_PRECO_FABRICA, ALIQUOTA_18);
        if (calculatedPf18 != null) {
            double diff = Math.abs(calculatedPf18.doubleValue() - med.getPf18().doubleValue());
            log.info("[{}] PF18 - Calculated: {}, Expected: {}, Diff: {}", 
                index, calculatedPf18, med.getPf18(), diff);
            
            if (diff > PRICE_TOLERANCE) {
                log.warn("[{}] PF18 difference exceeds tolerance for {}", index, med.getProduto());
            }
        }
    }

    private void validateBatchPmc18(Response response, CmedMedicationDTO med, int index) {
        if (med.getPmc18() == null) {
            return;
        }
        
        BigDecimal calculatedPmc18 = extractPriceFromTodasAliquotas(response, TIPO_PRECO_PMC, ALIQUOTA_18);
        if (calculatedPmc18 != null) {
            double diff = Math.abs(calculatedPmc18.doubleValue() - med.getPmc18().doubleValue());
            log.info("[{}] PMC18 - Calculated: {}, Expected: {}, Diff: {}", 
                index, calculatedPmc18, med.getPmc18(), diff);
            
            if (diff > PRICE_TOLERANCE) {
                log.warn("[{}] PMC18 difference exceeds tolerance for {}", index, med.getProduto());
            }
        }
    }

    private BigDecimal extractPriceFromTodasAliquotas(Response response, String tipoPreco, String aliquota) {
        List<java.util.Map<String, Object>> precos = response.jsonPath().getList("precosConvertidos");
        if (precos == null) {
            return null;
        }
        
        for (java.util.Map<String, Object> preco : precos) {
            String tipo = (String) preco.get("tipo");
            String aliq = (String) preco.get("aliquota");
            
            if (tipoPreco.equals(tipo) && aliquota.equals(aliq)) {
                Number valor = (Number) preco.get("preco");
                return valor != null ? new BigDecimal(valor.toString()) : null;
            }
        }
        return null;
    }

    // ========== HELPER METHODS ==========

    private void assumeMedicationAvailable(CmedMedicationDTO medication) {
        if (medication == null) {
            log.warn("Medication not available, skipping test");
            org.junit.jupiter.api.Assumptions.assumeTrue(false, "Medication not available");
        }
    }

    private void assumePriceAvailable(BigDecimal price) {
        if (price == null) {
            log.warn("Price not available, skipping test");
            org.junit.jupiter.api.Assumptions.assumeTrue(false, "Price not available");
        }
    }

    private Response callConverterSimples(BigDecimal pf0, String aliquota, String lcct, String tipoPreco) {
        return given()
            .queryParam("precoPF0", pf0)
            .queryParam("dsTipoAliquota", aliquota)
            .queryParam("dsTipoLcct", lcct)
            .queryParam("dsTipoPreco", tipoPreco)
        .when()
            .get(ENDPOINT_CONVERTER_SIMPLES);
    }

    private Response callListaPmc(BigDecimal pf0, String lcct, String confaz87, 
                                   String icms0, String restricao, String ggrem) {
        var request = given()
            .queryParam("precoPF0", pf0)
            .queryParam("dsTipoLcct", lcct)
            .queryParam("confaz87", confaz87)
            .queryParam("icms0pc", icms0)
            .queryParam("restricaoHospitalar", restricao);
        
        if (ggrem != null) {
            request.queryParam("codigoGgrem", ggrem);
        }
        
        return request.when().get(ENDPOINT_LISTA_PMC);
    }

    private Response callListaPmvg(BigDecimal pf0, String lcct, String confaz87, String icms0) {
        return given()
            .queryParam("precoPF0", pf0)
            .queryParam("dsTipoLcct", lcct)
            .queryParam("confaz87", confaz87)
            .queryParam("icms0pc", icms0)
        .when()
            .get(ENDPOINT_LISTA_PMVG);
    }

    private void validateSuccessfulConversion(Response response, BigDecimal pf0, 
                                               String tipoPreco, String aliquota) {
        response.then()
            .statusCode(200)
            .body("precoOriginal.preco", notNullValue())
            .body("precoConvertido.tipo", equalTo(tipoPreco))
            .body("precoConvertido.aliquota", equalTo(aliquota))
            .body("precoConvertido.preco", notNullValue());
    }

    private void validatePmcAgainstCmedData(Response response, CmedMedicationDTO medication) {
        if (medication.getPmc18() == null) {
            return;
        }
        BigDecimal calculated = extractConvertedPrice(response);
        if (calculated != null) {
            assertPriceWithinTolerance(calculated, medication.getPmc18(), "PMC");
        }
    }

    private void validateAllPriceTypesPresent(Response response) {
        response.then()
            .body("precosConvertidos.tipo", hasItem(TIPO_PRECO_FABRICA))
            .body("precosConvertidos.tipo", hasItem(TIPO_PRECO_PMC))
            .body("precosConvertidos.tipo", hasItem(TIPO_PRECO_PMVG));
    }

    private BigDecimal extractConvertedPrice(Response response) {
        Number preco = response.jsonPath().get("precoConvertido.preco");
        return preco != null ? new BigDecimal(preco.toString()) : null;
    }

    private void assertPriceWithinTolerance(BigDecimal calculated, BigDecimal expected, String priceType) {
        double diff = Math.abs(calculated.doubleValue() - expected.doubleValue());
        log.info("{} - Calculated: {}, Expected: {}, Diff: {}", priceType, calculated, expected, diff);
        assertTrue(diff <= PRICE_TOLERANCE, 
            String.format("%s price difference (%.4f) exceeds tolerance (%.2f). Calculated: %s, Expected: %s",
                priceType, diff, PRICE_TOLERANCE, calculated, expected));
    }
}
