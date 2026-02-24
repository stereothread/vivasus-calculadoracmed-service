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

import java.math.BigDecimal;

import org.freesus.dto.AliquotaSimplifiedDTO;

/**
 * Strategy interface for price conversion.
 * Defines the contract for different price type conversions (PF, PMC, PMVG).
 */
public interface PriceConversionStrategy {
    
    /**
     * Convert PF0 (factory price with 0% tax) to the target price type.
     * 
     * @param pf0 Factory price with 0% tax
     * @param aliquotaDestino Target aliquota with all information (tipo, aliquota, lcct, fatorConversao)
     * @return Converted price
     */
    BigDecimal convert(BigDecimal pf0, AliquotaSimplifiedDTO aliquotaDestino);
}
