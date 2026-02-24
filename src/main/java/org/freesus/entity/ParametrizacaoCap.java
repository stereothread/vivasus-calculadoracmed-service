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
package org.freesus.entity;

import java.io.Serializable;
import java.math.BigDecimal;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entity for TD_PARAMETRIZACAO_CAP table.
 * Contains CAP (Coeficiente de Adequação de Preço) parameters.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "TD_PARAMETRIZACAO_CAP", schema = "CALCP")
public class ParametrizacaoCap implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "CO_SEQ_CAP")
    private Long coSeqParametrizacaoCap;

    @Column(name = "NU_COEFICIENTE_CAP", precision = 5, scale = 4)
    private BigDecimal pcCap;

    @Column(name = "ST_REGISTRO_ATIVO")
    private String stRegistroAtivo;
}
