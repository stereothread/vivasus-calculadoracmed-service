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

import org.freesus.dto.AliquotaSimplifiedDTO;
import org.springframework.stereotype.Component;

/**
 * Strategy for PF (Preço de Fábrica) conversion.
 * Formula: PF = PF0 * fatorConversao
 */
@Component("Fábrica")
public class PFConversionStrategy extends AbstractPriceConversionStrategy {
    
    @Override
    public BigDecimal convert(BigDecimal pf0, AliquotaSimplifiedDTO aliquotaDestino) {
        BigDecimal fatorConversao = aliquotaDestino.getVlAliquota();
        BigDecimal pfConvertido = pf0.multiply(fatorConversao);
        return new BigDecimal(getTwoDigits(pfConvertido.setScale(2, RoundingMode.HALF_UP)));
    }
}
