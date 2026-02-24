/*
 * Price Calculator Standalone Service
 * Copyright (C) 2026 Carlos Sousa
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 * Author: Carlos Sousa
 */
package org.freesus.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import javax.annotation.PostConstruct;

import org.freesus.entity.ParametrizacaoCap;
import org.freesus.repository.ParametrizacaoCapRepository;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service for retrieving CAP (Coeficiente de Adequação de Preço) values.
 * 
 * CAP is stored in TD_PARAMETRIZACAO_CAP column NU_COEFICIENTE_CAP as a decimal coefficient
 * (e.g., 0.2153 for 21.53%). The column has precision 5, scale 4.
 * 
 * The CAP value is cached on startup to avoid repeated database queries during
 * batch processing of PMVG calculations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CapService {
    
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    
    private final ParametrizacaoCapRepository parametrizacaoCapRepository;
    
    /** Cached CAP value as decimal coefficient (e.g., 0.2153 for 21.53%) - directly from database */
    private volatile BigDecimal cachedCapDecimal;
    
    /** Cached CAP value as percentage (e.g., 21.53 for 21.53%) - for display purposes */
    private volatile BigDecimal cachedCapPercentage;
    
    /**
     * Initializes the CAP cache on startup.
     * This ensures the CAP value is loaded once from the database.
     */
    @PostConstruct
    public void initializeCache() {
        loadCapFromDatabase();
    }
    
    /**
     * Loads CAP value from database into cache.
     * The database stores CAP as a decimal coefficient (e.g., 0.2153), NOT as a percentage.
     * Called on startup and can be called to refresh the cache.
     */
    public void loadCapFromDatabase() {
        try {
            ParametrizacaoCap parametrizacaoCap = findActiveParametrizacao();
            // Database stores decimal coefficient directly (e.g., 0.2153)
            cachedCapDecimal = parametrizacaoCap.getPcCap();
            // Convert to percentage for display (e.g., 21.53)
            cachedCapPercentage = convertDecimalToPercentage(cachedCapDecimal);
            log.info("CAP cache initialized: {} (decimal) = {}%", cachedCapDecimal, cachedCapPercentage);
        } catch (Exception e) {
            log.warn("Failed to initialize CAP cache: {}. Will retry on next access.", e.getMessage());
        }
    }
    
    /**
     * Retrieves the active CAP factor as a decimal value.
     * Uses cached value if available.
     * 
     * @return CAP as decimal (e.g., 0.2153 for 21.53%)
     * @throws IllegalStateException if no active CAP parametrization is found
     */
    public BigDecimal getCapFactorAsDecimal() {
        if (cachedCapDecimal == null) {
            throw new IllegalStateException("CAP cache not initialized. Call loadCapFromDatabase() first.");
        }
        return cachedCapDecimal;
    }
    
    /**
     * Retrieves the active CAP factor as a percentage value.
     * Uses cached value if available.
     * 
     * @return CAP as percentage (e.g., 21.53 for 21.53%)
     * @throws IllegalStateException if no active CAP parametrization is found
     */
    public BigDecimal getCapFactorAsPercentage() {
        if (cachedCapPercentage == null) {
            throw new IllegalStateException("CAP cache not initialized. Call loadCapFromDatabase() first.");
        }
        return cachedCapPercentage;
    }
    
    /**
     * Calculates PMVG from PF using the CAP discount.
     * Formula: PMVG = PF - (PF * CAP)
     * Uses cached CAP value for performance.
     * 
     * @param pf Factory price
     * @return Government maximum price (PMVG)
     */
    public BigDecimal calculatePmvg(BigDecimal pf) {
        BigDecimal capDecimal = getCapFactorAsDecimal();
        BigDecimal discount = pf.multiply(capDecimal);
        return pf.subtract(discount);
    }
    
    /**
     * Clears the cache, forcing a reload from database on next access.
     * Useful for testing or when CAP value changes.
     */
    public void clearCache() {
        cachedCapDecimal = null;
        cachedCapPercentage = null;
        log.info("CAP cache cleared");
    }
    
    /**
     * Returns true if cache is initialized.
     */
    public boolean isCacheInitialized() {
        return cachedCapDecimal != null && cachedCapPercentage != null;
    }
    
    private ParametrizacaoCap findActiveParametrizacao() {
        return parametrizacaoCapRepository.findActiveParametrizacao()
                .orElseThrow(() -> new IllegalStateException("Parametrização CAP ativa não encontrada"));
    }
    
    /**
     * Converts decimal coefficient to percentage for display.
     * E.g., 0.2153 -> 21.53
     */
    private BigDecimal convertDecimalToPercentage(BigDecimal decimal) {
        return decimal.multiply(HUNDRED).setScale(2, RoundingMode.HALF_UP);
    }
}
