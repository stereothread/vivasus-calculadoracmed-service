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
import java.math.RoundingMode;

import org.freesus.dto.AliquotaDTO;
import org.freesus.dto.AliquotaSimplifiedDTO;
import org.freesus.service.AliquotaCacheService;
import org.springframework.stereotype.Component;

import org.freesus.util.LcctMapper;
import lombok.RequiredArgsConstructor;

/**
 * Strategy for PMC (Preço Máximo ao Consumidor) conversion.
 * Formula: PMC = (PF0 * fatorConversao) / fatorConversao
 * First converts PF0 to PF, then to PMC.
 * 
 * Uses AliquotaCacheService for efficient aliquota lookups instead of direct database queries.
 */
@Component("Máximo ao Consumidor")
@RequiredArgsConstructor
public class PMCConversionStrategy extends AbstractPriceConversionStrategy {
    
    private final PFConversionStrategy pfConversionStrategy;
    private final AliquotaCacheService aliquotaCacheService;
    
    @Override
    public BigDecimal convert(BigDecimal pf0, AliquotaSimplifiedDTO aliquotaDestino) {
        // Retrieve the Fábrica aliquota with the same dsTipoAliquota and dsTipoLcct from cache
        String dsTipoLcctCode = LcctMapper.toCode(aliquotaDestino.getDsTipoLcct());
        
        AliquotaDTO aliquotaFabrica = aliquotaCacheService.findByDescriptions(
            aliquotaDestino.getDsTipoAliquota(),
            aliquotaDestino.getDsTipoLcct(),
            "Fábrica"
        ).orElseThrow(() -> new IllegalArgumentException(
            String.format("Aliquota Fábrica não encontrada para: TipoAliquota=%s, TipoLcct=%s",
                    aliquotaDestino.getDsTipoAliquota(), dsTipoLcctCode)
        ));
        
        // Convert to simplified DTO
        AliquotaSimplifiedDTO aliquotaFabricaSimplified = AliquotaSimplifiedDTO.fromAliquotaDTO(aliquotaFabrica);
        aliquotaFabricaSimplified.setDsTipoLcct(aliquotaDestino.getDsTipoLcct()); // Keep original LCCT label
        
        // First convert PF0 to PF at the same aliquota using Fábrica strategy
        BigDecimal pfConvertido = pfConversionStrategy.convert(pf0, aliquotaFabricaSimplified);
        
        // Then convert PF to PMC using the PMC aliquota factor
        BigDecimal fatorConversaoPMC = aliquotaDestino.getVlAliquota();
        BigDecimal pmcConvertido = pfConvertido
            .setScale(2, RoundingMode.HALF_UP)
            .divide(fatorConversaoPMC, 2, RoundingMode.HALF_UP);
        
        return new BigDecimal(getTwoDigits(pmcConvertido.setScale(2, RoundingMode.HALF_UP)));
    }
}
