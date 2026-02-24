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
package org.freesus.service.strategy;

import java.math.BigDecimal;
import java.text.DecimalFormat;

/**
 * Abstract base class for price conversion strategies.
 * Provides common formatting functionality for all concrete strategies.
 */
public abstract class AbstractPriceConversionStrategy implements PriceConversionStrategy {
    
    /**
     * Format BigDecimal to string with two decimal places.
     * 
     * @param price Price to format
     * @return Formatted price string
     */
    protected String getTwoDigits(BigDecimal price) {
        DecimalFormat df = new DecimalFormat("#0.00");
        return df.format(price);
    }
}
