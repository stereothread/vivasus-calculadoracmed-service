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
import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entity representing tax rates (aliquotas) for medication price calculations.
 * Mapped to CALCP.TB_ALIQUOTA table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "TB_ALIQUOTA", schema = "CALCP")
public class Aliquota implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "CO_SEQ_ALIQUOTA")
    private Long coSeqAliquota;

    @Column(name = "CO_TIPO_LCCT", insertable = false, updatable = false)
    private Long coTipoLcct;

    @Column(name = "CO_TIPO_ALIQUOTA", insertable = false, updatable = false)
    private Long coTipoAliquota;

    @Column(name = "VL_ALIQUOTA")
    private BigDecimal vlAliquota;

    @Column(name = "DT_INICIO_VIGENCIA")
    private LocalDateTime dtInicioVigencia;

    @Column(name = "DT_FIM_VIGENCIA")
    private LocalDateTime dtFimVigencia;

    @Column(name = "CO_TIPO_PRECO", insertable = false, updatable = false)
    private Long coTipoPreco;

    @Column(name = "CD_ALIQUOTA")
    private String cdAliquota;

    @Column(name = "DS_ALIQUOTA")
    private String dsAliquota;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CO_TIPO_ALIQUOTA", referencedColumnName = "CO_SEQ_TIPO_ALIQUOTA")
    private TipoAliquota tipoAliquota;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CO_TIPO_LCCT", referencedColumnName = "CO_SEQ_TIPO_LCCT")
    private TipoLcct tipoLcct;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CO_TIPO_PRECO", referencedColumnName = "CO_TIPO_PRECO")
    private TipoPreco tipoPreco;
}
