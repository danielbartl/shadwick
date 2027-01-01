package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.BadgeBehavior;
import dev.jbaby.shadwick.behaviors.CardBehavior;
import dev.jbaby.shadwick.behaviors.StyledBehavior;
import dev.jbaby.shadwick.components.chart.SwSparkline;
import dev.jbaby.shadwick.util.SerializableBiFunction;
import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.border.Border;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.convert.IConverter;

import java.text.NumberFormat;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * A dashboard tile for one key figure: a label, the value in large type and, optionally, how it changed (a badge such
 * as {@code +12.5%} with a trending icon), a sparkline of its recent history and a hint such as "vs. last month":
 * <pre>{@code
 * add(new SwStatCard("revenue", "Revenue", () -> reports.revenueThisMonth())
 *         .setCurrency(Currency.getInstance("EUR"))
 *         .setChange(() -> reports.revenueChangePercent())
 *         .setHint("vs. last month"));
 * }</pre>
 * It is a {@link Border} drawn as a card, so it goes on a tag such as {@code <article>}, and anything inside the tag
 * (a link to the report, a progress bar) shows at the bottom. Lay several out with {@code Sw.Behaviors.grid()}.
 * A {@code Number} value is formatted with {@link #setValueFormat(ValueFormat)} in the user's locale; any other value
 * goes through the component's converter, so a {@code String} model shows text formatted your own way.
 */
public class SwStatCard extends Border {

    private final CardBehavior card = new CardBehavior();
    private final IModel<String> label;
    private final IModel<?> value;
    private ValueFormat valueFormat = ValueFormat.NUMBER;
    private Currency currency;
    private SerializableBiFunction<Number, Locale, String> customFormat;
    private IModel<? extends Number> change;
    private boolean higherIsBetter = true;
    private IModel<? extends List<? extends Number>> trend;
    private IModel<String> hint;
    private Integer headingLevel;

    public SwStatCard(String id, String label, IModel<?> value) {
        this(id, Model.of(label), value);
    }

    public SwStatCard(String id, IModel<String> label, IModel<?> value) {
        super(id);
        this.label = Objects.requireNonNull(label);
        this.value = Objects.requireNonNull(value);
        add(card);
        add(new StyledBehavior("sw-stat-card"));
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        addHeader();
        addTrend();
        addFooter();
    }

    /** How a {@code Number} value is shown; {@code NUMBER} (grouping, up to two decimals) by default. */
    public SwStatCard setValueFormat(ValueFormat format) {
        this.valueFormat = Objects.requireNonNull(format);
        this.customFormat = null;
        return this;
    }

    /** Your own formatting of a {@code Number} value; {@code null} restores the named format. */
    public SwStatCard setValueFormat(SerializableBiFunction<Number, Locale, String> format) {
        this.customFormat = format;
        return this;
    }

    /** Shows the value as an amount of this currency, with its own decimals ({@code €48,250.00}). */
    public SwStatCard setCurrency(Currency currency) {
        this.currency = Objects.requireNonNull(currency);
        return setValueFormat(ValueFormat.CURRENCY);
    }

    /**
     * How the value changed, in percent: {@code 12.5} shows as {@code +12.5%} with a rising icon, a negative change
     * with a falling one; {@code null} hides it.
     */
    public SwStatCard setChange(IModel<? extends Number> percent) {
        return setChange(percent, true);
    }

    /**
     * How the value changed, in percent. With {@code higherIsBetter} false (costs, response times) a rise is the bad
     * direction. A change in the good direction shows in the theme's success colour, one in the bad direction in its
     * destructive colour, and no change in neither; the sign and icon say the direction either way.
     */
    public SwStatCard setChange(IModel<? extends Number> percent, boolean higherIsBetter) {
        this.change = OncePerRequestModel.of(percent);
        this.higherIsBetter = higherIsBetter;
        return this;
    }

    /** The value's recent history, oldest first, drawn as a sparkline; fewer than two values or {@code null} hide it. */
    public SwStatCard setTrend(IModel<? extends List<? extends Number>> trend) {
        this.trend = OncePerRequestModel.of(trend);
        return this;
    }

    /** A note under the figure, such as "vs. last month"; {@code null} hides it. */
    public SwStatCard setHint(IModel<String> hint) {
        this.hint = OncePerRequestModel.of(wrap(hint));
        return this;
    }

    public SwStatCard setHint(String hint) {
        return setHint(hint != null ? Model.of(hint) : null);
    }

    /**
     * Makes the label a heading of this level (1 to 6), for a page whose outline needs one per tile;
     * {@code null}, the default, keeps it a paragraph.
     */
    public SwStatCard setHeadingLevel(Integer level) {
        if (level != null && (level < 1 || level > 6)) {
            throw new IllegalArgumentException("A heading level is 1 to 6, not " + level);
        }
        this.headingLevel = level;
        return this;
    }

    public SwStatCard setSize(CardBehavior.Size size) {
        card.setSize(size);
        return this;
    }

    private void addHeader() {
        addToBorder(new Label("label", label) {
            @Override
            protected void onComponentTag(ComponentTag tag) {
                super.onComponentTag(tag);
                tag.setName(headingLevel != null ? "h" + headingLevel : "p");
            }
        });
        addToBorder(new Label("value", (IModel<String>) this::formattedValue));
        addToBorder(newChange());
    }

    private WebMarkupContainer newChange() {
        WebMarkupContainer badge = new WebMarkupContainer("change") {
            @Override
            protected void onConfigure() {
                super.onConfigure();
                setVisible(changeValue() != null);
            }

            @Override
            protected void onComponentTag(ComponentTag tag) {
                super.onComponentTag(tag);
                double percent = changeValue().doubleValue();
                tag.put("data-trend", percent > 0 ? "up" : percent < 0 ? "down" : "flat");
            }
        };
        badge.add(new BadgeBehavior((IModel<BadgeBehavior.Variant>) this::changeVariant));
        badge.add(new SwIcon("icon", (IModel<String>) () -> {
            Number percent = changeValue();
            return percent != null && percent.doubleValue() < 0 ? "trending-down" : "trending-up";
        }) {
            @Override
            protected void onConfigure() {
                super.onConfigure();
                Number percent = changeValue();
                setVisible(percent != null && percent.doubleValue() != 0);
            }
        });
        badge.add(new Label("percent", (IModel<String>) this::formattedChange));
        return badge;
    }

    private void addTrend() {
        WebMarkupContainer content = new WebMarkupContainer("trendContent") {
            @Override
            protected void onConfigure() {
                super.onConfigure();
                List<? extends Number> values = trend != null ? trend.getObject() : null;
                setVisible(values != null && values.size() > 1);
            }
        };
        content.add(new SwSparkline("trend",
                (IModel<List<? extends Number>>) () -> trend != null ? trend.getObject() : null));
        addToBorder(content);
    }

    private void addFooter() {
        addToBorder(new Label("hint", (IModel<String>) () -> hint != null ? hint.getObject() : null) {
            @Override
            protected void onConfigure() {
                super.onConfigure();
                setVisible(getDefaultModelObject() != null);
            }
        });
    }

    private Number changeValue() {
        return change != null ? change.getObject() : null;
    }

    private BadgeBehavior.Variant changeVariant() {
        Number percent = changeValue();
        double delta = percent != null ? percent.doubleValue() : 0;
        if (delta == 0) {
            return BadgeBehavior.Variant.OUTLINE;
        }
        return (delta > 0) == higherIsBetter ? BadgeBehavior.Variant.SUCCESS : BadgeBehavior.Variant.DESTRUCTIVE;
    }

    private String formattedChange() {
        Number percent = changeValue();
        if (percent == null) {
            return null;
        }
        NumberFormat format = NumberFormat.getPercentInstance(getLocale());
        format.setMaximumFractionDigits(1);
        String formatted = format.format(percent.doubleValue() / 100);
        return percent.doubleValue() > 0 ? "+" + formatted : formatted;
    }

    @SuppressWarnings("unchecked")
    private String formattedValue() {
        Object object = value.getObject();
        if (object == null) {
            return null;
        }
        if (object instanceof Number number) {
            return customFormat != null ? Objects.toString(customFormat.apply(number, getLocale()), "")
                    : valueFormat.format(number, getLocale(), currency);
        }
        return ((IConverter<Object>) getConverter(object.getClass())).convertToString(object, getLocale());
    }

    @Override
    protected void onDetach() {
        label.detach();
        value.detach();
        if (change != null) {
            change.detach();
        }
        if (trend != null) {
            trend.detach();
        }
        if (hint != null) {
            hint.detach();
        }
        super.onDetach();
    }
}
