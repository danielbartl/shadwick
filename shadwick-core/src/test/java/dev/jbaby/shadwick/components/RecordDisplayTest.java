package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.TimelineEventBehavior;
import org.apache.wicket.Component;
import org.apache.wicket.ConverterLocator;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.convert.IConverter;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

class RecordDisplayTest {
    private WicketTester tester;
    private TimeZone serverZone;

    @BeforeEach
    void start() {
        serverZone = TimeZone.getDefault();
        tester = new WicketTester();
        tester.getSession().setLocale(Locale.US);
    }

    @AfterEach
    void stop() {
        tester.destroy();
        TimeZone.setDefault(serverZone);
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> tags(String id) {
        return TagTester.createTagsByAttribute(html(), "wicket:id", id, false);
    }

    private List<String> values(String id) {
        return tags(id).stream().map(TagTester::getValue).toList();
    }

    private static String normalized(String value) {
        return value.replace('\u202f', ' ').replace('\u00a0', ' ');
    }

    private void renderList(SwDescriptionList details) {
        tester.startComponentInPage(details, Markup.of("<dl wicket:id='details'></dl>"));
    }

    private void renderTimeline(TemporalAccessor when) {
        tester.startComponentInPage(new SwTimeline<>("timeline", Model.ofList(List.of("Event")), event -> event, event -> when));
    }

    private void refresh() {
        tester.clickLink("refresh");
    }

    @SuppressWarnings("unchecked")
    private <T extends WebPage> T restore(T page) {
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        return (T) serializer.deserialize(serializer.serialize(page));
    }

    /** A value model counting its reads in counts[0] and detaches in counts[1]. */
    private static IModel<BigDecimal> countingAmount(int[] counts) {
        return new IModel<>() {
            @Override
            public BigDecimal getObject() {
                counts[0]++;
                return new BigDecimal("42.12345");
            }

            @Override
            public void detach() {
                counts[1]++;
            }
        };
    }

    /** Events One and Two counting the list's reads and detaches in counts[0..1] and each extractor's calls in counts[2..3]. */
    private static SwTimeline<String> countingTimeline(int[] counts) {
        IModel<List<String>> events = new IModel<>() {
            @Override
            public List<String> getObject() {
                counts[0]++;
                return List.of("One", "Two");
            }

            @Override
            public void detach() {
                counts[1]++;
            }
        };
        return new SwTimeline<>("timeline", events, event -> {
            counts[2]++;
            return event;
        }, event -> {
            counts[3]++;
            return LocalDate.of(2026, 11, 8);
        });
    }

    private void registerAccountCodes() {
        ((ConverterLocator) tester.getApplication().getConverterLocator()).set(AccountCode.class, new IConverter<AccountCode>() {
            @Override
            public AccountCode convertToObject(String value, Locale locale) {
                return new AccountCode(value);
            }

            @Override
            public String convertToString(AccountCode value, Locale locale) {
                return "Account " + value.value();
            }
        });
    }

    public static class Customer implements Serializable {
        public String name = "Fern <Field>";
        public String vatId;
        public LocalDate since = LocalDate.of(2019, 3, 1);
        public BigDecimal total = new BigDecimal("1234.56789");
    }

    /** A customer's properties, a blank, an unsafe and a component value; the refresh button re-renders the list. */
    public static class DetailsPage extends WebPage implements IMarkupResourceStreamProvider {
        final Model<Customer> record = Model.of(new Customer());
        final SwDescriptionList details = new SwDescriptionList("details", record)
                .addProperty("name").addProperty("vatId").addProperty("since").addProperty("total")
                .addItem("Blank", Model.of(" \n ")).addItem("Unsafe <label>", Model.of("<script>alert(1)</script>"))
                .addItem(Model.of("Status"), id -> new SwBadge(id, "Active"));

        public DetailsPage() {
            add(details, SwButton.onClick("refresh", "Refresh", target -> target.add(details)));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer c, Class<?> type) {
            return new StringResourceStream("<html><body><dl wicket:id='details'></dl><button wicket:id='refresh'></button></body></html>");
        }
    }

    record Event(String title, LocalDateTime at, String detail, TimelineEventBehavior.Variant variant) implements Serializable {
    }

    /** Three events, the last without time and with a blank detail; the refresh button re-renders the timeline. */
    public static class HistoryPage extends WebPage implements IMarkupResourceStreamProvider {
        final IModel<List<Event>> events = Model.ofList(new ArrayList<>(List.of(
                new Event("Invoice <sent>", LocalDateTime.of(2026, 10, 1, 9, 30), "By <Jordan>", null),
                new Event("Payment received", LocalDateTime.of(2026, 10, 9, 14, 5), null, TimelineEventBehavior.Variant.SECONDARY),
                new Event("Delivery failed", null, "  ", TimelineEventBehavior.Variant.DESTRUCTIVE))));
        final SwTimeline<Event> timeline = new SwTimeline<>("timeline", events, Event::title, Event::at)
                .setDescription(Event::detail).setVariant(Event::variant);

        public HistoryPage() {
            add(timeline, SwButton.onClick("refresh", "Refresh", target -> target.add(timeline)));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer c, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='timeline'></div><button wicket:id='refresh'></button></body></html>");
        }
    }

    record AccountCode(String value) implements Serializable {
    }

    /** A time the HTML time element can't express and that isn't serializable. */
    static class UnserializedTime implements TemporalAccessor {
        @Override
        public boolean isSupported(TemporalField field) {
            return false;
        }

        @Override
        public long getLong(TemporalField field) {
            throw new UnsupportedTemporalTypeException("Unknown field");
        }

        @Override
        public String toString() {
            return "Unspecified <time>";
        }
    }

    public static class UnserializedTimePage extends WebPage implements IMarkupResourceStreamProvider {
        public UnserializedTimePage() {
            add(new SwTimeline<>("timeline", Model.ofList(List.of("Note")), event -> event, event -> new UnserializedTime()));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='timeline'></div></body></html>");
        }
    }

    static Stream<Arguments> timestamps() {
        return Stream.of(
                Arguments.of(LocalDate.of(2026, 11, 8), "2026-11-08"),
                Arguments.of(LocalTime.of(9, 30, 1, 123456789), "09:30:01.123"),
                Arguments.of(LocalDateTime.of(2026, 11, 8, 9, 30, 1, 123456789), "2026-11-08T09:30:01.123"),
                Arguments.of(Instant.parse("2026-11-08T09:30:01.123456789Z"), "2026-11-08T09:30:01.123Z"),
                Arguments.of(ZonedDateTime.of(2026, 11, 8, 9, 30, 0, 0, ZoneId.of("Europe/Berlin")), "2026-11-08T09:30+01:00"),
                Arguments.of(YearMonth.of(2026, 11), "2026-11"), Arguments.of(MonthDay.of(2, 29), "02-29"));
    }

    static Stream<TemporalAccessor> unsupportedTimes() {
        return Stream.of(Year.of(2026), LocalDate.of(0, 1, 1), Instant.MAX,
                OffsetTime.of(9, 30, 0, 0, ZoneOffset.ofHours(1)), OffsetDateTime.of(1900, 1, 1, 9, 30, 0, 0, ZoneOffset.ofTotalSeconds(3601)));
    }

    @Test
    void whenTheDescriptionListRenders_thenItIsANativeListOfTermsAndValues() {
        // when
        tester.startPage(DetailsPage.class);

        // then
        assertThat(tester.getTagByWicketId("details").getName()).isEqualTo("dl");
        assertThat(tester.getTagByWicketId("details").getAttribute("class")).contains("sw-description-list");
        assertThat(tags("term")).allMatch(term -> term.getName().equals("dt"));
    }

    @Test
    void givenPropertiesAndItems_whenTheDescriptionListRenders_thenTermsComeFromResourcesOrTheirNamesAndAreEscaped() {
        // given
        var page = new DetailsPage();

        // when
        tester.startPage(page);

        // then
        assertThat(values("term")).containsExactly("Customer name", "vatId", "Customer since", "total", "Blank", "Unsafe &lt;label&gt;", "Status");
    }

    @Test
    void givenEmptyBlankUnsafeAndComponentValues_whenTheDescriptionListRenders_thenTheyAreFormattedEscapedOrADash() {
        // given
        var page = new DetailsPage();

        // when
        tester.startPage(page);

        // then
        assertThat(values("value")).containsExactly("Fern &lt;Field&gt;", "—", "Mar 1, 2019", "1,234.56789", "—", "&lt;script&gt;alert(1)&lt;/script&gt;", "Active");
        assertThat(html()).doesNotContain("<script>alert(1)", "style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @Test
    void givenANewRecordAndAGermanSession_whenTheListIsRefreshedOverAjax_thenItShowsTheNewValuesInGerman() {
        // given
        var page = tester.startPage(DetailsPage.class);
        var replacement = new Customer();
        replacement.name = "New customer";
        replacement.total = new BigDecimal("9876.54321");
        page.record.setObject(replacement);
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        refresh();

        // then
        assertThat(values("term")).startsWith("Kundenname");
        assertThat(values("value")).contains("New customer", "9.876,54321", "01.03.2019");
    }

    @Test
    void givenAValueModel_whenTheListRenders_thenItIsReadOnceAndDetached() {
        // given
        int[] counts = {0, 0};

        // when
        renderList(new SwDescriptionList("details").addItem("Amount", countingAmount(counts)));

        // then
        assertThat(counts).containsExactly(1, 1);
    }

    @Test
    void givenAValueModelWhoseRowIsHidden_whenTheListRendersAgain_thenItIsDetachedWithoutBeingRead() {
        // given
        int[] counts = {0, 0};
        var details = new SwDescriptionList("details").addItem("Amount", countingAmount(counts));
        renderList(details);
        details.get("items:1").setVisible(false);

        // when
        tester.startPage(tester.getLastRenderedPage());

        // then
        assertThat(counts[0]).isEqualTo(1);
        assertThat(counts[1]).isEqualTo(2);
    }

    @Test
    void givenADescriptionList_whenAnItemFactoryReturnsAnotherIdOrNothing_thenItIsRefused() {
        // given
        var details = new SwDescriptionList("details");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> details.addItem(Model.of("Name"), id -> new Label("wrong", "Value")));
        assertThatIllegalArgumentException().isThrownBy(() -> details.addItem(Model.of("Name"), id -> (Component) null));
    }

    @Test
    void givenRefusedItems_whenAValidItemIsAddedAndTheListRenders_thenOnlyItIsShown() {
        // given
        var details = new SwDescriptionList("details");
        catchThrowable(() -> details.addItem(Model.of("Name"), id -> new Label("wrong", "Value")));

        // when
        renderList(details.addItem("Name", Model.of("Value")));

        // then
        assertThat(values("term")).containsExactly("Name");
    }

    @Test
    void givenADescriptionListOnADiv_whenItRenders_thenItFailsAskingForADl() {
        // given
        var details = new SwDescriptionList("bad");

        // when / then
        assertThatThrownBy(() -> tester.startComponentInPage(details, Markup.of("<div wicket:id='bad'></div>"))).hasStackTraceContaining("requires a <dl>");
    }

    @Test
    void whenTheTimelineRenders_thenItIsAListOfItemsInTheGivenOrderWithEscapedTitles() {
        // when
        tester.startPage(HistoryPage.class);

        // then
        assertThat(tester.getTagByWicketId("history").getName()).isEqualTo("ol");
        assertThat(tester.getTagByWicketId("history").getAttribute("role")).isEqualTo("list");
        assertThat(tags("events")).allMatch(event -> event.getName().equals("li"));
        assertThat(values("title")).containsExactly("Invoice &lt;sent&gt;", "Payment received", "Delivery failed");
    }

    @Test
    void givenABlankDescriptionAndAnEventWithoutTime_whenTheTimelineRenders_thenNeitherIsShown() {
        // given
        var page = new HistoryPage();

        // when
        tester.startPage(page);

        // then
        assertThat(values("description")).containsExactly("By &lt;Jordan&gt;");
        assertThat(tags("time")).hasSize(2).allMatch(time -> time.getName().equals("time"));
    }

    @Test
    void givenATimedEvent_whenTheTimelineRenders_thenItsTimeIsANativeTimeWithAReadableValue() {
        // given
        var page = new HistoryPage();

        // when
        tester.startPage(page);

        // then
        assertThat(tags("time").get(0).getAttribute("datetime")).isEqualTo("2026-10-01T09:30");
        assertThat(normalized(values("time").get(0))).isEqualTo("Oct 1, 2026, 9:30 AM");
    }

    @Test
    void givenVariants_whenTheTimelineRenders_thenEachEventHasItsVariant() {
        // given
        var page = new HistoryPage();

        // when
        tester.startPage(page);

        // then
        assertThat(tags("events")).extracting(event -> event.getAttribute("data-variant")).containsExactly(null, "secondary", "destructive");
        assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @Test
    void givenReversedEvents_whenTheTimelineIsRefreshed_thenTheyAreShownInTheNewOrder() {
        // given
        var page = tester.startPage(HistoryPage.class);
        var reversed = new ArrayList<>(page.events.getObject());
        Collections.reverse(reversed);
        page.events.setObject(reversed);

        // when
        refresh();

        // then
        assertThat(values("title")).containsExactly("Delivery failed", "Payment received", "Invoice &lt;sent&gt;");
    }

    @Test
    void givenOneBareEventInsteadOfThree_whenTheTimelineIsRefreshed_thenNoStaleTimeDescriptionOrVariantIsLeft() {
        // given
        var page = tester.startPage(HistoryPage.class);
        page.events.setObject(new ArrayList<>(List.of(new Event("Only event", null, null, null))));

        // when
        refresh();

        // then
        assertThat(values("title")).containsExactly("Only event");
        assertThat(tags("time")).isEmpty();
        assertThat(tags("description")).isEmpty();
        assertThat(tags("events").get(0).getAttribute("data-variant")).isNull();
    }

    @Test
    void givenNoEvents_whenTheTimelineIsRefreshed_thenItHasNoItems() {
        // given
        var page = tester.startPage(HistoryPage.class);
        page.events.setObject(null);

        // when
        refresh();

        // then
        assertThat(tags("events")).isEmpty();
    }

    @Test
    void givenAnEmptiedTimelineWithAnEventAgain_whenItIsRefreshed_thenItShowsTheEvent() {
        // given
        var page = tester.startPage(HistoryPage.class);
        page.events.setObject(null);
        refresh();
        page.events.setObject(new ArrayList<>(List.of(new Event("Restored", null, "New detail", TimelineEventBehavior.Variant.OUTLINE))));

        // when
        refresh();

        // then
        assertThat(values("title")).containsExactly("Restored");
    }

    @Test
    void givenAnEventsModelAndExtractors_whenTheTimelineRenders_thenTheModelIsReadOnceAndDetachedAndEachExtractorCalledOncePerEvent() {
        // given
        int[] counts = {0, 0, 0, 0};

        // when
        tester.startComponentInPage(countingTimeline(counts));

        // then
        assertThat(counts).containsExactly(1, 1, 2, 2);
    }

    @Test
    void givenARenderedTimeline_whenItRendersAgain_thenEverythingIsReadOnceMore() {
        // given
        int[] counts = {0, 0, 0, 0};
        tester.startComponentInPage(countingTimeline(counts));

        // when
        tester.startPage(tester.getLastRenderedPage());

        // then
        assertThat(counts).containsExactly(2, 2, 4, 4);
    }

    @Test
    void givenARenderedTimelineHidden_whenThePageRendersAgain_thenItsModelIsOnlyDetached() {
        // given
        int[] counts = {0, 0, 0, 0};
        var timeline = countingTimeline(counts);
        tester.startComponentInPage(timeline);
        tester.startPage(tester.getLastRenderedPage());
        timeline.setVisible(false);

        // when
        tester.startPage(tester.getLastRenderedPage());

        // then
        assertThat(counts).containsExactly(2, 3, 4, 4);
    }

    @Test
    void givenANullTitleAndNoTimeExtractor_whenTheTimelineRenders_thenTheTitleIsEmptyWithoutTime() {
        // given
        var timeline = new SwTimeline<>("timeline", Model.ofList(List.of("One")), event -> null, null);

        // when
        tester.startComponentInPage(timeline);

        // then
        assertThat(values("title")).containsExactly("");
        assertThat(tags("time")).isEmpty();
        assertThat(html()).doesNotContain(">null<");
    }

    @ParameterizedTest
    @MethodSource("timestamps")
    void whenATimeTheHtmlTimeElementSupportsRenders_thenItIsANativeTimeInIsoSyntaxToTheMillisecond(TemporalAccessor when, String expected) {
        // when
        renderTimeline(when);

        // then
        assertThat(tester.getTagByWicketId("time").getAttribute("datetime")).isEqualTo(expected);
        assertThat(tester.getTagByWicketId("time").getName()).isEqualTo("time");
    }

    @ParameterizedTest
    @MethodSource("unsupportedTimes")
    void whenATimeTheHtmlTimeElementCantExpressRenders_thenItIsAReadableSpanWithoutDatetime(TemporalAccessor when) {
        // when
        renderTimeline(when);

        // then
        assertThat(tester.getTagByWicketId("time").getName()).isEqualTo("span");
        assertThat(tester.getTagByWicketId("time").getAttribute("datetime")).isNull();
    }

    @Test
    void givenNewYorkTime_whenTheDescriptionListRenders_thenInstantsMoveAndLocalTimesStay() {
        // given
        var details = new SwDescriptionList("details").setTimeZone(ZoneId.of("America/New_York"))
                .addItem("Instant", Model.of(Instant.parse("2026-11-08T00:30:00Z")))
                .addItem("Local", Model.of(LocalDateTime.of(2026, 11, 8, 0, 30)));

        // when
        renderList(details);

        // then
        assertThat(normalized(values("value").get(0))).isEqualTo("Nov 7, 2026, 7:30 PM");
        assertThat(normalized(values("value").get(1))).isEqualTo("Nov 8, 2026, 12:30 AM");
    }

    @Test
    void givenNewYorkTime_whenTheTimelineRenders_thenAnInstantIsShownInIt() {
        // given
        var timeline = new SwTimeline<>("timeline", Model.ofList(List.of("Event")), e -> e, e -> Instant.parse("2026-11-08T00:30:00Z"))
                .setTimeZone(ZoneId.of("America/New_York"));

        // when
        tester.startComponentInPage(timeline);

        // then
        assertThat(normalized(values("time").get(0))).isEqualTo("Nov 7, 2026, 7:30 PM");
    }

    @Test
    void givenARestoredDetailsPage_whenItsListIsRefreshed_thenItsPropertiesAndComponentValuesAreShown() {
        // given
        tester.startPage(restore(tester.startPage(DetailsPage.class)));

        // when
        refresh();

        // then
        assertThat(values("value")).contains("1,234.56789", "Active");
    }

    @Test
    void givenARestoredHistoryPageWithNewEvents_whenItsTimelineIsRefreshed_thenTheNewEventsAreShown() {
        // given
        var restored = restore(tester.startPage(HistoryPage.class));
        tester.startPage(restored);
        restored.events.setObject(new ArrayList<>(List.of(new Event("After restore", null, "Current", null))));

        // when
        refresh();

        // then
        assertThat(values("title")).containsExactly("After restore");
    }

    @Test
    void givenTheApplicationsListAndEventWithAVariantModel_whenTheBehaviorsStyleThem_thenTheEventHasTheVariantAndTheModelIsDetachedOnce() {
        // given
        int[] detached = {0};
        var marker = new Model<>(TimelineEventBehavior.Variant.DESTRUCTIVE) {
            @Override
            public void detach() {
                detached[0]++;
            }
        };
        var list = new WebMarkupContainer("list");
        list.add(Sw.Behaviors.timeline());
        list.add(new WebMarkupContainer("event").add(Sw.Behaviors.timelineEvent().setVariant(marker)));

        // when
        tester.startComponentInPage(list, Markup.of("<ol wicket:id='list'><li wicket:id='event'><strong>Failed</strong></li></ol>"));

        // then
        assertThat(tester.getTagByWicketId("event").getAttribute("data-variant")).isEqualTo("destructive");
        assertThat(detached[0]).isEqualTo(1);
    }

    @Test
    void givenAnApplicationConverter_whenAValueOfItsTypeRenders_thenTheConverterFormatsIt() {
        // given
        registerAccountCodes();

        // when
        renderList(new SwDescriptionList("details").addItem("Code", Model.of(new AccountCode("REF-42"))));

        // then
        assertThat(values("value")).containsExactly("Account REF-42");
    }

    @Test
    void givenARestoredPageWithATimeThatIsntSerializable_whenItRenders_thenTheTimeIsShownAsASpan() {
        // given
        tester.startPage(UnserializedTimePage.class);
        var restored = restore((WebPage) tester.getLastRenderedPage());

        // when
        tester.startPage(restored);

        // then
        assertThat(values("time")).containsExactly("Unspecified &lt;time&gt;");
        assertThat(tester.getTagByWicketId("time").getName()).isEqualTo("span");
    }

    @Test
    void givenAServerInLosAngeles_whenAnInstantRenders_thenItIsShownInUtc() {
        // given
        TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"));

        // when
        renderList(new SwDescriptionList("details").addItem("Instant", Model.of(Instant.parse("2026-11-08T00:30:00Z"))));

        // then
        assertThat(normalized(values("value").get(0))).isEqualTo("Nov 8, 2026, 12:30 AM");
    }
}
