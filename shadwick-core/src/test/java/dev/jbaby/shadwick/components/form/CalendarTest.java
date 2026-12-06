package dev.jbaby.shadwick.components.form;

import dev.jbaby.shadwick.behaviors.CalendarBehavior;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class CalendarTest {
    private static final LocalDate START = LocalDate.of(2026, 11, 10);
    private static final LocalDate END = LocalDate.of(2026, 11, 12);
    private static final String FORM = "<form wicket:id='form'><div wicket:id='choice'></div></form>";

    private WicketTester tester;

    enum Kind { CALENDAR, PICKER, RANGE, RANGE_PICKER }

    /** A calendar field and the model it writes to: November 10, 2026, or November 10 to 12 for ranges. */
    record Subject(BaseSwCalendar<?, ?, ?> field, IModel<?> model) {
    }

    @BeforeEach
    void setup() {
        tester = new WicketTester();
    }

    @AfterEach
    void cleanup() {
        tester.destroy();
    }

    private static boolean range(Kind kind) {
        return kind == Kind.RANGE || kind == Kind.RANGE_PICKER;
    }

    private static Subject subject(Kind kind) {
        return switch (kind) {
            case CALENDAR -> {
                var model = Model.of(START);
                yield new Subject(new SwCalendar("choice", "Travel date", model), model);
            }
            case PICKER -> {
                var model = Model.of(START);
                yield new Subject(new SwDatePicker("choice", "Travel date", model), model);
            }
            case RANGE -> {
                var model = Model.of(new DateRange(START, END));
                yield new Subject(new SwRangeCalendar("choice", "Stay", model), model);
            }
            case RANGE_PICKER -> {
                var model = Model.of(new DateRange(START, END));
                yield new Subject(new SwDateRangePicker("choice", "Stay", model), model);
            }
        };
    }

    /** The value a subject of this kind starts with. */
    private static Object initial(Kind kind) {
        return range(kind) ? new DateRange(START, END) : START;
    }

    private void render(BaseSwCalendar<?, ?, ?> field) {
        Form<Void> form = new Form<>("form");
        form.add(field);
        tester.startComponentInPage(form, Markup.of(FORM));
    }

    private void submit(Kind kind, String from, String to) {
        var form = tester.newFormTester("form");
        form.setValue(range(kind) ? "choice:input:from" : "choice:input", from);
        if (range(kind)) {
            form.setValue("choice:input:to", to);
        }
        form.submit();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    /** The id of the input the label points to: the only input, or a range's start. */
    private String firstInputId(Kind kind) {
        return tester.getTagByWicketId(range(kind) ? "from" : "input").getAttribute("id");
    }

    private static BaseSwCalendar<?, ?, ?> configured(BaseSwCalendar<?, ?, ?> field) {
        return field.setDescription("Choose available dates").setCaption(CalendarBehavior.Caption.DROPDOWN).setShowWeekNumber(true)
                .setNumberOfMonths(2).setCalendarLocale(Locale.GERMANY).setRequired(true);
    }

    private static BaseSwCalendar<?, ?, ?> limited(BaseSwCalendar<?, ?, ?> field) {
        return field.setMin(LocalDate.of(2026, 1, 1)).setMax(LocalDate.of(2026, 12, 31)).setDisabledDates("sat,sun,2026-12-24..2026-12-31");
    }

    private static Stream<Arguments> everyKindWith(String... dates) {
        return Arrays.stream(Kind.values()).flatMap(kind -> Arrays.stream(dates).map(date -> Arguments.of(kind, date)));
    }

    static Stream<Arguments> unavailableDates() {
        return everyKindWith("2025-11-10", "2026-11-14", "2026-12-25");
    }

    static Stream<Arguments> emptyOrMalformedDates() {
        return everyKindWith("", "2026-02-30", "0000-01-01", "10000-01-01");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAConfiguredCalendar_whenItRenders_thenItHasIsoValuesLocaleDataAndNoInlineStylesOrHandlers(Kind kind) {
        // given
        var field = configured(subject(kind).field());

        // when
        render(field);

        // then
        assertThat(html()).contains("sw-calendar", "2026-11-10", "data-locale=\"de-DE\"", "data-week-starts-on=\"1\"", "data-first-week-min-days=\"4\"")
                .doesNotContainPattern("\\sstyle=").doesNotContain("onclick=");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenACalendar_whenItRenders_thenItsLabelPointsToItsFirstInput(Kind kind) {
        // given
        var field = configured(subject(kind).field());

        // when
        render(field);

        // then
        assertThat(tester.getTagByWicketId("label").getAttribute("for")).isEqualTo(firstInputId(kind));
    }

    @ParameterizedTest
    @EnumSource(value = Kind.class, names = {"RANGE", "RANGE_PICKER"})
    void givenARange_whenItRenders_thenItsEndInputIsDescribedByTheError(Kind kind) {
        // given
        var field = configured(subject(kind).field());

        // when
        render(field);

        // then
        assertThat(tester.getTagByWicketId("to").getAttribute("aria-describedby")).contains(tester.getTagByWicketId("error").getAttribute("id"));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenACalendar_whenNewDatesAreSubmitted_thenTheModelHasThem(Kind kind) {
        // given
        Subject subject = subject(kind);
        render(subject.field());

        // when
        submit(kind, "2026-11-16", "2026-11-18");

        // then
        tester.assertNoErrorMessage();
        assertThat(subject.model().getObject())
                .isEqualTo(range(kind) ? new DateRange(LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 18)) : LocalDate.of(2026, 11, 16));
    }

    @ParameterizedTest
    @MethodSource("unavailableDates")
    void givenBoundsAndDisabledDays_whenAnUnavailableDateIsSubmittedWithoutScript_thenItIsRefusedAndTheModelKeepsItsValue(Kind kind, String date) {
        // given
        Subject subject = subject(kind);
        render(limited(subject.field()));

        // when
        submit(kind, date, date);

        // then
        assertThat(html()).contains("aria-invalid=\"true\"");
        assertThat(subject.model().getObject()).isEqualTo(initial(kind));
    }

    @ParameterizedTest
    @MethodSource("emptyOrMalformedDates")
    void givenARequiredCalendar_whenAnEmptyOrMalformedDateIsSubmitted_thenItIsRefusedAndTheModelKeepsItsValue(Kind kind, String date) {
        // given
        Subject subject = subject(kind);
        render(subject.field().setRequired(true));

        // when
        submit(kind, date, date);

        // then
        assertThat(html()).contains("aria-invalid=\"true\"");
        assertThat(subject.model().getObject()).isEqualTo(initial(kind));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void givenAReadOnlyCalendar_whenChangedDatesAreSubmitted_thenTheyAreRefused(Kind kind) {
        // given
        Subject subject = subject(kind);
        render(subject.field().setReadOnly(true));

        // when
        submit(kind, "2026-11-16", "2026-11-18");

        // then
        assertThat(html()).contains("aria-invalid=\"true\"");
        assertThat(subject.model().getObject()).isEqualTo(initial(kind));
    }

    @ParameterizedTest
    @EnumSource(value = Kind.class, names = {"RANGE", "RANGE_PICKER"})
    void givenADisabledDayInside_whenARangeOverItIsSubmitted_thenItIsRefused(Kind kind) {
        // given
        Subject subject = subject(kind);
        render(subject.field().setDisabledDates("2026-11-11"));

        // when
        submit(kind, "2026-11-10", "2026-11-12");

        // then
        assertThat(html()).contains("aria-invalid=\"true\"");
    }

    @ParameterizedTest
    @EnumSource(value = Kind.class, names = {"RANGE", "RANGE_PICKER"})
    void givenARange_whenItsEndIsBeforeItsStart_thenItIsRefused(Kind kind) {
        // given
        Subject subject = subject(kind);
        render(subject.field());

        // when
        submit(kind, "2026-11-12", "2026-11-10");

        // then
        assertThat(html()).contains("aria-invalid=\"true\"");
        assertThat(subject.model().getObject()).isEqualTo(initial(kind));
    }

    @ParameterizedTest
    @EnumSource(value = Kind.class, names = {"RANGE", "RANGE_PICKER"})
    void givenARange_whenOnlyAStartIsSubmitted_thenTheModelIsAnOpenEndedRange(Kind kind) {
        // given
        Subject subject = subject(kind);
        render(subject.field());

        // when
        submit(kind, "2026-11-16", "");

        // then
        tester.assertNoErrorMessage();
        assertThat(subject.model().getObject()).isEqualTo(new DateRange(LocalDate.of(2026, 11, 16), null));
    }

    @Test
    void whenDisabledDatesNameAnImpossibleDateOrAnUnknownWord_thenTheyAreRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new DisabledDates("2026-02-30"));
        assertThatIllegalArgumentException().isThrownBy(() -> new DisabledDates("holiday"));
    }

    @Test
    void givenSundaysDisabled_whenTheWholeSupportedCalendarIsChecked_thenItIntersectsWithoutWalkingEveryDay() {
        // given
        var sundays = new DisabledDates("sun");

        // when
        boolean intersects = sundays.intersects(new DateRange(LocalDate.of(1, 1, 1), LocalDate.of(9999, 12, 31)));

        // then
        assertThat(intersects).isTrue();
    }

    @Test
    void givenACalendarBehavior_whenThirteenMonthsAreSet_thenItIsRefused() {
        // given
        var calendar = new CalendarBehavior();

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> calendar.setNumberOfMonths(13));
    }

    @Test
    void givenADatePicker_whenALeapDayInYearFourIsSubmitted_thenTheModelIsThatDate() {
        // given
        Subject subject = subject(Kind.PICKER);
        render(subject.field());

        // when
        submit(Kind.PICKER, "0004-02-29", null);

        // then
        tester.assertNoErrorMessage();
        assertThat(subject.model().getObject()).isEqualTo(LocalDate.of(4, 2, 29));
    }

    @Test
    void givenARangeCalendarUpdatedOnChange_whenBothDatesChangeOverAjax_thenTheModelHasBoth() {
        // given
        IModel<DateRange> model = Model.of(new DateRange(START, END));
        var field = new SwRangeCalendar("choice", "Stay", model);
        field.add(new AjaxFormComponentUpdatingBehavior("change") {
            @Override
            protected void onUpdate(AjaxRequestTarget target) {
            }
        });
        render(field);

        // when
        tester.getRequest().getPostParameters().setParameterValue(field.getInput().getFrom().getInputName(), "2026-11-16");
        tester.getRequest().getPostParameters().setParameterValue(field.getInput().getTo().getInputName(), "2026-11-18");
        tester.executeAjaxEvent(field.getInput(), "change");

        // then
        assertThat(model.getObject()).isEqualTo(new DateRange(LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 18)));
    }

    @Test
    void givenARangeCalendarUpdatedOnChange_whenAnImpossibleStartAndAValidEndArriveOverAjax_thenNeitherReachesTheModel() {
        // given
        IModel<DateRange> model = Model.of(new DateRange(START, END));
        var field = new SwRangeCalendar("choice", "Stay", model);
        field.add(new AjaxFormComponentUpdatingBehavior("change") {
            @Override
            protected void onUpdate(AjaxRequestTarget target) {
            }
        });
        render(field);

        // when
        tester.getRequest().getPostParameters().setParameterValue(field.getInput().getFrom().getInputName(), "2026-02-30");
        tester.getRequest().getPostParameters().setParameterValue(field.getInput().getTo().getInputName(), "2026-11-20");
        tester.executeAjaxEvent(field.getInput(), "change");

        // then
        assertThat(model.getObject()).isEqualTo(new DateRange(START, END));
        assertThat(tester.getTagByWicketId("from").getAttribute("aria-invalid")).isEqualTo("true");
    }

    @Test
    void givenADatePickerBesideAFailingField_whenAValidDateIsSubmitted_thenTheModelKeepsItsValueAndThePickerShowsTheTypedDate() {
        // given
        Subject subject = subject(Kind.PICKER);
        renderBesideARequiredField(subject.field());

        // when
        submit(Kind.PICKER, "2026-11-16", "2026-11-18");

        // then
        assertThat(subject.model().getObject()).isEqualTo(START);
        assertThat(tester.getTagByWicketId("value").getValue()).contains("16");
    }

    @Test
    void givenADateRangePickerBesideAFailingField_whenAValidRangeIsSubmitted_thenTheModelKeepsItsValueAndThePickerShowsTheTypedDates() {
        // given
        Subject subject = subject(Kind.RANGE_PICKER);
        renderBesideARequiredField(subject.field());

        // when
        submit(Kind.RANGE_PICKER, "2026-11-16", "2026-11-18");

        // then
        assertThat(subject.model().getObject()).isEqualTo(new DateRange(START, END));
        assertThat(tester.getTagByWicketId("value").getValue()).contains("16", "18");
    }

    /** The field in a form with an empty required text field, so every submission fails. */
    private void renderBesideARequiredField(BaseSwCalendar<?, ?, ?> field) {
        Form<Void> form = new Form<>("form");
        form.add(field, new TextField<String>("required", Model.of()).setRequired(true));
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='choice'></div><input wicket:id='required'></form>"));
    }
}
