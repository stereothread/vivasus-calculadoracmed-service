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

/**
 * Constants for integration tests - static values only.
 * Configuration properties (URLs, credentials) are in application-test.yaml.
 * Following AI-RULES: Avoid literals in methods, use static private attributes.
 */
public final class IntegrationTestConstants {

    // HTTP Headers
    public static final String HEADER_AUTHORIZATION = "Authorization";
    public static final String HEADER_CONTENT_TYPE = "Content-Type";
    public static final String CONTENT_TYPE_FORM = "application/x-www-form-urlencoded";
    public static final String CONTENT_TYPE_JSON = "application/json";
    public static final String BEARER_PREFIX = "Bearer ";
    
    // Test Configuration
    public static final int MAX_MEDICATIONS_TO_TEST = 5;
    
    // Price Types
    public static final String TIPO_PRECO_FABRICA = "Fábrica";
    public static final String TIPO_PRECO_PMC = "Máximo ao Consumidor";
    public static final String TIPO_PRECO_PMVG = "Máximo ao Governo";
    
    // LCCT Types (must match database values in TD_TIPO_LCCT)
    public static final String LCCT_POSITIVA = "Lista Positiva I";
    public static final String LCCT_NEGATIVA = "Lista Negativa";
    public static final String LCCT_NEUTRA = "Lista Neutra";
    
    // Aliquotas for testing
    public static final String ALIQUOTA_0 = "0%";
    public static final String ALIQUOTA_12 = "12%";
    public static final String ALIQUOTA_17 = "17%";
    public static final String ALIQUOTA_18 = "18%";
    public static final String ALIQUOTA_20 = "20%";
    
    // Validation values
    public static final String SIM = "Sim";
    public static final String NAO = "Não";
    
    // Tolerance for price comparison (in cents)
    public static final double PRICE_TOLERANCE = 0.02;
    
    private IntegrationTestConstants() {
        // Utility class - prevent instantiation
    }
}
