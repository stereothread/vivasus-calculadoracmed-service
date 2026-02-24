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
package org.freesus.repository;

import java.util.List;
import java.util.Optional;

import org.freesus.dto.AliquotaDTO;
import org.freesus.entity.Aliquota;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Repository for Aliquota entity.
 */
@Repository
public interface AliquotaRepository extends JpaRepository<Aliquota, Long> {

    /**
     * Find an aliquota by LCCT type description and aliquota type description.
     * Returns the most recent valid aliquota based on DT_INICIO_VIGENCIA.
     * 
     * @param dsTipoLcct LCCT type description
     * @param dsTipoAliquota Aliquota type description
     * @return Optional containing the matching aliquota
     */
    @Query("SELECT a FROM Aliquota a " +
           "JOIN TipoLcct tl ON a.coTipoLcct = tl.coSeqTipoLcct " +
           "JOIN TipoAliquota ta ON a.coTipoAliquota = ta.coSeqTipoAliquota " +
           "WHERE tl.dsTipoLcct = :dsTipoLcct " +
           "AND ta.dsTipoAliquota = :dsTipoAliquota " +
           "AND (a.dtFimVigencia IS NULL OR a.dtFimVigencia > CURRENT_TIMESTAMP) " +
           "ORDER BY a.dtInicioVigencia DESC")
    Optional<Aliquota> findByTipoLcctAndTipoAliquota(
        @Param("dsTipoLcct") String dsTipoLcct,
        @Param("dsTipoAliquota") String dsTipoAliquota
    );

    /**
     * Find all aliquotas with their domain descriptions.
     * Returns only the description fields from related domain tables.
     * Filters only active aliquotas where DT_FIM_VIGENCIA is null.
     * 
     * @return List of AliquotaDTO with descriptions
     */
    @Query("SELECT new org.freesus.dto.AliquotaDTO(" +
           "ta.dsTipoAliquota, " +
           "tl.dsTipoLcct, " +
           "tp.dsTipoPreco, " +
           "a.vlAliquota, " +
           "a.dtInicioVigencia, " +
           "a.dtFimVigencia) " +
           "FROM Aliquota a " +
           "INNER JOIN TipoAliquota ta ON ta.coSeqTipoAliquota = a.coTipoAliquota " +
           "INNER JOIN TipoLcct tl ON tl.coSeqTipoLcct = a.coTipoLcct " +
           "INNER JOIN TipoPreco tp ON tp.coTipoPreco = a.coTipoPreco " +
           "WHERE a.dtFimVigencia IS NULL " +
           "ORDER BY ta.dsTipoAliquota ASC, a.dtInicioVigencia DESC")
    List<AliquotaDTO> findAllWithDescriptions();

    /**
     * Find all aliquotas with a specific LCCT type.
     * Returns only active aliquotas where DT_FIM_VIGENCIA is null.
     * 
     * @param dsTipoLcct LCCT type description (database code: I, II, III, N, NA)
     * @return List of AliquotaDTO with descriptions for the specified LCCT type
     */
    @Query("SELECT new org.freesus.dto.AliquotaDTO(" +
           "ta.dsTipoAliquota, " +
           "tl.dsTipoLcct, " +
           "tp.dsTipoPreco, " +
           "a.vlAliquota, " +
           "a.dtInicioVigencia, " +
           "a.dtFimVigencia) " +
           "FROM Aliquota a " +
           "INNER JOIN TipoAliquota ta ON ta.coSeqTipoAliquota = a.coTipoAliquota " +
           "INNER JOIN TipoLcct tl ON tl.coSeqTipoLcct = a.coTipoLcct " +
           "INNER JOIN TipoPreco tp ON tp.coTipoPreco = a.coTipoPreco " +
           "WHERE tl.dsTipoLcct = :dsTipoLcct " +
           "AND a.dtFimVigencia IS NULL " +
           "ORDER BY ta.dsTipoAliquota DESC")
    List<AliquotaDTO> findByLcctType(@Param("dsTipoLcct") String dsTipoLcct);

    /**
     * Find an aliquota by complete type descriptions matching AliquotaSimplifiedDTO structure.
     * If multiple aliquotas match, returns the most recent one by DT_INICIO_VIGENCIA.
     * 
     * @param dsTipoAliquota Aliquota type description
     * @param dsTipoLcct LCCT type description (database code: I, II, III, N, NA)
     * @param dsTipoPreco Price type description
     * @return Optional containing the matching AliquotaDTO
     */
    @Query(value = "SELECT new org.freesus.dto.AliquotaDTO(" +
           "ta.dsTipoAliquota, " +
           "tl.dsTipoLcct, " +
           "tp.dsTipoPreco, " +
           "a.vlAliquota, " +
           "a.dtInicioVigencia, " +
           "a.dtFimVigencia) " +
           "FROM Aliquota a " +
           "INNER JOIN TipoAliquota ta ON ta.coSeqTipoAliquota = a.coTipoAliquota " +
           "INNER JOIN TipoLcct tl ON tl.coSeqTipoLcct = a.coTipoLcct " +
           "INNER JOIN TipoPreco tp ON tp.coTipoPreco = a.coTipoPreco " +
           "WHERE UPPER(ta.dsTipoAliquota) = UPPER(:dsTipoAliquota) " +
           "AND UPPER(tl.dsTipoLcct) = UPPER(:dsTipoLcct) " +
           "AND UPPER(tp.dsTipoPreco) = UPPER(:dsTipoPreco) " +
           "AND a.dtFimVigencia IS NULL " +
           "ORDER BY a.dtInicioVigencia DESC")
    List<AliquotaDTO> findByDescriptionsInternal(
        @Param("dsTipoAliquota") String dsTipoAliquota,
        @Param("dsTipoLcct") String dsTipoLcct,
        @Param("dsTipoPreco") String dsTipoPreco
    );
    
    /**
     * Find an aliquota by complete type descriptions.
     * Handles duplicates by returning the most recent one.
     */
    default Optional<AliquotaDTO> findByDescriptions(String dsTipoAliquota, String dsTipoLcct, String dsTipoPreco) {
        List<AliquotaDTO> results = findByDescriptionsInternal(dsTipoAliquota, dsTipoLcct, dsTipoPreco);
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    /**
     * Find all active aliquotas (where DT_FIM_VIGENCIA is null).
     * Returns the raw entity objects with only essential fields to avoid lazy loading issues.
     * 
     * @return List of active Aliquota entities
     */
    @Query("SELECT a FROM Aliquota a " +
           "WHERE a.dtFimVigencia IS NULL " +
           "ORDER BY a.coSeqAliquota ASC")
    List<Aliquota> findAllActive();
}
