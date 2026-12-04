package dev.jbaby.shadwick.components;

import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;

/**
 * How a number is shown in the user's locale, shared by the charts and {@link SwStatCard}: {@code NUMBER} with
 * grouping and up to two decimals ({@code 48,250.5}), {@code INTEGER} ({@code 48,251}), {@code COMPACT}
 * ({@code 48.3K}), {@code PERCENT} of a fraction ({@code 0.125} is {@code 12.5%}) and {@code CURRENCY} with the
 * currency's own decimals ({@code €48,250.50}).
 */
public enum ValueFormat {
    NUMBER, INTEGER, COMPACT, PERCENT, CURRENCY;

    /**
     * Formats {@code value} for {@code locale}; an empty string for {@code null}. {@code CURRENCY} needs a currency
     * and the other formats ignore it.
     */
    public String format(Number value, Locale locale, Currency currency) {
        if (value == null) {
            return "";
        }
        NumberFormat format = switch (this) {
            case CURRENCY -> NumberFormat.getCurrencyInstance(locale);
            case PERCENT -> NumberFormat.getPercentInstance(locale);
            case COMPACT -> NumberFormat.getCompactNumberInstance(locale, NumberFormat.Style.SHORT);
            case INTEGER -> NumberFormat.getIntegerInstance(locale);
            case NUMBER -> NumberFormat.getNumberInstance(locale);
        };
        if (this == CURRENCY) {
            if (currency == null) {
                throw new IllegalStateException("Currency formatting requires setCurrency(Currency)");
            }
            format.setCurrency(currency);
            format.setMinimumFractionDigits(currency.getDefaultFractionDigits());
            format.setMaximumFractionDigits(currency.getDefaultFractionDigits());
        } else if (this != INTEGER) {
            format.setMaximumFractionDigits(this == COMPACT ? 1 : 2);
        }
        return format.format(value);
    }
}
