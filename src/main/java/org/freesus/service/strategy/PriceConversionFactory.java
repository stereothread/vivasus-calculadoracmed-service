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
package org.freesus.service.strategy;

import java.util.Map;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Factory for creating price conversion strategies.
 * Uses Spring's dependency injection to automatically register all strategies.
 */
@Component
@RequiredArgsConstructor
public class PriceConversionFactory {
    
    private final Map<String, PriceConversionStrategy> strategies;
    
    /**
     * Get the appropriate conversion strategy for the given price type.
     * 
     * @param tipoPreco Price type description from database (e.g., "Fábrica", "Máximo ao Consumidor")
     * @return Conversion strategy
     * @throws IllegalArgumentException if price type is not supported
     */
    public PriceConversionStrategy getStrategy(String tipoPreco) {
        PriceConversionStrategy strategy = strategies.get(tipoPreco);
        
        if (strategy == null) {
            throw new IllegalArgumentException("Tipo de preço não suportado: " + tipoPreco);
        }
        
        return strategy;
    }
}
