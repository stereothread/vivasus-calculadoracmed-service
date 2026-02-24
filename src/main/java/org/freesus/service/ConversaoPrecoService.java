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
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.freesus.dto.AliquotaDTO;
import org.freesus.dto.AliquotaSimplifiedDTO;
import org.freesus.dto.ConversaoCompletaResponse;
import org.freesus.dto.ConversaoListaPMCResponse;
import org.freesus.dto.PrecoDetalhado;
import org.freesus.dto.PrecoDetalhadoListaPMC;
import org.freesus.repository.AliquotaRepository;
import org.freesus.service.strategy.PriceConversionFactory;
import org.freesus.util.LcctMapper;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service for price conversion operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConversaoPrecoService {

    private final AliquotaRepository aliquotaRepository;
    private final PriceConversionFactory priceConversionFactory;

    /**
     * Converts a price (PF0) to all valid aliquotas available in the database.
     * Returns the original price and all converted prices (PF, PMC, PMVG) for each aliquota.
     * 
     * @param precoPF0 Original factory price with 0% tax
     * @param dsTipoLcct LCCT type description (e.g., "Positiva", "Negativa", "Neutra")
     * @return Response containing original price and all converted prices
     */
    public ConversaoCompletaResponse converterParaTodasAliquotas(
            BigDecimal precoPF0, 
            String dsTipoLcct) {
        
        log.info("Starting complete conversion for PF0={} with LCCT: {}", precoPF0, dsTipoLcct);
        
        // Map LCCT label to database code if necessary
        String dsTipoLcctCode = LcctMapper.toCode(dsTipoLcct);
        
        // Get all valid aliquotas with the same LCCT type from database (where dtFimVigencia is null)
        List<AliquotaDTO> aliquotasValidas = aliquotaRepository.findByLcctType(dsTipoLcct);
        log.info("Found {} valid aliquotas with LCCT type '{}' in database", aliquotasValidas.size(), dsTipoLcctCode);
        
        // Create PrecoDetalhado for original price
        String lcctLabel = LcctMapper.toLabel(dsTipoLcctCode);
        PrecoDetalhado precoOriginal = createPrecoOriginal(precoPF0, lcctLabel);
        
        // Convert to all valid aliquotas
        List<PrecoDetalhado> precosConvertidos = new ArrayList<>();
        
        for (AliquotaDTO aliquota : aliquotasValidas) {
            try {
                // Convert LCCT code to label for response
                String lcctLabelConverted = LcctMapper.toLabel(aliquota.getDsTipoLcct());
                
                // Create simplified DTO for conversion
                AliquotaSimplifiedDTO aliquotaSimplified = AliquotaSimplifiedDTO.builder()
                    .dsTipoAliquota(aliquota.getDsTipoAliquota())
                    .dsTipoLcct(aliquota.getDsTipoLcct())
                    .dsTipoPreco(aliquota.getDsTipoPreco())
                    .vlAliquota(aliquota.getVlAliquota())
                    .build();
                
                // Get conversion strategy and convert
                BigDecimal precoConvertido = priceConversionFactory
                    .getStrategy(aliquota.getDsTipoPreco())
                    .convert(precoPF0, aliquotaSimplified);
                
                // Create PrecoDetalhado for converted price
                PrecoDetalhado precoDetalhadoConvertido = new PrecoDetalhado(
                    precoConvertido,
                    aliquota.getDsTipoPreco(),
                    aliquota.getDsTipoAliquota(),
                    lcctLabelConverted
                );
                
                precosConvertidos.add(precoDetalhadoConvertido);
                
                log.debug("Converted to {}: {} -> {}",
                        aliquota.getDsTipoPreco(), precoPF0, precoConvertido);
                
                // If this is PMC (Máximo ao Consumidor), also calculate PMVG (Máximo ao Governo)
                if ("Máximo ao Consumidor".equals(aliquota.getDsTipoPreco())) {
                    try {
                        // Create a DTO for PMVG calculation with the same aliquota values
                        AliquotaSimplifiedDTO aliquotaPMVG = AliquotaSimplifiedDTO.builder()
                            .dsTipoAliquota(aliquota.getDsTipoAliquota())
                            .dsTipoLcct(aliquota.getDsTipoLcct())
                            .dsTipoPreco("Máximo ao Governo")
                            .vlAliquota(aliquota.getVlAliquota())
                            .build();
                        
                        // Calculate PMVG price
                        BigDecimal precoPMVG = priceConversionFactory
                            .getStrategy("Máximo ao Governo")
                            .convert(precoPF0, aliquotaPMVG);
                        
                        // Create PrecoDetalhado for PMVG
                        PrecoDetalhado precoDetalhadoPMVG = new PrecoDetalhado(
                            precoPMVG,
                            "Máximo ao Governo",
                            aliquota.getDsTipoAliquota(),
                            lcctLabelConverted
                        );
                        
                        precosConvertidos.add(precoDetalhadoPMVG);
                        
                        log.debug("Converted to PMVG: {} -> {}", precoPF0, precoPMVG);
                        
                    } catch (Exception pmvgError) {
                        log.error("Error converting to PMVG for aliquota {}: {}",
                                aliquota, pmvgError.getMessage(), pmvgError);
                        // Continue even if PMVG calculation fails
                    }
                }
                
            } catch (Exception e) {
                log.error("Error converting to aliquota {}: {}", aliquota, e.getMessage(), e);
                // Continue with next aliquota
            }
        }
        
        log.info("Completed conversion: {} prices calculated", precosConvertidos.size());
        
        return ConversaoCompletaResponse.builder()
            .precoOriginal(precoOriginal)
            .precosConvertidos(precosConvertidos)
            .build();
    }

    private static final String TIPO_PRECO_FABRICA = "Fábrica";
    private static final String TIPO_ALIQUOTA_ZERO = "0%";
    private static final String TIPO_PRECO_MAXIMO_GOVERNO = "Máximo ao Governo";
    private static final String TIPO_PRECO_MAXIMO_CONSUMIDOR = "Máximo ao Consumidor";
    private static final String SIM = "Sim";
    private static final String S = "S";
    
    /** Special GGREM codes that should show prices even with hospital restriction */
    private static final Set<String> SPECIAL_GGREM_CODES = Set.of(
        "502318100033702",
        "502324030036507",
        "544222090002417",
        "502323030035802",
        "562625020001003",
        "541821110172303"
    );

    /**
     * Creates a PrecoDetalhado for the original PF0 price.
     */
    private PrecoDetalhado createPrecoOriginal(BigDecimal precoPF0, String lcctLabel) {
        return new PrecoDetalhado(
            precoPF0,
            TIPO_PRECO_FABRICA,
            TIPO_ALIQUOTA_ZERO,
            lcctLabel
        );
    }

    /**
     * Converts a price (PF0) to all valid aliquotas for Lista PMC format.
     * Excludes PMVG prices and applies special formatting rules for PF and PMC.
     * 
     * @param precoPF0 Original factory price with 0% tax
     * @param dsTipoLcct LCCT type description (e.g., "Positiva", "Negativa", "Neutra")
     * @param confaz87 Whether product is under Confaz 87 agreement ("Sim" or "S" for yes)
     * @param icms0pc Whether product has ICMS 0% exemption ("Sim" or "S" for yes)
     * @param restricaoHospitalar Whether product has hospital restriction ("Sim" or "S" for yes)
     * @param codigoGgrem GGREM code for special exception handling
     * @return Response containing original price and filtered/formatted converted prices
     */
    public ConversaoListaPMCResponse converterParaListaPMC(
            BigDecimal precoPF0, 
            String dsTipoLcct,
            String confaz87,
            String icms0pc,
            String restricaoHospitalar,
            String codigoGgrem) {
        
        log.info("Starting Lista PMC conversion for PF0={} with LCCT: {}, confaz87: {}, icms0pc: {}, restricaoHospitalar: {}, codigoGgrem: {}",
                precoPF0, dsTipoLcct, confaz87, icms0pc, restricaoHospitalar, codigoGgrem);
        
        // Map LCCT label to database code if necessary
        String dsTipoLcctCode = LcctMapper.toCode(dsTipoLcct);
        
        // Get all valid aliquotas with the same LCCT type from database (where dtFimVigencia is null)
        List<AliquotaDTO> aliquotasValidas = aliquotaRepository.findByLcctType(dsTipoLcct);
        log.info("Found {} valid aliquotas with LCCT type '{}' in database", aliquotasValidas.size(), dsTipoLcctCode);
        
        // Create PrecoDetalhadoListaPMC for original price (apply PF formatting rules)
        String lcctLabel = LcctMapper.toLabel(dsTipoLcctCode);
        String precoOriginalFormatted = formatPriceWithConfazIndicator(precoPF0.toPlainString(), confaz87, icms0pc);
        PrecoDetalhadoListaPMC precoOriginal = new PrecoDetalhadoListaPMC(
            precoOriginalFormatted,
            TIPO_PRECO_FABRICA,
            TIPO_ALIQUOTA_ZERO,
            lcctLabel
        );
        
        // Convert to all valid aliquotas (excluding PMVG)
        List<PrecoDetalhadoListaPMC> precosConvertidos = new ArrayList<>();
        
        for (AliquotaDTO aliquota : aliquotasValidas) {
            try {
                // Skip PMVG - we don't include it in Lista PMC response
                if (TIPO_PRECO_MAXIMO_GOVERNO.equals(aliquota.getDsTipoPreco())) {
                    continue;
                }
                
                // Convert LCCT code to label for response
                String lcctLabelConverted = LcctMapper.toLabel(aliquota.getDsTipoLcct());
                
                // Create simplified DTO for conversion
                AliquotaSimplifiedDTO aliquotaSimplified = AliquotaSimplifiedDTO.builder()
                    .dsTipoAliquota(aliquota.getDsTipoAliquota())
                    .dsTipoLcct(aliquota.getDsTipoLcct())
                    .dsTipoPreco(aliquota.getDsTipoPreco())
                    .vlAliquota(aliquota.getVlAliquota())
                    .build();
                
                // Get conversion strategy and convert
                BigDecimal precoConvertido = priceConversionFactory
                    .getStrategy(aliquota.getDsTipoPreco())
                    .convert(precoPF0, aliquotaSimplified);
                
                // Format price according to type (PF or PMC)
                String precoFormatted = formatPriceForListaPMC(
                    precoConvertido.toPlainString(),
                    aliquota.getDsTipoPreco(),
                    aliquota.getDsTipoAliquota(),
                    confaz87,
                    icms0pc,
                    restricaoHospitalar,
                    codigoGgrem
                );
                
                // Create PrecoDetalhadoListaPMC for converted price
                PrecoDetalhadoListaPMC precoDetalhadoConvertido = new PrecoDetalhadoListaPMC(
                    precoFormatted,
                    aliquota.getDsTipoPreco(),
                    aliquota.getDsTipoAliquota(),
                    lcctLabelConverted
                );
                
                precosConvertidos.add(precoDetalhadoConvertido);
                
                log.debug("Converted to {}: {} -> {}",
                        aliquota.getDsTipoPreco(), precoPF0, precoFormatted);
                
            } catch (Exception e) {
                log.error("Error converting to aliquota {}: {}", aliquota, e.getMessage(), e);
                // Continue with next aliquota
            }
        }
        
        log.info("Completed Lista PMC conversion: {} prices calculated", precosConvertidos.size());
        
        return ConversaoListaPMCResponse.builder()
            .precoOriginal(precoOriginal)
            .precosConvertidos(precosConvertidos)
            .build();
    }

    /**
     * Formats price according to Lista PMC rules based on price type.
     */
    private String formatPriceForListaPMC(
            String price,
            String tipoPreco,
            String tipoAliquota,
            String confaz87,
            String icms0pc,
            String restricaoHospitalar,
            String codigoGgrem) {
        
        if (TIPO_PRECO_FABRICA.equals(tipoPreco)) {
            // PF prices: apply Confaz/ICMS indicator
            return formatPriceWithConfazIndicator(price, confaz87, icms0pc);
        } else if (TIPO_PRECO_MAXIMO_CONSUMIDOR.equals(tipoPreco)) {
            // PMC prices: check hospital restriction and apply ICMS indicator
            return formatPMCPrice(price, tipoAliquota, icms0pc, restricaoHospitalar, codigoGgrem);
        }
        
        return price;
    }

    /**
     * Formats PMC price with hospital restriction hiding and ICMS indicator.
     */
    private String formatPMCPrice(
            String price,
            String tipoAliquota,
            String icms0pc,
            String restricaoHospitalar,
            String codigoGgrem) {
        
        // Check if price should be hidden due to hospital restriction
        if (isOcultarPrecoConsumidor(restricaoHospitalar, codigoGgrem)) {
            return "";
        }
        
        // For 0% aliquota or "Sem Impostos", return price without indicator
        if (TIPO_ALIQUOTA_ZERO.equals(tipoAliquota) || "Sem Impostos".equals(tipoAliquota)) {
            return price;
        }
        
        // For other aliquotas, apply ICMS indicator
        return formatPriceWithIcmsIndicator(price, icms0pc);
    }

    /**
     * Formats price with asterisk indicator for Confaz 87 or ICMS 0% exempt products.
     * Used for PF (Fábrica) prices.
     */
    private String formatPriceWithConfazIndicator(String price, String confaz87, String icms0pc) {
        if (price == null || price.trim().isEmpty()) {
            return price;
        }
        
        boolean isConfaz = SIM.equalsIgnoreCase(confaz87) || S.equalsIgnoreCase(confaz87);
        boolean isIcmsExempt = SIM.equalsIgnoreCase(icms0pc) || S.equalsIgnoreCase(icms0pc);
        
        return (isConfaz || isIcmsExempt) ? price + "*" : price;
    }

    /**
     * Formats price with asterisk indicator for ICMS 0% exempt products.
     * Used for PMC prices with aliquotas > 0%.
     */
    private String formatPriceWithIcmsIndicator(String price, String icms0pc) {
        if (price == null || price.trim().isEmpty()) {
            return price;
        }
        
        boolean isIcmsExempt = SIM.equalsIgnoreCase(icms0pc) || S.equalsIgnoreCase(icms0pc);
        return isIcmsExempt ? price + "*" : price;
    }

    /**
     * Determines if consumer price should be hidden due to hospital restriction.
     * Special GGREM codes are exempt from this rule.
     */
    private boolean isOcultarPrecoConsumidor(String restricaoHospitalar, String codigoGgrem) {
        // Special GGREMs that should show prices even with hospital restriction
        if (codigoGgrem != null && SPECIAL_GGREM_CODES.contains(codigoGgrem)) {
            return false;
        }
        
        // General rule: hide if hospital restricted
        return SIM.equalsIgnoreCase(restricaoHospitalar) || S.equalsIgnoreCase(restricaoHospitalar);
    }

    /**
     * Converts a price (PF0) to all valid aliquotas for Lista PMVG format.
     * Excludes PMC prices (only PF and PMVG) and applies special formatting rules:
     * - PF0 and PMVG0 (0% aliquota): presented as calculated without formatting
     * - Other aliquotas: adds "*" indicator for Confaz 87 or ICMS 0% exempt products
     * 
     * @param precoPF0 Original factory price with 0% tax
     * @param dsTipoLcct LCCT type description (e.g., "Positiva", "Negativa", "Neutra")
     * @param confaz87 Whether product is under Confaz 87 agreement ("Sim" or "S" for yes)
     * @param icms0pc Whether product has ICMS 0% exemption ("Sim" or "S" for yes)
     * @return Response containing original price and filtered/formatted converted prices (PF and PMVG only)
     */
    public ConversaoListaPMCResponse converterParaListaPMVG(
            BigDecimal precoPF0, 
            String dsTipoLcct,
            String confaz87,
            String icms0pc) {
        
        log.info("Starting Lista PMVG conversion for PF0={} with LCCT: {}, confaz87: {}, icms0pc: {}",
                precoPF0, dsTipoLcct, confaz87, icms0pc);
        
        // Map LCCT label to database code if necessary
        String dsTipoLcctCode = LcctMapper.toCode(dsTipoLcct);
        
        // Get all valid aliquotas with the same LCCT type from database (where dtFimVigencia is null)
        List<AliquotaDTO> aliquotasValidas = aliquotaRepository.findByLcctType(dsTipoLcct);
        log.info("Found {} valid aliquotas with LCCT type '{}' in database", aliquotasValidas.size(), dsTipoLcctCode);
        
        // Create PrecoDetalhadoListaPMC for original price (PF0 - no formatting rules apply)
        String lcctLabel = LcctMapper.toLabel(dsTipoLcctCode);
        PrecoDetalhadoListaPMC precoOriginal = new PrecoDetalhadoListaPMC(
            precoPF0.toPlainString(),
            TIPO_PRECO_FABRICA,
            TIPO_ALIQUOTA_ZERO,
            lcctLabel
        );
        
        // Convert to all valid aliquotas (excluding PMC - only PF and PMVG)
        List<PrecoDetalhadoListaPMC> precosConvertidos = new ArrayList<>();
        
        for (AliquotaDTO aliquota : aliquotasValidas) {
            try {
                // Skip PMC - we don't include it in Lista PMVG response
                if (TIPO_PRECO_MAXIMO_CONSUMIDOR.equals(aliquota.getDsTipoPreco())) {
                    continue;
                }
                
                // Convert LCCT code to label for response
                String lcctLabelConverted = LcctMapper.toLabel(aliquota.getDsTipoLcct());
                
                // Create simplified DTO for conversion
                AliquotaSimplifiedDTO aliquotaSimplified = AliquotaSimplifiedDTO.builder()
                    .dsTipoAliquota(aliquota.getDsTipoAliquota())
                    .dsTipoLcct(aliquota.getDsTipoLcct())
                    .dsTipoPreco(aliquota.getDsTipoPreco())
                    .vlAliquota(aliquota.getVlAliquota())
                    .build();
                
                // Get conversion strategy and convert
                BigDecimal precoConvertido = priceConversionFactory
                    .getStrategy(aliquota.getDsTipoPreco())
                    .convert(precoPF0, aliquotaSimplified);
                
                // Format price according to Lista PMVG rules
                String precoFormatted = formatPriceForListaPMVG(
                    precoConvertido.toPlainString(),
                    aliquota.getDsTipoAliquota(),
                    confaz87,
                    icms0pc
                );
                
                // Create PrecoDetalhadoListaPMC for converted price
                PrecoDetalhadoListaPMC precoDetalhadoConvertido = new PrecoDetalhadoListaPMC(
                    precoFormatted,
                    aliquota.getDsTipoPreco(),
                    aliquota.getDsTipoAliquota(),
                    lcctLabelConverted
                );
                
                precosConvertidos.add(precoDetalhadoConvertido);
                
                log.debug("Converted to {}: {} -> {}",
                        aliquota.getDsTipoPreco(), precoPF0, precoFormatted);
                
                // If this is PF (Fábrica), also calculate PMVG (Máximo ao Governo)
                if (TIPO_PRECO_FABRICA.equals(aliquota.getDsTipoPreco()) && 
                    !TIPO_ALIQUOTA_ZERO.equals(aliquota.getDsTipoAliquota())) {
                    try {
                        // Create a DTO for PMVG calculation with the same aliquota values
                        AliquotaSimplifiedDTO aliquotaPMVG = AliquotaSimplifiedDTO.builder()
                            .dsTipoAliquota(aliquota.getDsTipoAliquota())
                            .dsTipoLcct(aliquota.getDsTipoLcct())
                            .dsTipoPreco(TIPO_PRECO_MAXIMO_GOVERNO)
                            .vlAliquota(aliquota.getVlAliquota())
                            .build();
                        
                        // Calculate PMVG price
                        BigDecimal precoPMVG = priceConversionFactory
                            .getStrategy(TIPO_PRECO_MAXIMO_GOVERNO)
                            .convert(precoPF0, aliquotaPMVG);
                        
                        // Format PMVG price (apply Confaz indicator for non-0% aliquotas)
                        String pmvgFormatted = formatPriceForListaPMVG(
                            precoPMVG.toPlainString(),
                            aliquota.getDsTipoAliquota(),
                            confaz87,
                            icms0pc
                        );
                        
                        // Create PrecoDetalhadoListaPMC for PMVG
                        PrecoDetalhadoListaPMC precoDetalhadoPMVG = new PrecoDetalhadoListaPMC(
                            pmvgFormatted,
                            TIPO_PRECO_MAXIMO_GOVERNO,
                            aliquota.getDsTipoAliquota(),
                            lcctLabelConverted
                        );
                        
                        precosConvertidos.add(precoDetalhadoPMVG);
                        
                        log.debug("Converted to PMVG: {} -> {}", precoPF0, pmvgFormatted);
                        
                    } catch (Exception pmvgError) {
                        log.error("Error converting to PMVG for aliquota {}: {}",
                                aliquota, pmvgError.getMessage(), pmvgError);
                        // Continue even if PMVG calculation fails
                    }
                }
                
                // Also add PMVG for 0% aliquota (no formatting)
                if (TIPO_PRECO_FABRICA.equals(aliquota.getDsTipoPreco()) && 
                    TIPO_ALIQUOTA_ZERO.equals(aliquota.getDsTipoAliquota())) {
                    try {
                        AliquotaSimplifiedDTO aliquotaPMVG0 = AliquotaSimplifiedDTO.builder()
                            .dsTipoAliquota(TIPO_ALIQUOTA_ZERO)
                            .dsTipoLcct(aliquota.getDsTipoLcct())
                            .dsTipoPreco(TIPO_PRECO_MAXIMO_GOVERNO)
                            .vlAliquota(aliquota.getVlAliquota())
                            .build();
                        
                        BigDecimal precoPMVG0 = priceConversionFactory
                            .getStrategy(TIPO_PRECO_MAXIMO_GOVERNO)
                            .convert(precoPF0, aliquotaPMVG0);
                        
                        // PMVG0 - no formatting rules apply
                        PrecoDetalhadoListaPMC precoDetalhadoPMVG0 = new PrecoDetalhadoListaPMC(
                            precoPMVG0.toPlainString(),
                            TIPO_PRECO_MAXIMO_GOVERNO,
                            TIPO_ALIQUOTA_ZERO,
                            lcctLabelConverted
                        );
                        
                        precosConvertidos.add(precoDetalhadoPMVG0);
                        
                        log.debug("Converted to PMVG0: {} -> {}", precoPF0, precoPMVG0.toPlainString());
                        
                    } catch (Exception pmvgError) {
                        log.error("Error converting to PMVG0 for aliquota {}: {}",
                                aliquota, pmvgError.getMessage(), pmvgError);
                    }
                }
                
            } catch (Exception e) {
                log.error("Error converting to aliquota {}: {}", aliquota, e.getMessage(), e);
                // Continue with next aliquota
            }
        }
        
        log.info("Completed Lista PMVG conversion: {} prices calculated", precosConvertidos.size());
        
        return ConversaoListaPMCResponse.builder()
            .precoOriginal(precoOriginal)
            .precosConvertidos(precosConvertidos)
            .build();
    }

    /**
     * Formats price according to Lista PMVG rules.
     * - 0% aliquota: no formatting (presented as calculated)
     * - Other aliquotas: adds "*" for Confaz 87 or ICMS 0% exempt products
     */
    private String formatPriceForListaPMVG(
            String price,
            String tipoAliquota,
            String confaz87,
            String icms0pc) {
        
        // For 0% aliquota, return price without indicator
        if (TIPO_ALIQUOTA_ZERO.equals(tipoAliquota)) {
            return price;
        }
        
        // For other aliquotas, apply Confaz/ICMS indicator
        return formatPriceWithConfazIndicator(price, confaz87, icms0pc);
    }
}
