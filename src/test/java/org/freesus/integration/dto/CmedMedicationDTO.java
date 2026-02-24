/*
 * Price Calculator Standalone Service
 * Copyright (C) 2026 Carlos Sousa
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.freesus.integration.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO representing a medication from the ANVISA CMED API.
 * Contains price and classification information needed for calculator testing.
 */
@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CmedMedicationDTO {

    @JsonProperty("codigoGgrem")
    private String codigoGgrem;

    @JsonProperty("produto")
    private String produto;

    @JsonProperty("apresentacao")
    private String apresentacao;

    @JsonProperty("laboratorio")
    private String laboratorio;

    @JsonProperty("cnpj")
    private String cnpj;

    @JsonProperty("registro")
    private String registro;

    @JsonProperty("ean1")
    private String ean1;

    @JsonProperty("classeTerapeutica")
    private String classeTerapeutica;

    @JsonProperty("tipoDePreco")
    private String tipoDePreco;

    @JsonProperty("regimeDePreco")
    private String regimeDePreco;

    // Price at 0% ICMS (base price for calculations)
    @JsonProperty("pf0")
    private BigDecimal pf0;

    // Factory prices at different ICMS rates
    @JsonProperty("pf12")
    private BigDecimal pf12;

    @JsonProperty("pf17")
    private BigDecimal pf17;

    @JsonProperty("pf17Alc")
    private BigDecimal pf17Alc;

    @JsonProperty("pf175")
    private BigDecimal pf175;

    @JsonProperty("pf18")
    private BigDecimal pf18;

    @JsonProperty("pf20")
    private BigDecimal pf20;

    @JsonProperty("pf21")
    private BigDecimal pf21;

    @JsonProperty("pf22")
    private BigDecimal pf22;

    // Consumer prices at different ICMS rates
    @JsonProperty("pmc0")
    private BigDecimal pmc0;

    @JsonProperty("pmc12")
    private BigDecimal pmc12;

    @JsonProperty("pmc17")
    private BigDecimal pmc17;

    @JsonProperty("pmc17Alc")
    private BigDecimal pmc17Alc;

    @JsonProperty("pmc175")
    private BigDecimal pmc175;

    @JsonProperty("pmc18")
    private BigDecimal pmc18;

    @JsonProperty("pmc20")
    private BigDecimal pmc20;

    @JsonProperty("pmc21")
    private BigDecimal pmc21;

    @JsonProperty("pmc22")
    private BigDecimal pmc22;

    // LCCT information
    @JsonProperty("listaConcessaoCredito")
    private String listaConcessaoCredito;

    // Hospital restriction flag
    @JsonProperty("restricaoHospitalar")
    private String restricaoHospitalar;

    // Confaz 87 flag (tax exemption agreement)
    @JsonProperty("comercializacao2022")
    private String comercializacao2022;

    // CAP flag
    @JsonProperty("cap")
    private String cap;

    // ICMS 0% flag
    @JsonProperty("icmsZero")
    private String icmsZero;

    // Analysis status
    @JsonProperty("analise")
    private String analise;

    /**
     * Parse LCCT type to the format expected by the calculator API.
     * @return LCCT type as "Lista Positiva I", "Lista Negativa", or "Lista Neutra"
     */
    public String getLcctForApi() {
        if (listaConcessaoCredito == null) {
            return "Lista Neutra";
        }
        return mapLcctToApiFormat(listaConcessaoCredito);
    }

    private String mapLcctToApiFormat(String lcct) {
        String normalized = lcct.trim().toUpperCase();
        if (normalized.contains("POSITIVA") || normalized.equals("P") || normalized.equals("I")) {
            return "Lista Positiva I";
        }
        if (normalized.contains("NEGATIVA") || normalized.equals("N")) {
            return "Lista Negativa";
        }
        // Return original if already in correct format or neutral
        if (normalized.contains("LISTA")) {
            return lcct;
        }
        return "Lista Neutra";
    }

    /**
     * Check if product is under Confaz 87 agreement.
     */
    public boolean isConfaz87() {
        return isPositiveFlag(comercializacao2022);
    }

    /**
     * Check if product has hospital restriction.
     */
    public boolean isRestricaoHospitalar() {
        return isPositiveFlag(restricaoHospitalar);
    }

    /**
     * Check if product has ICMS 0% exemption.
     */
    public boolean isIcmsZero() {
        return isPositiveFlag(icmsZero);
    }

    private boolean isPositiveFlag(String value) {
        if (value == null) {
            return false;
        }
        String normalized = value.trim().toUpperCase();
        return normalized.equals("SIM") || normalized.equals("S") || normalized.equals("1");
    }
}
