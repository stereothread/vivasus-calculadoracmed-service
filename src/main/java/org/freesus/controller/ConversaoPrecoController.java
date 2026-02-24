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
package org.freesus.controller;

import java.math.BigDecimal;
import java.util.List;

import org.freesus.dto.AliquotaDTO;
import org.freesus.dto.AliquotaSimplifiedDTO;
import org.freesus.dto.ConversaoCompletaResponse;
import org.freesus.dto.ConversaoListaPMCResponse;
import org.freesus.dto.PrecoDetalhado;
import org.freesus.repository.AliquotaRepository;
import org.freesus.service.ConsultarListaService;
import org.freesus.service.ConversaoPrecoService;
import org.freesus.service.strategy.PriceConversionFactory;
import org.freesus.util.LcctMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * REST Controller for price conversion operations.
 */
@Slf4j
@Tag(name = "Calculadora de Preços", description = "Endpoints para conversão e cálculo de preços de medicamentos")
@RestController
@RequestMapping("/api/v1/calculadora")
@RequiredArgsConstructor
public class ConversaoPrecoController {

    private final ConsultarListaService consultarListaService;
    private final AliquotaRepository aliquotaRepository;
    private final PriceConversionFactory priceConversionFactory;
    private final ConversaoPrecoService conversaoPrecoService;

    /**
     * Convert a price from 0% tax rate to a specified tax rate.
     * Accepts descriptive LCCT labels (Positiva, Negativa, Neutra) and converts internally.
     * 
     * @param precoPF0 Original price with 0% tax
     * @param dsTipoAliquota Target tax rate description (e.g., "0%", "18%")
     * @param dsTipoLcct LCCT type description (e.g., "Positiva", "Negativa", "Neutra")
     * @param dsTipoPreco Price type description (e.g., "Fábrica", "Máximo ao Consumidor")
     * @return Converted price with the target tax rate
     */
    @Operation(summary = "Converter preço simples", 
               description = "Converte um preço de 0% para uma alíquota especificada. consultar o endpoint regatar/todas-aliquotas para obter os valores válidos.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Conversão realizada com sucesso",
                     content = @Content(schema = @Schema(implementation = ConversaoResponse.class))),
        @ApiResponse(responseCode = "400", description = "Parâmetros inválidos"),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor")
    })
    @GetMapping("/converter/simples")
    public ResponseEntity<?> converterPreco(
            @Parameter(description = "Preço de fábrica com 0% de imposto") @RequestParam BigDecimal precoPF0,
            @Parameter(description = "Tipo de alíquota (ex: 0%, 18%, 20%)") @RequestParam String dsTipoAliquota,
            @Parameter(description = "Tipo LCCT (ex: Positiva, Negativa, Neutra)") @RequestParam String dsTipoLcct,
            @Parameter(description = "Tipo de preço (ex: Fábrica, Máximo ao Consumidor, Máximo ao Governo)") @RequestParam String dsTipoPreco) {
        
        log.info("Request to convert price {} using aliquota: {}, lcct: {}, preco: {}", precoPF0, dsTipoAliquota, dsTipoLcct, dsTipoPreco);
        
        try {
            // Map descriptive LCCT label back to database code if needed
            String dsTipoLcctCode = LcctMapper.toCode(dsTipoLcct);
            
            log.debug("LCCT mapping: {} -> {}", dsTipoLcct, dsTipoLcctCode);
            
            // Handle "Máximo ao Governo" which doesn't exist in TD_TIPO_PRECO
            // Use "Máximo ao Consumidor" for the query since they share the same aliquota values
            String dsTipoPrecoQuery = "Máximo ao Governo".equals(dsTipoPreco)
                ? "Máximo ao Consumidor" 
                : dsTipoPreco;
            
            // Retrieve complete aliquota from database
            AliquotaDTO aliquotaFromDB = aliquotaRepository.findByDescriptions(
                dsTipoAliquota,
                dsTipoLcct,
                dsTipoPrecoQuery
            ).orElseThrow(() -> new IllegalArgumentException(
                String.format("Aliquota não encontrada para: TipoAliquota=%s, TipoLcct=%s, TipoPreco=%s",
                    dsTipoAliquota, dsTipoLcctCode, dsTipoPrecoQuery)
            ));
            
            // Create simplified DTO from database result with mapped LCCT label
            AliquotaSimplifiedDTO aliquotaDestinoFromDB = AliquotaSimplifiedDTO.fromAliquotaDTO(aliquotaFromDB);
            aliquotaDestinoFromDB.setDsTipoLcct(dsTipoLcct); // Keep the original label
            aliquotaDestinoFromDB.setDsTipoPreco(dsTipoPreco); // Keep the original tipo preco (may be "Máximo ao Governo")
            
            log.info("Retrieved aliquota from database: {}", aliquotaDestinoFromDB);
            
            // Get the price type and perform specific conversion using factory
            BigDecimal precoConvertido = priceConversionFactory
                .getStrategy(dsTipoPreco)
                .convert(precoPF0, aliquotaDestinoFromDB);
            
            // Create PrecoDetalhado for original and converted prices
            PrecoDetalhado precoOriginal = new PrecoDetalhado(
                precoPF0,
                "Fábrica",
                "0%",
                dsTipoLcct
            );
            
            PrecoDetalhado precoConvertidoDetalhado = new PrecoDetalhado(
                precoConvertido,
                dsTipoPreco,
                dsTipoAliquota,
                dsTipoLcct
            );
            
            return ResponseEntity.ok(new ConversaoResponse(
                precoOriginal,
                precoConvertidoDetalhado
            ));
        } catch (IllegalArgumentException e) {
            log.error("Invalid parameter: {}", e.getMessage());
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            log.error("Error converting price", e);
            return ResponseEntity.internalServerError().body(new ErrorResponse("Erro ao converter preço"));
        }
    }

    // DISABLED: This endpoint is no longer needed - use /converter/simples or /converter/todas-aliquotas instead
    /*
    @Operation(summary = "Converter preço completo", 
               description = "Converte um preço de uma alíquota para outra")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Conversão realizada com sucesso"),
        @ApiResponse(responseCode = "400", description = "Parâmetros inválidos"),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor")
    })
    @GetMapping("/converter/completo")
    public ResponseEntity<?> converterPrecoCompleto(
            @Parameter(description = "Valor do preço") @RequestParam BigDecimal preco,
            @Parameter(description = "Alíquota de origem (ex: 0%, 18%)") @RequestParam String aliquotaOrigem,
            @Parameter(description = "Alíquota de destino (ex: 18%, 20%)") @RequestParam String aliquotaDestino,
            @Parameter(description = "Tipo LCCT (ex: I, N, NA)") @RequestParam(defaultValue = "I") String lcct) {
        
        log.info("Request to convert price {} from {} to {} (LCCT: {})",
                preco, aliquotaOrigem, aliquotaDestino, lcct);
        
        try {
            BigDecimal precoConvertido = consultarListaService.calcularPFNaAliquota(
                lcct, 
                preco, 
                aliquotaOrigem, 
                aliquotaDestino
            );
            
            // Create PrecoDetalhado for original and converted prices
            PrecoDetalhado precoOriginal = new PrecoDetalhado(
                preco,
                "Fábrica",
                aliquotaOrigem,
                lcct
            );
            
            PrecoDetalhado precoConvertidoDetalhado = new PrecoDetalhado(
                precoConvertido,
                "Desconhecido",
                aliquotaDestino,
                lcct
            );
            
            return ResponseEntity.ok(new ConversaoResponse(
                precoOriginal,
                precoConvertidoDetalhado
            ));
        } catch (IllegalArgumentException e) {
            log.error("Invalid parameter: {}", e.getMessage());
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            log.error("Error converting price", e);
            return ResponseEntity.internalServerError().body(new ErrorResponse("Erro ao converter preço"));
        }
    }
    */

    /**
     * Convert a price (PF0) to all valid aliquotas in the database.
     * Returns the original price and all converted prices (PF, PMC, PMVG) for each aliquota.
     * 
     * @param precoPF0 Original factory price with 0% tax
     * @param dsTipoLcct LCCT type description (e.g., "Positiva", "Negativa", "Neutra")
     * @return Response containing original price and all converted prices
     */
    @Operation(summary = "Converter para todas alíquotas", 
               description = "Converte um preço PF0 para todas as alíquotas válidas no banco de dados")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Conversão realizada com sucesso",
                     content = @Content(schema = @Schema(implementation = ConversaoCompletaResponse.class))),
        @ApiResponse(responseCode = "400", description = "Parâmetros inválidos"),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor")
    })
    @GetMapping("/converter/todas-aliquotas")
    public ResponseEntity<?> converterParaTodasAliquotas(
            @Parameter(description = "Preço de fábrica com 0% de imposto") @RequestParam BigDecimal precoPF0,
            @Parameter(description = "Tipo LCCT (ex: Positiva, Negativa, Neutra)") @RequestParam String dsTipoLcct) {
        
        log.info("Request to convert PF0={} to all aliquotas for LCCT={}", precoPF0, dsTipoLcct);
        
        try {
            ConversaoCompletaResponse response = conversaoPrecoService.converterParaTodasAliquotas(
                precoPF0,
                dsTipoLcct
            );
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            log.error("Invalid parameter: {}", e.getMessage());
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            log.error("Error converting price to all aliquotas", e);
            return ResponseEntity.internalServerError().body(new ErrorResponse("Erro ao converter preço para todas aliquotas"));
        }
    }

    /**
     * Convert a price (PF0) to all valid aliquotas for Lista PMC format.
     * Excludes PMVG prices and applies special formatting rules:
     * - PF prices: adds "*" indicator for Confaz 87 or ICMS 0% exempt products
     * - PMC prices: hidden if hospital restricted (except special GGREMs), adds "*" for ICMS 0% exempt
     * 
     * @param precoPF0 Original factory price with 0% tax
     * @param dsTipoLcct LCCT type description (e.g., "Positiva", "Negativa", "Neutra")
     * @param confaz87 Whether product is under Confaz 87 agreement ("Sim" or "S" for yes)
     * @param icms0pc Whether product has ICMS 0% exemption ("Sim" or "S" for yes)
     * @param restricaoHospitalar Whether product has hospital restriction ("Sim" or "S" for yes)
     * @param codigoGgrem GGREM code for special exception handling
     * @return Response containing original price and filtered/formatted converted prices
     */
    @Operation(summary = "Converter para Lista PMC", 
               description = "Converte um preço PF0 para todas as alíquotas no formato Lista PMC.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Conversão realizada com sucesso",
                     content = @Content(schema = @Schema(implementation = ConversaoListaPMCResponse.class))),
        @ApiResponse(responseCode = "400", description = "Parâmetros inválidos"),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor")
    })
    @GetMapping("/converter/todas-aliquotas/listaPMC")
    public ResponseEntity<?> converterParaListaPMC(
            @Parameter(description = "Preço de fábrica com 0% de imposto") @RequestParam BigDecimal precoPF0,
            @Parameter(description = "Tipo LCCT (ex: Positiva, Negativa, Neutra)") @RequestParam String dsTipoLcct,
            @Parameter(description = "Produto sob Convênio Confaz 87 (Sim/S ou Não/N)") @RequestParam(defaultValue = "Não") String confaz87,
            @Parameter(description = "Produto com ICMS 0% (Sim/S ou Não/N)") @RequestParam(defaultValue = "Não") String icms0pc,
            @Parameter(description = "Restrição hospitalar (Sim/S ou Não/N)") @RequestParam(defaultValue = "Não") String restricaoHospitalar,
            @Parameter(description = "Código GGREM do produto") @RequestParam(required = false) String codigoGgrem) {
        
        log.info("Request to convert PF0={} to Lista PMC for LCCT={}, confaz87={}, icms0pc={}, restricaoHospitalar={}, codigoGgrem={}",
                precoPF0, dsTipoLcct, confaz87, icms0pc, restricaoHospitalar, codigoGgrem);
        
        try {
            ConversaoListaPMCResponse response = conversaoPrecoService.converterParaListaPMC(
                precoPF0,
                dsTipoLcct,
                confaz87,
                icms0pc,
                restricaoHospitalar,
                codigoGgrem
            );
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            log.error("Invalid parameter: {}", e.getMessage());
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            log.error("Error converting price to Lista PMC", e);
            return ResponseEntity.internalServerError().body(new ErrorResponse("Erro ao converter preço para Lista PMC"));
        }
    }

    /**
     * Convert a price (PF0) to all valid aliquotas for Lista PMVG format.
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
    @Operation(summary = "Converter para Lista PMVG", 
               description = "Converte um preço PF0 para todas as alíquotas no formato Lista PMVG")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Conversão realizada com sucesso",
                     content = @Content(schema = @Schema(implementation = ConversaoListaPMCResponse.class))),
        @ApiResponse(responseCode = "400", description = "Parâmetros inválidos"),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor")
    })
    @GetMapping("/converter/todas-aliquotas/listaPMVG")
    public ResponseEntity<?> converterParaListaPMVG(
            @Parameter(description = "Preço de fábrica com 0% de imposto") @RequestParam BigDecimal precoPF0,
            @Parameter(description = "Tipo LCCT (ex: Positiva, Negativa, Neutra)") @RequestParam String dsTipoLcct,
            @Parameter(description = "Produto sob Convênio Confaz 87 (Sim/S ou Não/N)") @RequestParam(defaultValue = "Não") String confaz87,
            @Parameter(description = "Produto com ICMS 0% (Sim/S ou Não/N)") @RequestParam(defaultValue = "Não") String icms0pc) {
        
        log.info("Request to convert PF0={} to Lista PMVG for LCCT={}, confaz87={}, icms0pc={}",
                precoPF0, dsTipoLcct, confaz87, icms0pc);
        
        try {
            ConversaoListaPMCResponse response = conversaoPrecoService.converterParaListaPMVG(
                precoPF0,
                dsTipoLcct,
                confaz87,
                icms0pc
            );
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            log.error("Invalid parameter: {}", e.getMessage());
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            log.error("Error converting price to Lista PMVG", e);
            return ResponseEntity.internalServerError().body(new ErrorResponse("Erro ao converter preço para Lista PMVG"));
        }
    }

    /**
     * Retrieve all aliquotas (tax rates) from the database with domain descriptions.
     * Returns only DS_TIPO_ALIQUOTA, DS_TIPO_LCCT, and DS_TIPO_PRECO.
     * 
     * @return List of all aliquotas with their descriptions (simplified format)
     */
    @Operation(summary = "Resgatar todas alíquotas", 
               description = "Retorna todas as alíquotas cadastradas com suas descrições")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Lista de alíquotas retornada com sucesso"),
        @ApiResponse(responseCode = "500", description = "Erro interno do servidor")
    })
    @GetMapping("/resgatarAliquotas/todas")
    public ResponseEntity<List<AliquotaSimplifiedDTO>> getAliquotas() {
        log.info("Request to retrieve all aliquotas with descriptions");
        
        try {
            List<AliquotaSimplifiedDTO> aliquotas = consultarListaService.getAllAliquotasSimplified();
            return ResponseEntity.ok(aliquotas);
        } catch (Exception e) {
            log.error("Error retrieving aliquotas", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Response DTO for price conversion.
     */
    public record ConversaoResponse(
        PrecoDetalhado precoOriginal,
        PrecoDetalhado precoConvertido
    ) {}

    /**
     * Error response DTO.
     */
    public record ErrorResponse(String erro) {}
}
