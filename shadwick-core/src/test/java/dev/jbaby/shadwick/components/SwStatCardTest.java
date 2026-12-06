package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.CardBehavior;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.*;

/** Roadmap L1: a KPI tile with Oat's shape, Shadwick's value formats and a change shown by sign, icon and colour. */
class SwStatCardTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() { tester = new WicketTester(); }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private String html() { return tester.getLastResponseAsString(); }

    private void render(SwStatCard card) {
        tester.startComponentInPage(card, Markup.of("<article wicket:id='stat'></article>"));
    }

    private TagTester byClass(String cssClass) {
        return TagTester.createTagByAttribute(html(), "class", cssClass);
    }

    @Test
    void aCardWithALabelAndAGroupedNumber() {
        render(new SwStatCard("stat", "Open tickets", Model.of(48250)));
        TagTester card = tester.getTagByWicketId("stat");
        assertThat(card.getName()).isEqualTo("article");
        assertThat(card.getAttribute("class")).isEqualTo("sw-card sw-stat-card");
        assertThat(card.getChild("class", "sw-card-header")).isNotNull();
        TagTester label = tester.getTagByWicketId("label");
        assertThat(label.getName()).isEqualTo("p");
        assertThat(label.getValue()).isEqualTo("Open tickets");
        assertThat(tester.getTagByWicketId("value").getValue()).isEqualTo("48,250");
        // No change, trend or hint: none of their markup
        assertThat(html()).doesNotContain("sw-badge", "sw-sparkline", "sw-stat-card-hint");
    }

    @Test
    void numbersFollowTheValueFormatAndTheLocale() {
        tester.getSession().setLocale(Locale.GERMANY);
        SwStatCard card = new SwStatCard("stat", "Revenue", Model.of(new BigDecimal("48250.5")));
        render(card);
        assertThat(tester.getTagByWicketId("value").getValue()).isEqualTo("48.250,5");

        render(card.setCurrency(Currency.getInstance("EUR")));
        assertThat(tester.getTagByWicketId("value").getValue()).isEqualTo("48.250,50\u00a0€");

        render(card.setValueFormat(ValueFormat.COMPACT));
        assertThat(tester.getTagByWicketId("value").getValue()).isEqualTo(ValueFormat.COMPACT.format(48250.5, Locale.GERMANY, null))
                .isNotEqualTo("48.250,5");

        render(card.setValueFormat((number, locale) -> number.intValue() + " Stück"));
        assertThat(tester.getTagByWicketId("value").getValue()).isEqualTo("48250 Stück");
        render(card.setValueFormat((dev.jbaby.shadwick.util.SerializableBiFunction<Number, Locale, String>) null));
        assertThat(tester.getTagByWicketId("value").getValue()).isEqualTo(ValueFormat.COMPACT.format(48250.5, Locale.GERMANY, null));
    }

    @Test
    void theSharedValueFormatsOnTheirOwn() {
        assertThat(ValueFormat.NUMBER.format(1234.567, Locale.US, null)).isEqualTo("1,234.57");
        assertThat(ValueFormat.INTEGER.format(1234.567, Locale.US, null)).isEqualTo("1,235");
        assertThat(ValueFormat.PERCENT.format(0.125, Locale.US, null)).isEqualTo("12.5%");
        assertThat(ValueFormat.CURRENCY.format(5, Locale.US, Currency.getInstance("JPY"))).isEqualTo("¥5");
        assertThat(ValueFormat.NUMBER.format(null, Locale.US, null)).isEmpty();
        assertThatIllegalStateException().isThrownBy(() -> ValueFormat.CURRENCY.format(5, Locale.US, null));
    }

    @Test
    void otherValuesGoThroughTheConverterAndTextIsEscaped() {
        render(new SwStatCard("stat", "Response", Model.of("1h <12m>")));
        assertThat(tester.getTagByWicketId("value").getValue()).isEqualTo("1h &lt;12m&gt;");
        render(new SwStatCard("stat", "Since", Model.of(LocalDate.of(2026, 12, 4))));
        assertThat(tester.getTagByWicketId("value").getValue()).isNotBlank().contains("26");
        render(new SwStatCard("stat", "Nothing yet", Model.of((Integer) null)));
        assertThat(tester.getTagByWicketId("value").getValue()).isEmpty();
    }

    @Test
    void aRiseShowsItsSignAndRisingIconInTheSuccessColour() {
        render(new SwStatCard("stat", "Revenue", Model.of(10)).setChange(Model.of(12.5)));
        TagTester change = byClass("sw-card-action sw-stat-card-change sw-badge");
        assertThat(change.getAttribute("data-variant")).isEqualTo("success");
        assertThat(change.getAttribute("data-trend")).isEqualTo("up");
        assertThat(tester.getTagByWicketId("percent").getValue()).isEqualTo("+12.5%");
        TagTester icon = tester.getTagByWicketId("icon");
        assertThat(icon.getAttribute("aria-hidden")).isEqualTo("true");
        assertThat(icon.getAttribute("data-icon")).isEqualTo("inline-start");
        assertThat(icon.getValue()).isEqualTo(svgShapesOf("trending-up"));
    }

    @Test
    void aChangeInTheBadDirectionTurnsDestructive() {
        IModel<Double> change = Model.of(-3.25);
        SwStatCard revenue = new SwStatCard("stat", "Revenue", Model.of(10)).setChange(change);
        render(revenue);
        TagTester badge = byClass("sw-card-action sw-stat-card-change sw-badge");
        assertThat(badge.getAttribute("data-variant")).isEqualTo("destructive");
        assertThat(badge.getAttribute("data-trend")).isEqualTo("down");
        assertThat(tester.getTagByWicketId("percent").getValue()).isEqualTo("-3.2%");
        assertThat(tester.getTagByWicketId("icon").getValue()).isEqualTo(svgShapesOf("trending-down"));

        // For costs a fall is good and a rise is bad
        SwStatCard costs = new SwStatCard("stat", "Costs", Model.of(10)).setChange(change, false);
        render(costs);
        assertThat(byClass("sw-card-action sw-stat-card-change sw-badge").getAttribute("data-variant")).isEqualTo("success");
        change.setObject(4.0);
        render(costs);
        assertThat(byClass("sw-card-action sw-stat-card-change sw-badge").getAttribute("data-variant")).isEqualTo("destructive");
        assertThat(tester.getTagByWicketId("percent").getValue()).isEqualTo("+4%");
    }

    @Test
    void noChangeIsNeutralWithoutAnIconAndAMissingOneHidesTheBadge() {
        IModel<Integer> change = Model.of(0);
        SwStatCard card = new SwStatCard("stat", "Revenue", Model.of(10)).setChange(change, false);
        render(card);
        TagTester badge = byClass("sw-card-action sw-stat-card-change sw-badge");
        assertThat(badge.getAttribute("data-variant")).isEqualTo("outline");
        assertThat(badge.getAttribute("data-trend")).isEqualTo("flat");
        assertThat(tester.getTagByWicketId("percent").getValue()).isEqualTo("0%");
        assertThat(html()).doesNotContain("<svg");

        change.setObject(null);
        render(card);
        assertThat(html()).doesNotContain("sw-badge");
    }

    @Test
    void theChangeIsLocalized() {
        tester.getSession().setLocale(Locale.GERMANY);
        render(new SwStatCard("stat", "Umsatz", Model.of(10)).setChange(Model.of(12.5)));
        assertThat(tester.getTagByWicketId("percent").getValue()).isEqualTo("+12,5 %");
    }

    @Test
    void aTrendNeedsTwoValues() {
        IModel<List<Integer>> history = Model.ofList(List.of(3, 5, 4, 8));
        SwStatCard card = new SwStatCard("stat", "Visitors", Model.of(8)).setTrend(history);
        render(card);
        TagTester trend = byClass("sw-card-content sw-stat-card-trend");
        assertThat(trend).isNotNull();
        assertThat(trend.getValue()).contains("sw-sparkline", "aria-hidden=\"true\"");

        history.setObject(List.of(8));
        render(card);
        assertThat(html()).doesNotContain("sw-stat-card-trend");
        render(card.setTrend(null));
        assertThat(html()).doesNotContain("sw-stat-card-trend");
    }

    @Test
    void theHintAndTheTagsOwnContentGoInTheFooter() {
        tester.startComponentInPage(new SwStatCard("stat", "Revenue", Model.of(10)).setHint("vs. last month"),
                Markup.of("<article wicket:id='stat'><a href='/reports'>View report</a></article>"));
        TagTester footer = byClass("sw-card-footer sw-stat-card-footer");
        assertThat(footer.getValue()).contains("vs. last month", "<a href='/reports'>View report</a>");
        assertThat(footer.getValue().indexOf("vs. last month")).isLessThan(footer.getValue().indexOf("View report"));

        // Without a hint or content the footer is empty, so the stylesheet hides it
        tester.getApplication().getMarkupSettings().setStripWicketTags(true);
        render(new SwStatCard("stat", "Revenue", Model.of(10)).setHint((String) null));
        assertThat(html()).contains("<div class=\"sw-card-footer sw-stat-card-footer\"></div>");
    }

    @Test
    void theLabelCanBeAHeading() {
        SwStatCard card = new SwStatCard("stat", Model.of("Revenue"), Model.of(10)).setHeadingLevel(2);
        render(card);
        assertThat(tester.getTagByWicketId("label").getName()).isEqualTo("h2");
        render(card.setHeadingLevel(null));
        assertThat(tester.getTagByWicketId("label").getName()).isEqualTo("p");
        assertThatIllegalArgumentException().isThrownBy(() -> card.setHeadingLevel(7));
        assertThatIllegalArgumentException().isThrownBy(() -> card.setHeadingLevel(0));
    }

    @Test
    void aSmallCard() {
        render(new SwStatCard("stat", "Revenue", Model.of(10)).setSize(CardBehavior.Size.SMALL));
        assertThat(tester.getTagByWicketId("stat").getAttribute("data-size")).isEqualTo("sm");
    }

    @Test
    void requiredArguments() {
        assertThatNullPointerException().isThrownBy(() -> new SwStatCard("stat", Model.of("Revenue"), null));
        assertThatNullPointerException().isThrownBy(() -> new SwStatCard("stat", (IModel<String>) null, Model.of(1)));
        SwStatCard card = new SwStatCard("stat", "Revenue", Model.of(1));
        assertThatNullPointerException().isThrownBy(() -> card.setValueFormat((ValueFormat) null));
        assertThatNullPointerException().isThrownBy(() -> card.setCurrency(null));
    }

    /** A dashboard page whose figures come from detachable models, for serialization and detach checks. */
    public static class DashboardPage extends WebPage implements IMarkupResourceStreamProvider {
        static int detached;
        public DashboardPage() {
            add(new SwStatCard("revenue", "Revenue", new Counting<>(48250))
                    .setCurrency(Currency.getInstance("USD"))
                    .setChange(new Counting<>(12.5))
                    .setTrend(new Counting<>(new java.util.ArrayList<>(List.of(1, 3, 2))))
                    .setHint(new Counting<>("vs. last month")));
        }
        @Override public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><article wicket:id='revenue'></article></body></html>");
        }
    }

    /** A model that counts its detaches. */
    static class Counting<T extends Serializable> extends Model<T> {
        Counting(T value) { super(value); }
        @Override public void detach() { DashboardPage.detached++; }
    }

    @Test
    void aDashboardDetachesItsModelsAndSurvivesSerialization() {
        DashboardPage.detached = 0;
        tester.startPage(DashboardPage.class);
        assertThat(DashboardPage.detached).isGreaterThanOrEqualTo(4);
        assertThat(tester.getTagByWicketId("value").getValue()).isEqualTo("$48,250.00");
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        var restored = (DashboardPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage()));
        tester.startPage(restored);
        assertThat(tester.getTagByWicketId("percent").getValue()).isEqualTo("+12.5%");
    }

    private static String svgShapesOf(String name) {
        String markup = SwIcon.decorativeMarkup(name);
        return markup.substring(markup.indexOf('>') + 1, markup.lastIndexOf("</svg>"));
    }

    static int reads;

    @Test
    void readsItsChangeTrendAndHintOncePerRequest() {
        reads = 0;
        render(new SwStatCard("stat", "Revenue", Model.of(48250))
                .setChange((IModel<Double>) () -> { reads++; return 12.5; })
                .setTrend((IModel<List<Integer>>) () -> { reads++; return List.of(1, 2, 3); })
                .setHint((IModel<String>) () -> { reads++; return "vs. last month"; }));
        assertThat(tester.getTagByWicketId("percent").getValue()).isEqualTo("+12.5%");
        assertThat(reads).isEqualTo(3);
    }
}
