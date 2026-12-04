package dev.jbaby.shadwick.components.chart;

import dev.jbaby.shadwick.components.ValueFormat;
import dev.jbaby.shadwick.util.SerializableBiFunction;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;

/** Shared value formatting for Cartesian and part-to-whole charts: a custom formatter wins over the named format. */
final class ChartValues {
    private ChartValues() {}
    static String format(Number value, Locale locale, ValueFormat namedFormat, Currency currency,
                         SerializableBiFunction<Number, Locale, String> custom) {
        if (value == null) return "";
        if (custom != null) return Objects.toString(custom.apply(value, locale), "");
        return namedFormat.format(value, locale, currency);
    }
}
