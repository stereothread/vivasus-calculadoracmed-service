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
package org.freesus.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for Aliquota with domain descriptions instead of codes.
 * Contains full details retrieved from database.
 * 
 * IMPORTANT: vlAliquota values are maintained with 6-digit precision
 * to ensure accurate price calculations and consistency with database storage.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AliquotaDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final int ALIQUOTA_PRECISION = 6;

    private String dsTipoAliquota;
    private String dsTipoLcct;
    private String dsTipoPreco;
    
    @JsonProperty("vlAliquota")
    private BigDecimal vlAliquota;
    
    private LocalDateTime dtInicioVigencia;
    private LocalDateTime dtFimVigencia;

    /**
     * Custom setter to ensure vlAliquota always maintains 6-digit precision.
     * Any value set through this DTO will be automatically normalized.
     * 
     * @param vlAliquota The value to set
     */
    public void setVlAliquota(BigDecimal vlAliquota) {
        this.vlAliquota = normalizeAliquotaPrecision(vlAliquota);
    }

    /**
     * Normalizes aliquota values to ensure 6-digit decimal precision.
     * 
     * The database stores decimal values with less precision (e.g., 1.25 instead of 1.250000).
     * This ensures values are padded with zeros to maintain expected 6-digit precision
     * for accurate calculations.
     * 
     * @param value The BigDecimal value from the database
     * @return The value with exactly 6 decimal places
     */
    public static BigDecimal normalizeAliquotaPrecision(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(ALIQUOTA_PRECISION, RoundingMode.HALF_UP);
        }
        return value.setScale(ALIQUOTA_PRECISION, RoundingMode.HALF_UP);
    }
}
