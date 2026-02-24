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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.freesus.dto.AliquotaDTO;
import org.freesus.repository.AliquotaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service responsible for caching aliquota data to avoid repeated database queries.
 * 
 * This service loads all active aliquotas from the database once and provides
 * fast in-memory lookups for price conversion calculations.
 * 
 * Cache key format: "dsTipoAliquota|dsTipoLcct|dsTipoPreco"
 * Example: "12%|I|Fábrica"
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AliquotaCacheService {

    private final AliquotaRepository aliquotaRepository;

    // Thread-safe cache for aliquotas
    private final Map<String, AliquotaDTO> aliquotaCache = new ConcurrentHashMap<>();
    
    // Flag to track if cache has been initialized
    private volatile boolean cacheInitialized = false;

    /**
     * Initializes the cache by loading all active aliquotas from the database.
     * This should be called once before processing a batch of price conversions.
     * 
     * Thread-safe: multiple threads can safely call this method.
     */
    @Transactional(readOnly = true)
    public synchronized void initializeCache() {
        if (cacheInitialized) {
            log.debug("Aliquota cache already initialized with {} entries", aliquotaCache.size());
            return;
        }

        log.info("Initializing aliquota cache from database...");
        
        List<AliquotaDTO> allAliquotas = aliquotaRepository.findAllWithDescriptions();
        
        log.info("DEBUG: Retrieved {} total aliquotas from database", allAliquotas.size());
        
        aliquotaCache.clear();
        
        int count = 0;
        int duplicateSkipped = 0;
        for (AliquotaDTO aliquota : allAliquotas) {
            String key = buildCacheKey(
                aliquota.getDsTipoAliquota(),
                aliquota.getDsTipoLcct(),
                aliquota.getDsTipoPreco()
            );
            
            // Only add if key doesn't exist yet (first one wins - which is the most recent due to ORDER BY dtInicioVigencia DESC)
            if (!aliquotaCache.containsKey(key)) {
                aliquotaCache.put(key, aliquota);
                
                // Log first 30 entries to see what's in the cache
                if (count < 30) {
                    log.info("Cache entry {}: key='{}' value={}", count + 1, key, aliquota.getVlAliquota());
                }
                count++;
            } else {
                duplicateSkipped++;
            }
        }
        
        cacheInitialized = true;
        log.info("Aliquota cache initialized with {} entries ({} duplicates skipped)", aliquotaCache.size(), duplicateSkipped);
        
        // Log distinct LCCT types in cache
        Map<String, Integer> lcctCounts = new HashMap<>();
        aliquotaCache.values().forEach(a -> 
            lcctCounts.merge(a.getDsTipoLcct(), 1, Integer::sum)
        );
        log.info("LCCT types in cache: {}", lcctCounts);
    }

    /**
     * Ensures the cache is initialized, loading data if needed.
     * This is a convenience method that initializes the cache if not already done.
     */
    public void ensureCacheInitialized() {
        if (!cacheInitialized) {
            initializeCache();
        }
    }

    /**
     * Clears the cache and marks it as uninitialized.
     * Call this method if you need to refresh the cache with fresh data.
     */
    public synchronized void clearCache() {
        aliquotaCache.clear();
        cacheInitialized = false;
        log.info("Aliquota cache cleared");
    }

    /**
     * Retrieves an aliquota from cache by its description fields.
     * 
     * @param dsTipoAliquota Aliquota type description (e.g., "12%", "17%")
     * @param dsTipoLcct LCCT type description (e.g., "I", "II", "III", "N", "NA")
     * @param dsTipoPreco Price type description (e.g., "Fábrica", "Máximo ao Consumidor")
     * @return Optional containing the matching AliquotaDTO, or empty if not found
     */
    public Optional<AliquotaDTO> findByDescriptions(String dsTipoAliquota, String dsTipoLcct, String dsTipoPreco) {
        ensureCacheInitialized();
        String key = buildCacheKey(dsTipoAliquota, dsTipoLcct, dsTipoPreco);
        AliquotaDTO result = aliquotaCache.get(key);

        if (result != null) {
            log.debug("Cache HIT for: TipoAliquota='{}', TipoLcct='{}', TipoPreco='{}' -> vlAliquota={}",
                    dsTipoAliquota, dsTipoLcct, dsTipoPreco, result.getVlAliquota());
            return Optional.of(result);
        }

        log.warn("Cache MISS for key='{}'. Requested: TipoAliquota='{}', TipoLcct='{}', TipoPreco='{}'. Trying fallbacks...",
                key, dsTipoAliquota, dsTipoLcct, dsTipoPreco);

        // Fallbacks to handle slight differences in aliquota naming between DB and code.
        try {
            // If requested aliquota ends with " Alc", try without the suffix
            if (dsTipoAliquota != null && dsTipoAliquota.endsWith(" Alc")) {
                String baseAliquota = dsTipoAliquota.substring(0, dsTipoAliquota.length() - " Alc".length());
                String altKey = buildCacheKey(baseAliquota, dsTipoLcct, dsTipoPreco);
                AliquotaDTO alt = aliquotaCache.get(altKey);
                if (alt != null) {
                    log.warn("Fallback 1: Aliquota '{}' not found; using '{}' for LCCT='{}' and tipoPreco='{}'. vlAliquota={}",
                            dsTipoAliquota, baseAliquota, dsTipoLcct, dsTipoPreco, alt.getVlAliquota());
                    return Optional.of(alt);
                }
            }

            // If requested aliquota does not contain " Alc", try with " Alc" suffix
            if (dsTipoAliquota != null && !dsTipoAliquota.endsWith(" Alc")) {
                String alcAliquota = dsTipoAliquota + " Alc";
                String altKey2 = buildCacheKey(alcAliquota, dsTipoLcct, dsTipoPreco);
                AliquotaDTO alt2 = aliquotaCache.get(altKey2);
                if (alt2 != null) {
                    log.warn("Fallback 2: Aliquota '{}' not found; using '{}' for LCCT='{}' and tipoPreco='{}'. vlAliquota={}",
                            dsTipoAliquota, alcAliquota, dsTipoLcct, dsTipoPreco, alt2.getVlAliquota());
                    return Optional.of(alt2);
                }
            }
        } catch (Exception e) {
            log.debug("Error during aliquota fallback lookup: {}", e.getMessage());
        }

        log.error("ALIQUOTA NOT FOUND - All lookups failed for: TipoAliquota='{}', TipoLcct='{}', TipoPreco='{}'. Cache has {} entries.",
                dsTipoAliquota, dsTipoLcct, dsTipoPreco, aliquotaCache.size());

        return Optional.empty();
    }

    /**
     * Checks if the cache is initialized.
     */
    public boolean isCacheInitialized() {
        return cacheInitialized;
    }

    /**
     * Returns the current size of the cache.
     */
    public int getCacheSize() {
        return aliquotaCache.size();
    }

    /**
     * Builds a cache key from the three description fields.
     */
    private String buildCacheKey(String dsTipoAliquota, String dsTipoLcct, String dsTipoPreco) {
        return String.format("%s|%s|%s", 
            dsTipoAliquota != null ? dsTipoAliquota : "",
            dsTipoLcct != null ? dsTipoLcct : "",
            dsTipoPreco != null ? dsTipoPreco : ""
        );
    }

    /**
     * Returns all cached aliquotas as an unmodifiable map.
     * Useful for debugging and testing.
     */
    public Map<String, AliquotaDTO> getAllCached() {
        ensureCacheInitialized();
        return new HashMap<>(aliquotaCache);
    }
}
