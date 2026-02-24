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

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Simplified DTO for Aliquota API responses.
 * Contains the essential description fields and aliquota value.
 * 
 * IMPORTANT: vlAliquota values are stored with 6-digit precision.
 * The database stores values like 1.25 as 1.250000 internally.
 * When retrieved, this DTO ensures the value maintains 6-decimal precision
 * for accurate price calculations.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AliquotaSimplifiedDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final int ALIQUOTA_PRECISION = 6;

    private String dsTipoAliquota;
    private String dsTipoLcct;
    private String dsTipoPreco;
    
    @JsonProperty("vlAliquota")
    private BigDecimal vlAliquota;

    /**
     * Creates a simplified DTO from a full AliquotaDTO.
     * Normalizes vlAliquota to 6-digit precision.
     * 
     * @param aliquotaDTO Full aliquota DTO with all fields
     * @return Simplified DTO with description fields and aliquota value
     */
    public static AliquotaSimplifiedDTO fromAliquotaDTO(AliquotaDTO aliquotaDTO) {
        BigDecimal normalizedValue = normalizeAliquotaPrecision(aliquotaDTO.getVlAliquota());
        return AliquotaSimplifiedDTO.builder()
            .dsTipoAliquota(aliquotaDTO.getDsTipoAliquota())
            .dsTipoLcct(aliquotaDTO.getDsTipoLcct())
            .dsTipoPreco(aliquotaDTO.getDsTipoPreco())
            .vlAliquota(normalizedValue)
            .build();
    }

    /**
     * Converts to full AliquotaDTO (without date fields).
     * Maintains the 6-digit precision of vlAliquota.
     * 
     * @return Full AliquotaDTO with description and value fields populated
     */
    public AliquotaDTO toAliquotaDTO() {
        return AliquotaDTO.builder()
            .dsTipoAliquota(this.dsTipoAliquota)
            .dsTipoLcct(this.dsTipoLcct)
            .dsTipoPreco(this.dsTipoPreco)
            .vlAliquota(this.vlAliquota)
            .build();
    }

    /**
     * Normalizes aliquota values to ensure 6-digit decimal precision.
     * 
     * The database stores decimal values with less precision (e.g., 1.25 instead of 1.250000).
     * This method ensures that when values are retrieved, they are padded with zeros
     * to maintain the expected 6-digit precision for accurate calculations.
     * 
     * Example:
     *   - Input: 1.25 → Output: 1.250000
     *   - Input: 0.073 → Output: 0.073000
     *   - Input: 18 → Output: 18.000000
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

    /**
     * Custom setter to ensure vlAliquota always maintains 6-digit precision.
     * Any value set through this DTO will be automatically normalized.
     * 
     * @param vlAliquota The value to set
     */
    public void setVlAliquota(BigDecimal vlAliquota) {
        this.vlAliquota = normalizeAliquotaPrecision(vlAliquota);
    }
}
