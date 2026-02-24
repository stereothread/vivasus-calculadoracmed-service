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
package org.freesus.util;

import java.util.Arrays;
import java.util.List;

/**
 * Utility class for mapping LCCT codes to descriptive names and vice versa.
 */
public class LcctMapper {

    private LcctMapper() {
        // Private constructor to hide implicit public one
    }

    private static final List<String> POSITIVA_CODES = Arrays.asList("I", "II", "III");
    private static final String NEGATIVA_CODE = "N";
    private static final String NEUTRA_CODE = "NA";

    private static final String POSITIVA_LABEL = "Positiva";
    private static final String NEGATIVA_LABEL = "Negativa";
    private static final String NEUTRA_LABEL = "Neutra";

    /**
     * Maps LCCT database code to descriptive label.
     * 
     * @param code Database code (I, II, III, N, NA)
     * @return Descriptive label (Positiva, Negativa, Neutra)
     */
    public static String toLabel(String code) {
        if (code == null) {
            return null;
        }

        if (POSITIVA_CODES.contains(code.toUpperCase())) {
            return POSITIVA_LABEL;
        } else if (NEGATIVA_CODE.equalsIgnoreCase(code)) {
            return NEGATIVA_LABEL;
        } else if (NEUTRA_CODE.equalsIgnoreCase(code)) {
            return NEUTRA_LABEL;
        }

        // If code doesn't match known patterns, return original code
        return code;
    }

    /**
     * Maps descriptive label back to database code.
     * For Positiva, returns "I" as the default code.
     * 
     * @param label Descriptive label (Positiva, Negativa, Neutra)
     * @return Database code (I, N, NA)
     */
    public static String toCode(String label) {
        if (label == null) {
            return null;
        }

        if (POSITIVA_LABEL.equalsIgnoreCase(label)) {
            return "I"; // Default to "I" for Positiva
        } else if (NEGATIVA_LABEL.equalsIgnoreCase(label)) {
            return NEGATIVA_CODE;
        } else if (NEUTRA_LABEL.equalsIgnoreCase(label)) {
            return NEUTRA_CODE;
        }

        // If label doesn't match known patterns, return original label
        return label;
    }

    /**
     * Checks if the given label represents a Positiva LCCT type.
     * 
     * @param label Label to check
     * @return true if label is Positiva or any of the Positiva codes (I, II, III)
     */
    public static boolean isPositiva(String label) {
        if (label == null) {
            return false;
        }
        return POSITIVA_LABEL.equalsIgnoreCase(label) || POSITIVA_CODES.contains(label.toUpperCase());
    }

    /**
     * Gets all valid Positiva codes.
     * 
     * @return List of Positiva codes (I, II, III)
     */
    public static List<String> getPositivaCodes() {
        return POSITIVA_CODES;
    }

    /**
     * Converts LCCT code OR label to database description format used in TD_TIPO_LCCT.DS_TIPO_LCCT.
     * This is the format used by the aliquota cache.
     * 
     * Handles both:
     * - Codes: I, II, III, N, NA
     * - Labels: Positiva, Negativa, Neutra
     * 
     * @param codeOrLabel Database code (I, II, III, N, NA) OR label (Positiva, Negativa, Neutra)
     * @return Database description (Lista Positiva I, Lista Positiva II, Lista Positiva III, Lista Negativa, Lista Neutra)
     */
    public static String toDescriptionForCache(String codeOrLabel) {
        if (codeOrLabel == null) {
            return null;
        }

        String normalized = codeOrLabel.trim().toUpperCase();
        
        // Handle codes
        if (POSITIVA_CODES.contains(normalized)) {
            return "Lista Positiva " + normalized;  // "Lista Positiva I", "Lista Positiva II", "Lista Positiva III"
        } else if (NEGATIVA_CODE.equalsIgnoreCase(normalized)) {
            return "Lista Negativa";
        } else if (NEUTRA_CODE.equalsIgnoreCase(normalized)) {
            return "Lista Neutra";
        }
        
        // Handle labels (Positiva, Negativa, Neutra from normalized LCCT)
        if (POSITIVA_LABEL.equalsIgnoreCase(codeOrLabel)) {
            return "Lista Positiva I";  // Default to I for Positiva label
        } else if (NEGATIVA_LABEL.equalsIgnoreCase(codeOrLabel)) {
            return "Lista Negativa";
        } else if (NEUTRA_LABEL.equalsIgnoreCase(codeOrLabel)) {
            return "Lista Neutra";
        }

        // If nothing matches, return original
        return codeOrLabel;
    }
}
