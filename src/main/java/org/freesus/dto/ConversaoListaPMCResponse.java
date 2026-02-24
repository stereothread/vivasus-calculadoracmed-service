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

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for Lista PMC price conversion endpoint.
 * Returns the original price and all converted prices for valid aliquotas,
 * excluding PMVG prices and with special formatting rules for PF and PMC.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversaoListaPMCResponse {
    
    private PrecoDetalhadoListaPMC precoOriginal;
    private List<PrecoDetalhadoListaPMC> precosConvertidos;
}
