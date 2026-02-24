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
import org.freesus.repository.AliquotaRepository;
import org.freesus.service.CapService;
import org.springframework.stereotype.Component;

import org.freesus.util.LcctMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Strategy for PMVG (Preço Máximo de Venda ao Governo) conversion.
 * Formula: PMVG = PF - (PF * PCAP)
 * 
 * Uses the same aliquota as "Fábrica" since "Máximo ao Governo" doesn't exist in TD_TIPO_PRECO.
 * First converts PF0 to PF at the Fábrica aliquota, then applies CAP discount.
 * 
 * PCAP is retrieved from TD_PARAMETRIZACAO_CAP via CapService.
 */
@Slf4j
@Component("Máximo ao Governo")
@RequiredArgsConstructor
public class PMVGConversionStrategy extends AbstractPriceConversionStrategy {
    
    private final PFConversionStrategy pfConversionStrategy;
    private final AliquotaRepository aliquotaRepository;
    private final CapService capService;
    
    @Override
    public BigDecimal convert(BigDecimal pf0, AliquotaSimplifiedDTO aliquotaDestino) {
        AliquotaDTO aliquotaFabrica = findFabricaAliquota(aliquotaDestino);
        BigDecimal pfConvertido = calculatePfConvertido(pf0, aliquotaDestino, aliquotaFabrica);
        
        return calculatePmvg(pfConvertido);
    }
    
    private AliquotaDTO findFabricaAliquota(AliquotaSimplifiedDTO aliquotaDestino) {
        String dsTipoLcctCode = LcctMapper.toCode(aliquotaDestino.getDsTipoLcct());
        
        return aliquotaRepository.findByDescriptions(
            aliquotaDestino.getDsTipoAliquota(),
            aliquotaDestino.getDsTipoLcct(),
            "Fábrica"
        ).orElseThrow(() -> new IllegalArgumentException(
            String.format("Aliquota Fábrica não encontrada para: TipoAliquota=%s, TipoLcct=%s",
                    aliquotaDestino.getDsTipoAliquota(), dsTipoLcctCode)
        ));
    }
    
    private BigDecimal calculatePfConvertido(BigDecimal pf0, AliquotaSimplifiedDTO aliquotaDestino, AliquotaDTO aliquotaFabrica) {
        AliquotaSimplifiedDTO aliquotaFabricaSimplified = AliquotaSimplifiedDTO.fromAliquotaDTO(aliquotaFabrica);
        aliquotaFabricaSimplified.setDsTipoLcct(aliquotaDestino.getDsTipoLcct());
        
        return pfConversionStrategy.convert(pf0, aliquotaFabricaSimplified);
    }
    
    private BigDecimal calculatePmvg(BigDecimal pfConvertido) {
        BigDecimal pmvgConvertido = capService.calculatePmvg(pfConvertido);
        
        log.debug("PMVG: PF={} -> PMVG={}", pfConvertido, pmvgConvertido);
        return new BigDecimal(getTwoDigits(pmvgConvertido.setScale(2, RoundingMode.HALF_UP)));
    }
}
