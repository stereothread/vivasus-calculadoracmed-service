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
package org.freesus.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import javax.transaction.Transactional;

import org.freesus.dto.AliquotaDTO;
import org.freesus.dto.AliquotaSimplifiedDTO;
import org.freesus.entity.Aliquota;
import org.freesus.repository.AliquotaRepository;
import org.springframework.stereotype.Service;

import org.freesus.util.LcctMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Serviço para consulta de listas e preços.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConsultarListaService {

    private final AliquotaRepository aliquotaRepository;

    /**
     * Calcula o Preço Fábrica (PF) na alíquota especificada.
     * Busca as alíquotas no banco de dados usando os descritivos de tipo.
     * 
     * @param lcct Descrição do tipo LCCT (ex: "LCCT", "NÃO LCCT")
     * @param preco Valor do preço a ser calculado
     * @param aliquotaOrigem Descrição do tipo da alíquota de origem (ex: "0%", "18%")
     * @param aliquotaDestino Descrição do tipo da alíquota de destino (ex: "0%", "18%", "20%")
     * @return Preço calculado na alíquota de destino
     */
    @Transactional
    public BigDecimal calcularPFNaAliquota(String lcct, BigDecimal preco, String aliquotaOrigem, String aliquotaDestino) {
        log.info("Calculando PF na alíquota - LCCT: {}, Preço: {}, Alíquota Origem: {}, Alíquota Destino: {}",
                lcct, preco, aliquotaOrigem, aliquotaDestino);
        
        // Validar valores não nulos
        if (preco == null || aliquotaOrigem == null || aliquotaDestino == null || lcct == null) {
            throw new IllegalArgumentException("Preço, LCCT e descrições de alíquotas não podem ser nulos");
        }
        
        // Buscar alíquota de origem no banco
        Aliquota aliqOrigem = aliquotaRepository.findByTipoLcctAndTipoAliquota(lcct, aliquotaOrigem)
                .orElseThrow(() -> new IllegalArgumentException(
                        String.format("Alíquota de origem não encontrada para LCCT '%s' e tipo '%s'", lcct, aliquotaOrigem)));
        
        // Buscar alíquota de destino no banco
        Aliquota aliqDestino = aliquotaRepository.findByTipoLcctAndTipoAliquota(lcct, aliquotaDestino)
                .orElseThrow(() -> new IllegalArgumentException(
                        String.format("Alíquota de destino não encontrada para LCCT '%s' e tipo '%s'", lcct, aliquotaDestino)));
        
        BigDecimal vlAliquotaOrigem = aliqOrigem.getVlAliquota();
        BigDecimal vlAliquotaDestino = aliqDestino.getVlAliquota();
        
        log.info("Valores de alíquota recuperados - Origem: {}%, Destino: {}%", vlAliquotaOrigem, vlAliquotaDestino);
        
        // Se a alíquota de origem for zero, aplicar a alíquota de destino diretamente
        if (vlAliquotaOrigem.compareTo(BigDecimal.ZERO) == 0) {
            // Preço com 0% -> Aplicar alíquota de destino
            // PF_destino = PF_origem * (1 + aliquota_destino/100)
            BigDecimal fatorDestino = BigDecimal.ONE.add(vlAliquotaDestino.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
            BigDecimal precoCalculado = preco.multiply(fatorDestino).setScale(2, RoundingMode.HALF_UP);
            
            log.info("Preço calculado de 0% para {}%: {} -> {}", vlAliquotaDestino, preco, precoCalculado);
            return precoCalculado;
        }
        
        // Conversão entre alíquotas não-zero
        // Primeiro remove a alíquota de origem, depois aplica a de destino
        BigDecimal fatorOrigem = BigDecimal.ONE.add(vlAliquotaOrigem.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        BigDecimal precoBase = preco.divide(fatorOrigem, 4, RoundingMode.HALF_UP);
        
        BigDecimal fatorDestino = BigDecimal.ONE.add(vlAliquotaDestino.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        BigDecimal precoCalculado = precoBase.multiply(fatorDestino).setScale(2, RoundingMode.HALF_UP);
        
        log.info("Preço calculado de {}% para {}%: {} -> {}", vlAliquotaOrigem, vlAliquotaDestino, preco, precoCalculado);
        return precoCalculado;
    }

    /**
     * Obtém a lista de todos os fatores de conversão disponíveis (Alíquotas).
     * 
     * @return Lista de alíquotas cadastradas
     */
    @Transactional
    public List<Aliquota> getFatoresConversao() {
        log.info("Consultando todos os fatores de conversão (alíquotas)");
        return aliquotaRepository.findAllActive();
    }

    /**
     * Obtém todas as alíquotas cadastradas no banco de dados.
     * Retorna apenas as descrições dos tipos e valores das alíquotas.
     * 
     * @return Lista de todas as alíquotas com descrições dos tipos
     */
    @Transactional
    public List<AliquotaDTO> getAllAliquotas() {
        log.info("Consultando todas as alíquotas do banco de dados");
        return aliquotaRepository.findAllWithDescriptions();
    }

    /**
     * Obtém todas as alíquotas cadastradas no banco de dados em formato simplificado.
     * Retorna apenas os três campos de descrição (dsTipoAliquota, dsTipoLcct, dsTipoPreco).
     * Maps dsTipoLcct codes (I, II, III, N, NA) to descriptive labels (Positiva, Negativa, Neutra).
     * Additionally includes "Máximo ao Governo" entries derived from "Máximo ao Consumidor" entries.
     * Filters out duplicate aliquotas, keeping only the most recent active entry (dtFimVigencia = null).
     * 
     * @return Lista de todas as alíquotas simplificadas, incluindo "Máximo ao Governo"
     */
    @Transactional
    public List<AliquotaSimplifiedDTO> getAllAliquotasSimplified() {
        log.info("Consultando todas as alíquotas do banco de dados (formato simplificado)");
        
        List<AliquotaDTO> aliquotas = aliquotaRepository.findAllWithDescriptions();
        
        log.info("Retrieved {} aliquotas from database", aliquotas.size());
        
        // Deduplicate aliquotas keeping the most recent one (first in the list due to ORDER BY dtInicioVigencia DESC)
        java.util.Map<String, AliquotaSimplifiedDTO> deduplicatedMap = new java.util.LinkedHashMap<>();
        
        List<AliquotaSimplifiedDTO> result = aliquotas.stream()
            .map(aliquota -> {
                AliquotaSimplifiedDTO simplified = AliquotaSimplifiedDTO.fromAliquotaDTO(aliquota);
                // Map LCCT code to descriptive label
                String mappedLcct = LcctMapper.toLabel(simplified.getDsTipoLcct());
                simplified.setDsTipoLcct(mappedLcct);
                log.debug("Mapped LCCT: {} -> {}", aliquota.getDsTipoLcct(), mappedLcct);
                return simplified;
            })
            .toList();
        
        // Build deduplication key: dsTipoAliquota|dsTipoLcct|dsTipoPreco
        for (AliquotaSimplifiedDTO aliquota : result) {
            String key = String.format("%s|%s|%s",
                aliquota.getDsTipoAliquota(), 
                aliquota.getDsTipoLcct(), 
                aliquota.getDsTipoPreco());
            
            if (!deduplicatedMap.containsKey(key)) {
                deduplicatedMap.put(key, aliquota);
                log.debug("Added aliquota to result: {}", key);
            } else {
                log.debug("Skipped duplicate aliquota: {}", key);
            }
        }
        
        List<AliquotaSimplifiedDTO> deduplicatedResult = new java.util.ArrayList<>(deduplicatedMap.values());
        log.info("After deduplication: {} aliquotas", deduplicatedResult.size());
        
        // Add "Máximo ao Governo" entries based on "Máximo ao Consumidor" entries
        List<AliquotaSimplifiedDTO> pmvgEntries = deduplicatedResult.stream()
            .filter(a -> "Máximo ao Consumidor".equals(a.getDsTipoPreco()))
            .map(a -> AliquotaSimplifiedDTO.builder()
                .dsTipoAliquota(a.getDsTipoAliquota())
                .dsTipoLcct(a.getDsTipoLcct())
                .dsTipoPreco("Máximo ao Governo")
                .vlAliquota(a.getVlAliquota())
                .build())
            .toList();
        
        deduplicatedResult.addAll(pmvgEntries);
        log.info("Added {} 'Máximo ao Governo' entries. Final result: {} aliquotas", pmvgEntries.size(), deduplicatedResult.size());
        
        return deduplicatedResult;
    }
}
