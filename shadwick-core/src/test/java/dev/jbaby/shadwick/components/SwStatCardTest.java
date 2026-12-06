package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.CardBehavior;
import dev.jbaby.shadwick.util.SerializableBiFunction;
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
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Roadmap L1: a KPI tile with Oat's shape, Shadwick's value formats and a change shown by sign, icon and colour. */
class SwStatCardTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private void render(SwStatCard card) {
        tester.startComponentInPage(card, Markup.of("<article wicket:id='stat'></article>"));
    }

    private TagTester byClass(String cssClass) {
        return TagTester.createTagByAttribute(html(), "class", cssClass);
    }

    private String value() {
        return tester.getTagByWicketId("value").getValue();
    }

    private String percent() {
        return tester.getTagByWicketId("percent").getValue();
    }

    private TagTester changeBadge() {
        return byClass("sw-card-action sw-stat-card-change sw-badge");
    }

    private static SwStatCard revenue() {
        return new SwStatCard("stat", "Revenue", Model.of(new BigDecimal("48250.5")));
    }

    /** A model of this value that counts its reads in reads[0]. */
    private static <T> IModel<T> counted(int[] reads, T value) {
        return () -> {
            reads[0]++;
            return value;
        };
    }

    private static String svgShapesOf(String name) {
        String markup = SwIcon.decorativeMarkup(name);
        return markup.substring(markup.indexOf('>') + 1, markup.lastIndexOf("</svg>"));
    }

    /** A dashboard page whose figures come from detachable models, for serialization and detach checks. */
    public static class DashboardPage extends WebPage implements IMarkupResourceStreamProvider {
        static int detached;

        public DashboardPage() {
            add(new SwStatCard("revenue", "Revenue", new Counting<>(48250))
                    .setCurrency(Currency.getInstance("USD"))
                    .setChange(new Counting<>(12.5))
                    .setTrend(new Counting<>(new ArrayList<>(List.of(1, 3, 2))))
                    .setHint(new Counting<>("vs. last month")));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><article wicket:id='revenue'></article></body></html>");
        }
    }

    /** A model that counts its detaches. */
    static class Counting<T extends Serializable> extends Model<T> {
        Counting(T value) {
            super(value);
        }

        @Override
        public void detach() {
            DashboardPage.detached++;
        }
    }

    @Test
    void givenALabelAndANumber_whenTheCardRenders_thenItIsACardArticleWithAHeaderLabelAndTheGroupedNumber() {
        // given
        SwStatCard card = new SwStatCard("stat", "Open tickets", Model.of(48250));

        // when
        render(card);

        // then
        TagTester stat = tester.getTagByWicketId("stat");
        assertThat(stat.getName()).isEqualTo("article");
        assertThat(stat.getAttribute("class")).isEqualTo("sw-card sw-stat-card");
        assertThat(stat.getChild("class", "sw-card-header")).isNotNull();
        TagTester label = tester.getTagByWicketId("label");
        assertThat(label.getName()).isEqualTo("p");
        assertThat(label.getValue()).isEqualTo("Open tickets");
        assertThat(value()).isEqualTo("48,250");
    }

    @Test
    void givenNoChangeTrendOrHint_whenTheCardRenders_thenItHasNoneOfTheirMarkup() {
        // given
        SwStatCard card = new SwStatCard("stat", "Open tickets", Model.of(48250));

        // when
        render(card);

        // then
        assertThat(html()).doesNotContain("sw-badge", "sw-sparkline", "sw-stat-card-hint");
    }

    @Test
    void givenAGermanSession_whenADecimalRenders_thenItIsFormattedInGerman() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        render(revenue());

        // then
        assertThat(value()).isEqualTo("48.250,5");
    }

    @Test
    void givenAGermanSessionAndEuros_whenTheValueRenders_thenItIsAGermanEuroAmount() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        render(revenue().setCurrency(Currency.getInstance("EUR")));

        // then
        assertThat(value()).isEqualTo("48.250,50\u00a0€");
    }

    @Test
    void givenAGermanSessionAndTheCompactFormat_whenTheValueRenders_thenItIsCompactGerman() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        render(revenue().setCurrency(Currency.getInstance("EUR")).setValueFormat(ValueFormat.COMPACT));

        // then
        assertThat(value()).isEqualTo(ValueFormat.COMPACT.format(48250.5, Locale.GERMANY, null)).isNotEqualTo("48.250,5");
    }

    @Test
    void givenTheApplicationsOwnFormat_whenTheValueRenders_thenItUsesIt() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        render(revenue().setValueFormat(ValueFormat.COMPACT).setValueFormat((number, locale) -> number.intValue() + " Stück"));

        // then
        assertThat(value()).isEqualTo("48250 Stück");
    }

    @Test
    void givenTheApplicationsOwnFormatRemovedAgain_whenTheValueRenders_thenTheEarlierValueFormatApplies() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);
        SwStatCard card = revenue().setValueFormat(ValueFormat.COMPACT).setValueFormat((number, locale) -> number.intValue() + " Stück");

        // when
        render(card.setValueFormat((SerializableBiFunction<Number, Locale, String>) null));

        // then
        assertThat(value()).isEqualTo(ValueFormat.COMPACT.format(48250.5, Locale.GERMANY, null));
    }

    @Test
    void whenTheSharedValueFormatsFormatAlone_thenTheyRoundGroupAndAddSymbols() {
        // when / then
        assertThat(ValueFormat.NUMBER.format(1234.567, Locale.US, null)).isEqualTo("1,234.57");
        assertThat(ValueFormat.INTEGER.format(1234.567, Locale.US, null)).isEqualTo("1,235");
        assertThat(ValueFormat.PERCENT.format(0.125, Locale.US, null)).isEqualTo("12.5%");
        assertThat(ValueFormat.CURRENCY.format(5, Locale.US, Currency.getInstance("JPY"))).isEqualTo("¥5");
        assertThat(ValueFormat.NUMBER.format(null, Locale.US, null)).isEmpty();
    }

    @Test
    void whenTheCurrencyFormatHasNoCurrency_thenItFails() {
        // when / then
        assertThatIllegalStateException().isThrownBy(() -> ValueFormat.CURRENCY.format(5, Locale.US, null));
    }

    @Test
    void givenTextWithMarkupCharacters_whenTheCardRenders_thenItIsEscaped() {
        // given
        SwStatCard card = new SwStatCard("stat", "Response", Model.of("1h <12m>"));

        // when
        render(card);

        // then
        assertThat(value()).isEqualTo("1h &lt;12m&gt;");
    }

    @Test
    void givenADate_whenTheCardRenders_thenWicketsConverterFormatsIt() {
        // given
        SwStatCard card = new SwStatCard("stat", "Since", Model.of(LocalDate.of(2026, 12, 4)));

        // when
        render(card);

        // then
        assertThat(value()).isNotBlank().contains("26");
    }

    @Test
    void givenNoValue_whenTheCardRenders_thenTheValueIsEmpty() {
        // given
        SwStatCard card = new SwStatCard("stat", "Nothing yet", Model.of((Integer) null));

        // when
        render(card);

        // then
        assertThat(value()).isEmpty();
    }

    @Test
    void givenARise_whenTheCardRenders_thenTheChangeShowsItsSignAndARisingIconInTheSuccessColour() {
        // given
        SwStatCard card = new SwStatCard("stat", "Revenue", Model.of(10)).setChange(Model.of(12.5));

        // when
        render(card);

        // then
        assertThat(changeBadge().getAttribute("data-variant")).isEqualTo("success");
        assertThat(changeBadge().getAttribute("data-trend")).isEqualTo("up");
        assertThat(percent()).isEqualTo("+12.5%");
        TagTester icon = tester.getTagByWicketId("icon");
        assertThat(icon.getAttribute("aria-hidden")).isEqualTo("true");
        assertThat(icon.getAttribute("data-icon")).isEqualTo("inline-start");
        assertThat(icon.getValue()).isEqualTo(svgShapesOf("trending-up"));
    }

    @Test
    void givenAFall_whenTheCardRenders_thenTheChangeIsDestructiveWithAFallingIcon() {
        // given
        SwStatCard card = new SwStatCard("stat", "Revenue", Model.of(10)).setChange(Model.of(-3.25));

        // when
        render(card);

        // then
        assertThat(changeBadge().getAttribute("data-variant")).isEqualTo("destructive");
        assertThat(changeBadge().getAttribute("data-trend")).isEqualTo("down");
        assertThat(percent()).isEqualTo("-3.2%");
        assertThat(tester.getTagByWicketId("icon").getValue()).isEqualTo(svgShapesOf("trending-down"));
    }

    @Test
    void givenAFallInCosts_whenTheCardRenders_thenTheChangeIsInTheSuccessColour() {
        // given
        SwStatCard costs = new SwStatCard("stat", "Costs", Model.of(10)).setChange(Model.of(-3.25), false);

        // when
        render(costs);

        // then
        assertThat(changeBadge().getAttribute("data-variant")).isEqualTo("success");
    }

    @Test
    void givenARiseInCosts_whenTheCardRenders_thenTheChangeIsDestructive() {
        // given
        SwStatCard costs = new SwStatCard("stat", "Costs", Model.of(10)).setChange(Model.of(4.0), false);

        // when
        render(costs);

        // then
        assertThat(changeBadge().getAttribute("data-variant")).isEqualTo("destructive");
        assertThat(percent()).isEqualTo("+4%");
    }

    @Test
    void givenNoChange_whenTheCardRenders_thenTheChangeIsNeutralWithoutIcon() {
        // given
        SwStatCard card = new SwStatCard("stat", "Revenue", Model.of(10)).setChange(Model.of(0), false);

        // when
        render(card);

        // then
        assertThat(changeBadge().getAttribute("data-variant")).isEqualTo("outline");
        assertThat(changeBadge().getAttribute("data-trend")).isEqualTo("flat");
        assertThat(percent()).isEqualTo("0%");
        assertThat(html()).doesNotContain("<svg");
    }

    @Test
    void givenAMissingChange_whenTheCardRenders_thenThereIsNoBadge() {
        // given
        SwStatCard card = new SwStatCard("stat", "Revenue", Model.of(10)).setChange(Model.of((Integer) null), false);

        // when
        render(card);

        // then
        assertThat(html()).doesNotContain("sw-badge");
    }

    @Test
    void givenAGermanSession_whenAChangeRenders_thenItIsAGermanPercentage() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        render(new SwStatCard("stat", "Umsatz", Model.of(10)).setChange(Model.of(12.5)));

        // then
        assertThat(percent()).isEqualTo("+12,5 %");
    }

    @Test
    void givenATrendOfFourValues_whenTheCardRenders_thenItHasADecorativeSparkline() {
        // given
        SwStatCard card = new SwStatCard("stat", "Visitors", Model.of(8)).setTrend(Model.ofList(List.of(3, 5, 4, 8)));

        // when
        render(card);

        // then
        TagTester trend = byClass("sw-card-content sw-stat-card-trend");
        assertThat(trend).isNotNull();
        assertThat(trend.getValue()).contains("sw-sparkline", "aria-hidden=\"true\"");
    }

    @Test
    void givenATrendOfOneValue_whenTheCardRenders_thenItHasNoTrend() {
        // given
        SwStatCard card = new SwStatCard("stat", "Visitors", Model.of(8)).setTrend(Model.ofList(List.of(8)));

        // when
        render(card);

        // then
        assertThat(html()).doesNotContain("sw-stat-card-trend");
    }

    @Test
    void givenTheTrendRemovedAgain_whenTheCardRenders_thenItHasNoTrend() {
        // given
        SwStatCard card = new SwStatCard("stat", "Visitors", Model.of(8)).setTrend(Model.ofList(List.of(3, 5, 4, 8))).setTrend(null);

        // when
        render(card);

        // then
        assertThat(html()).doesNotContain("sw-stat-card-trend");
    }

    @Test
    void givenAHintAndContentInTheTag_whenTheCardRenders_thenBothGoInTheFooterHintFirst() {
        // given
        SwStatCard card = new SwStatCard("stat", "Revenue", Model.of(10)).setHint("vs. last month");

        // when
        tester.startComponentInPage(card, Markup.of("<article wicket:id='stat'><a href='/reports'>View report</a></article>"));

        // then
        TagTester footer = byClass("sw-card-footer sw-stat-card-footer");
        assertThat(footer.getValue()).contains("vs. last month", "<a href='/reports'>View report</a>");
        assertThat(footer.getValue().indexOf("vs. last month")).isLessThan(footer.getValue().indexOf("View report"));
    }

    @Test
    void givenNoHintOrContent_whenTheCardRendersWithoutWicketTags_thenTheFooterIsEmptySoTheStylesheetHidesIt() {
        // given
        tester.getApplication().getMarkupSettings().setStripWicketTags(true);

        // when
        render(new SwStatCard("stat", "Revenue", Model.of(10)).setHint((String) null));

        // then
        assertThat(html()).contains("<div class=\"sw-card-footer sw-stat-card-footer\"></div>");
    }

    @Test
    void givenAHeadingLevel_whenTheCardRenders_thenTheLabelIsAHeadingOfThatLevel() {
        // given
        SwStatCard card = new SwStatCard("stat", Model.of("Revenue"), Model.of(10)).setHeadingLevel(2);

        // when
        render(card);

        // then
        assertThat(tester.getTagByWicketId("label").getName()).isEqualTo("h2");
    }

    @Test
    void givenTheHeadingLevelRemovedAgain_whenTheCardRenders_thenTheLabelIsAParagraph() {
        // given
        SwStatCard card = new SwStatCard("stat", Model.of("Revenue"), Model.of(10)).setHeadingLevel(2).setHeadingLevel(null);

        // when
        render(card);

        // then
        assertThat(tester.getTagByWicketId("label").getName()).isEqualTo("p");
    }

    @Test
    void givenACard_whenTheHeadingLevelIsOutsideOneToSix_thenItIsRefused() {
        // given
        SwStatCard card = new SwStatCard("stat", Model.of("Revenue"), Model.of(10));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> card.setHeadingLevel(7));
        assertThatIllegalArgumentException().isThrownBy(() -> card.setHeadingLevel(0));
    }

    @Test
    void givenTheSmallSize_whenTheCardRenders_thenItIsSmall() {
        // given
        SwStatCard card = new SwStatCard("stat", "Revenue", Model.of(10)).setSize(CardBehavior.Size.SMALL);

        // when
        render(card);

        // then
        assertThat(tester.getTagByWicketId("stat").getAttribute("data-size")).isEqualTo("sm");
    }

    @Test
    void whenACardHasNoValueOrLabelModel_thenItIsRefused() {
        // when / then
        assertThatNullPointerException().isThrownBy(() -> new SwStatCard("stat", Model.of("Revenue"), null));
        assertThatNullPointerException().isThrownBy(() -> new SwStatCard("stat", (IModel<String>) null, Model.of(1)));
    }

    @Test
    void givenACard_whenANullValueFormatOrCurrencyIsSet_thenItIsRefused() {
        // given
        SwStatCard card = new SwStatCard("stat", "Revenue", Model.of(1));

        // when / then
        assertThatNullPointerException().isThrownBy(() -> card.setValueFormat((ValueFormat) null));
        assertThatNullPointerException().isThrownBy(() -> card.setCurrency(null));
    }

    @Test
    void givenADashboardOfModels_whenItRenders_thenItShowsTheAmountAndDetachesEveryModel() {
        // given
        DashboardPage.detached = 0;

        // when
        tester.startPage(DashboardPage.class);

        // then
        assertThat(DashboardPage.detached).isGreaterThanOrEqualTo(4);
        assertThat(value()).isEqualTo("$48,250.00");
    }

    @Test
    void givenARestoredDashboard_whenItRenders_thenItShowsTheChange() {
        // given
        tester.startPage(DashboardPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        var restored = (DashboardPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage()));

        // when
        tester.startPage(restored);

        // then
        assertThat(percent()).isEqualTo("+12.5%");
    }

    @Test
    void givenChangeTrendAndHintModels_whenTheCardRenders_thenEachIsReadOnce() {
        // given
        int[] reads = {0};
        SwStatCard card = new SwStatCard("stat", "Revenue", Model.of(48250))
                .setChange(counted(reads, 12.5))
                .setTrend(counted(reads, List.of(1, 2, 3)))
                .setHint(counted(reads, "vs. last month"));

        // when
        render(card);

        // then
        assertThat(percent()).isEqualTo("+12.5%");
        assertThat(reads[0]).isEqualTo(3);
    }
}
