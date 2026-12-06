package dev.jbaby.shadwick.components.form;

import org.apache.wicket.ConverterLocator;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.convert.IConverter;
import org.apache.wicket.util.convert.converter.LocalDateConverter;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class DateTimeFieldsTest {
    private WicketTester tester;

    enum Kind {
        DATE("date", "2028-02-29", "2026-12-24", LocalDate.of(2026, 12, 24)),
        TIME("time", "10:30", "14:05:30.125", LocalTime.of(14, 5, 30, 125_000_000)),
        DATE_TIME("datetime-local", "2028-02-29T10:30", "2026-12-24T14:05", LocalDateTime.of(2026, 12, 24, 14, 5)),
        MONTH("month", "2028-02", "2026-12", "2026-12"),
        WEEK("week", "2026-W53", "2027-W01", "2027-W01");

        final String inputType;
        final String initial;
        final String submitted;
        final Object converted;

        Kind(String inputType, String initial, String submitted, Object converted) {
            this.inputType = inputType;
            this.initial = initial;
            this.submitted = submitted;
            this.converted = converted;
        }
    }

    /** A field of one kind holding its initial value, and the model it writes to. */
    record Subject(BaseSwField<?, ?, ?> field, IModel<?> model, Object initial) {
    }

    public static class Schedule implements Serializable {
        public LocalDate date;
        public LocalTime time;
        public LocalDateTime local;
        public String month;
        public String week;
    }

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(tester.getLastResponseAsString()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private static Subject subject(Kind kind) {
        return switch (kind) {
            case DATE -> subject(Model.of(LocalDate.parse(kind.initial)), model -> new SwDateField("value", "Date", model));
            case TIME -> subject(Model.of(LocalTime.parse(kind.initial)), model -> new SwTimeField("value", "Time", model));
            case DATE_TIME -> subject(Model.of(LocalDateTime.parse(kind.initial)), model -> new SwDateTimeLocalField("value", "Local date/time", model));
            case MONTH -> subject(Model.of(kind.initial), model -> new SwMonthField("value", "Month", model));
            case WEEK -> subject(Model.of(kind.initial), model -> new SwWeekField("value", "Week", model));
        };
    }

    private static <T extends Serializable> Subject subject(Model<T> model, Function<Model<T>, BaseSwField<?, ?, ?>> field) {
        return new Subject(field.apply(model), model, model.getObject());
    }

    private FormTester form(BaseSwField<?, ?, ?> field) {
        Form<Void> form = new Form<>("form");
        form.add(field);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='value'></div></form>"));
        return tester.newFormTester("form");
    }

    private static void enter(FormTester form, String value) {
        form.setValue("value:input", value);
        form.submit();
    }

    private TagTester input() {
        return tester.getTagByWicketId("input");
    }

    private static IConverter<?> converter(Kind kind) {
        return switch (kind) {
            case DATE -> Html5Converters.date();
            case TIME -> Html5Converters.time();
            case DATE_TIME -> Html5Converters.dateTimeLocal();
            case MONTH -> Html5Converters.month();
            case WEEK -> Html5Converters.week();
        };
    }

    private static IConverter<?> serializedAndRestored(IConverter<?> converter) throws IOException, ClassNotFoundException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
            output.writeObject(converter);
        }
        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return (IConverter<?>) input.readObject();
        }
    }

    /** Registers an application converter that writes dates as dd.MM.uuuu. */
    private void registerGermanDates() {
        LocalDateConverter applicationConverter = new LocalDateConverter() {
            @Override
            protected DateTimeFormatter getDateTimeFormatter() {
                return DateTimeFormatter.ofPattern("dd.MM.uuuu");
            }
        };
        ((ConverterLocator) tester.getApplication().getConverterLocator()).set(LocalDate.class, applicationConverter);
    }

    static Stream<Arguments> everyKindInEveryLocale() {
        return Arrays.stream(Kind.values())
                .flatMap(kind -> Stream.of(Locale.US, Locale.GERMANY, Locale.forLanguageTag("ar-EG")).map(locale -> Arguments.of(kind, locale)));
    }

    static Stream<Arguments> invalidValues() {
        return Stream.of(
                Arguments.of(Kind.DATE, "2027-02-29"), Arguments.of(Kind.DATE, "2028-04-31"),
                Arguments.of(Kind.DATE, "24.12.2026"), Arguments.of(Kind.DATE, "0000-01-01"),
                Arguments.of(Kind.DATE, "2026-12-24Z"), Arguments.of(Kind.DATE, "2026-1-01"),
                Arguments.of(Kind.TIME, "24:00"), Arguments.of(Kind.TIME, "12:60"),
                Arguments.of(Kind.TIME, "12:00:60"), Arguments.of(Kind.TIME, "10:30Z"),
                Arguments.of(Kind.TIME, "10:30:00.1234"), Arguments.of(Kind.TIME, "9:05"),
                Arguments.of(Kind.DATE_TIME, "2027-02-29T12:00"), Arguments.of(Kind.DATE_TIME, "2026-12-24T12:00Z"),
                Arguments.of(Kind.DATE_TIME, "2026-12-24T12:00+01:00"), Arguments.of(Kind.DATE_TIME, "2026-12-24T24:00"),
                Arguments.of(Kind.MONTH, "2026-13"), Arguments.of(Kind.MONTH, "2026-00"),
                Arguments.of(Kind.MONTH, "0000-01"), Arguments.of(Kind.MONTH, "2026-1"),
                Arguments.of(Kind.WEEK, "2021-W53"), Arguments.of(Kind.WEEK, "2026-W00"),
                Arguments.of(Kind.WEEK, "2026-W54"), Arguments.of(Kind.WEEK, "0000-W01"),
                Arguments.of(Kind.WEEK, "2026-W1"), Arguments.of(Kind.WEEK, "<script>"));
    }

    @ParameterizedTest(name = "{0} in {1}")
    @MethodSource("everyKindInEveryLocale")
    void givenASessionLocale_whenADateOrTimeFieldRenders_thenItsNativeInputHoldsTheValueInHtmlFormat(Kind kind, Locale locale) {
        // given
        tester.getSession().setLocale(locale);

        // when
        tester.startComponentInPage(subject(kind).field());

        // then
        assertThat(input().getAttribute("type")).isEqualTo(kind.inputType);
        assertThat(input().getAttribute("value")).isEqualTo(kind.initial);
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenADescriptionWithMarkup_whenADateOrTimeFieldRenders_thenTheInputIsLabelledAndDescribedByTheEscapedText(Kind kind) {
        // given
        var field = subject(kind).field().setDescription("Help <text>");

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(input().getAttribute("class")).isEqualTo("sw-input");
        assertThat(tester.getTagByWicketId("label").getAttribute("for")).isEqualTo(input().getAttribute("id"));
        assertThat(input().getAttribute("aria-describedby")).contains(tester.getTagByWicketId("description").getAttribute("id"));
        assertThat(tester.getTagByWicketId("description").getValue()).isEqualTo("Help &lt;text&gt;");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAGermanSession_whenABrowserValueIsSubmitted_thenTheModelHasItAndTheLocaleIsUnchanged(Kind kind) {
        // given
        tester.getSession().setLocale(Locale.GERMANY);
        Subject subject = subject(kind);
        FormTester form = form(subject.field());

        // when
        enter(form, kind.submitted);

        // then
        tester.assertNoErrorMessage();
        assertThat(subject.model().getObject()).isEqualTo(kind.converted);
        assertThat(tester.getSession().getLocale()).isEqualTo(Locale.GERMANY);
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("invalidValues")
    void givenADateOrTimeField_whenAMalformedOrImpossibleValueIsSubmitted_thenTheServerRefusesItAndKeepsTheModel(Kind kind, String invalid) {
        // given
        Subject subject = subject(kind);
        FormTester form = form(subject.field());

        // when
        enter(form, invalid);

        // then
        assertThat(input().getAttribute("aria-invalid")).isEqualTo("true");
        assertThat(tester.getTagByWicketId("error").getValue()).contains("Expected");
        assertThat(subject.model().getObject()).isEqualTo(subject.initial());
        assertThat(tester.getLastResponseAsString()).doesNotContain("<script>");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAnOptionalDateOrTimeField_whenItIsSubmittedEmpty_thenTheModelIsCleared(Kind kind) {
        // given
        Subject subject = subject(kind);
        FormTester form = form(subject.field());

        // when
        enter(form, "");

        // then
        tester.assertNoErrorMessage();
        assertThat(subject.model().getObject()).isNull();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenARequiredDateOrTimeField_whenItIsSubmittedEmpty_thenItIsRefusedAndTheModelKept(Kind kind) {
        // given
        Subject subject = subject(kind);
        FormTester form = form(subject.field().setRequired(true));

        // when
        enter(form, "");

        // then
        assertThat(tester.getTagByWicketId("error").getValue()).contains("required");
        assertThat(subject.model().getObject()).isEqualTo(subject.initial());
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenADisabledDateOrTimeField_whenAValueIsForgedIntoTheRequest_thenTheInputIsDisabledAndTheModelKept(Kind kind) {
        // given
        Subject subject = subject(kind);
        subject.field().setEnabled(false);
        FormTester form = form(subject.field());

        // when
        enter(form, kind.submitted);

        // then
        assertThat(input().getAttribute("disabled")).isNotNull();
        assertThat(subject.model().getObject()).isEqualTo(subject.initial());
    }

    @Test
    void givenATimeWithoutSeconds_whenTheTimeFieldRenders_thenTheValueLeavesOutTheSeconds() {
        // given
        var field = new SwTimeField("value", Model.of(LocalTime.of(10, 30)));

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(input().getAttribute("value")).isEqualTo("10:30");
    }

    @Test
    void givenATimeWithNanoseconds_whenTheTimeFieldRenders_thenTheValueIsCutToMilliseconds() {
        // given
        var field = new SwTimeField("value", Model.of(LocalTime.of(10, 30, 15, 123_456_789)));

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(input().getAttribute("value")).isEqualTo("10:30:15.123");
    }

    @Test
    void givenALocalDateTimeWithNanoseconds_whenTheFieldRenders_thenTheValueIsCutToMilliseconds() {
        // given
        var field = new SwDateTimeLocalField("value", Model.of(LocalDateTime.of(2028, 2, 29, 10, 30, 0, 123_456_789)));

        // when
        tester.startComponentInPage(field);

        // then
        assertThat(input().getAttribute("value")).isEqualTo("2028-02-29T10:30:00.123");
    }

    @Test
    void givenALocalDateTimeField_whenADateAndTimeSeparatedByASpaceIsSubmitted_thenTheValueIsNormalizedWithoutATimeZone() {
        // given
        Model<LocalDateTime> model = new Model<>();
        FormTester form = form(new SwDateTimeLocalField("value", "Appointment", model));

        // when
        enter(form, "2026-03-29 02:30");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEqualTo(LocalDateTime.of(2026, 3, 29, 2, 30));
        assertThat(input().getAttribute("value")).isEqualTo("2026-03-29T02:30");
    }

    @Test
    void givenAnApplicationDateConverter_whenADateFieldRenders_thenItStillWritesAnIsoDate() {
        // given
        registerGermanDates();

        // when
        tester.startComponentInPage(new SwDateField("value", Model.of(LocalDate.of(2026, 12, 24))));

        // then
        assertThat(input().getAttribute("value")).isEqualTo("2026-12-24");
    }

    @Test
    void givenAnApplicationDateConverterAndARenderedDateField_whenATextFieldRenders_thenItUsesTheApplicationsFormat() {
        // given
        registerGermanDates();
        tester.startComponentInPage(new SwDateField("value", Model.of(LocalDate.of(2026, 12, 24))));

        // when
        tester.startComponentInPage(new SwTextField<>("value", Model.of(LocalDate.of(2026, 12, 24))));

        // then
        assertThat(input().getAttribute("value")).isEqualTo("24.12.2026");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenASerializedAndRestoredConverter_whenABrowserValueIsConverted_thenItIsTheSameValue(Kind kind) throws Exception {
        // given
        IConverter<?> restored = serializedAndRestored(converter(kind));

        // when
        Object converted = restored.convertToObject(kind.submitted, Locale.GERMANY);

        // then
        assertThat(converted).isEqualTo(kind.converted);
    }

    @ParameterizedTest
    @CsvSource({"2020-W53", "2021-W01"})
    void givenTheWeekConverter_whenAWeekAtAnIsoYearBoundaryIsConverted_thenItIsKept(String week) {
        // given
        IConverter<String> converter = Html5Converters.week();

        // when
        String converted = converter.convertToObject(week, Locale.US);

        // then
        assertThat(converted).isEqualTo(week);
    }

    @Test
    void givenACompoundPropertyModelWithEmptyProperties_whenAllFiveFieldTypesAreSubmitted_thenEachPropertyHasItsValue() {
        // given
        Schedule schedule = new Schedule();
        Form<Schedule> form = new Form<>("form", new CompoundPropertyModel<>(schedule));
        form.add(new SwDateField("date", "Date"), new SwTimeField("time", "Time"), new SwDateTimeLocalField("local", "Local date/time"),
                new SwMonthField("month", "Month"), new SwWeekField("week", "Week"));
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='date'></div><div wicket:id='time'></div>"
                + "<div wicket:id='local'></div><div wicket:id='month'></div><div wicket:id='week'></div></form>"));
        FormTester submission = tester.newFormTester("form");

        // when
        submission.setValue("date:input", "2028-02-29");
        submission.setValue("time:input", "09:30");
        submission.setValue("local:input", "2028-02-29T09:30");
        submission.setValue("month:input", "2028-02");
        submission.setValue("week:input", "2020-W53");
        submission.submit();

        // then
        tester.assertNoErrorMessage();
        assertThat(schedule.date).isEqualTo(LocalDate.of(2028, 2, 29));
        assertThat(schedule.time).isEqualTo(LocalTime.of(9, 30));
        assertThat(schedule.local).isEqualTo(LocalDateTime.of(2028, 2, 29, 9, 30));
        assertThat(schedule.month).isEqualTo("2028-02");
        assertThat(schedule.week).isEqualTo("2020-W53");
    }
}
