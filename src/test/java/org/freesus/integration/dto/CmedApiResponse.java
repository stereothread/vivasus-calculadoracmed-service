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

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for the CMED API response containing list of medications.
 */
@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CmedApiResponse {

    @JsonProperty("data")
    private List<CmedMedicationDTO> data;

    @JsonProperty("total")
    private Integer total;

    @JsonProperty("pagina")
    private Integer pagina;

    @JsonProperty("tamanhoPagina")
    private Integer tamanhoPagina;
}
