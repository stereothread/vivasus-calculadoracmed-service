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

import java.util.Optional;

import org.freesus.entity.ParametrizacaoCap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

/**
 * Repository for ParametrizacaoCap entity.
 */
@Repository
public interface ParametrizacaoCapRepository extends JpaRepository<ParametrizacaoCap, Long> {

    /**
     * Find the active CAP parametrization record.
     * 
     * @return Optional with the active CAP parametrization
     */
    @Query("SELECT p FROM ParametrizacaoCap p WHERE p.stRegistroAtivo = 'S'")
    Optional<ParametrizacaoCap> findActiveParametrizacao();
}
