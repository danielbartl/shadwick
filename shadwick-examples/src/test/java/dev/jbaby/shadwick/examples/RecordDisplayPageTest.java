package dev.jbaby.shadwick.examples;

import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class RecordDisplayPageTest {
    private WicketTester tester;

    @BeforeEach
    void start() {
        tester = new WicketTester(new ExamplesApplication());
        tester.getSession().setLocale(Locale.US);
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private int count(String text) {
        return (int) Pattern.compile(Pattern.quote(text)).matcher(html()).results().count();
    }

    private FormTester customerNamed(String name) {
        FormTester form = tester.newFormTester("form");
        form.setValue("name:input", name);
        return form;
    }

    /** The page after a round trip through the application's serializer. */
    private RecordDisplayPage restoredPage() {
        tester.startPage(RecordDisplayPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        return (RecordDisplayPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage()));
    }

    @Test
    void givenANewName_whenTheFormIsSubmittedNatively_thenTheDetailsAndTheHistoryShowTheChange() {
        // given
        tester.startPage(RecordDisplayPage.class);
        FormTester form = customerNamed("New customer");

        // when
        form.submit("normalSave");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("<strong class=\"sw-timeline-title\">Customer updated</strong>",
                "Name changed to New customer", "Saved customer New customer.");
    }

    @Test
    void givenAnEmptyName_whenTheFormIsSubmittedNatively_thenTheNameIsMarkedAsRequired() {
        // given
        tester.startPage(RecordDisplayPage.class);
        FormTester form = customerNamed("");

        // when
        form.submit("normalSave");

        // then
        assertThat(html()).contains("aria-invalid=\"true\"", "&#039;Customer name&#039; is required.")
                .doesNotContain("<strong class=\"sw-timeline-title\">Customer updated</strong>");
    }

    @Test
    void givenACustomer_whenAPaymentIsRecordedWithAjax_thenOnlyBothRecordViewsTheActivityAndTheReceiptAreUpdated() {
        // given
        tester.startPage(RecordDisplayPage.class);

        // when
        tester.clickLink("payment");

        // then
        assertThat(count("<component id=")).isEqualTo(4);
        assertThat(count("48,350.1254")).isEqualTo(2);
        assertThat(html()).contains("An additional 100 has been recorded.", "Recorded payment 100.");
    }

    @Test
    void givenAHistory_whenItIsClearedWithAjax_thenTheActivitySaysThereIsNone() {
        // given
        tester.startPage(RecordDisplayPage.class);

        // when
        tester.clickLink("clear");

        // then
        assertThat(html()).contains("No activity yet", "History cleared.").doesNotContain("Customer created");
    }

    @Test
    void givenAClearedHistory_whenTheSampleIsRestoredWithAjax_thenTheActivityShowsItAgain() {
        // given
        tester.startPage(RecordDisplayPage.class);
        tester.clickLink("clear");

        // when
        tester.clickLink("restore");

        // then
        assertThat(html()).contains("Customer created", "Delivery failed").doesNotContain("No activity yet");
    }

    @Test
    void givenARestoredPage_whenAPaymentIsRecordedWithAjax_thenTheTotalGrows() {
        // given
        tester.startPage(restoredPage());

        // when
        tester.clickLink("payment");

        // then
        assertThat(html()).contains("48,350.1254", "Recorded payment 100.");
    }

    @Test
    void givenARestoredPageAndANewName_whenTheFormIsSavedWithAjax_thenTheDetailsAndTheHistoryShowTheChange() {
        // given
        tester.startPage(restoredPage());
        customerNamed("Restored customer");

        // when
        tester.executeAjaxEvent("form:save", "click");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("Name changed to Restored customer", "Saved customer Restored customer.");
    }

    @Test
    void givenARestoredPage_whenItRendersAgain_thenTheContactIsStillAMailLink() {
        // given
        RecordDisplayPage page = restoredPage();

        // when
        tester.startPage(page);

        // then
        assertThat(html()).contains("href=\"mailto:jordan@example.com\"");
    }

    @Test
    void whenThePageSourcesAreListed_thenTheyIncludeTheCustomValueMarkup() {
        // when
        var files = ExampleSources.files(RecordDisplayPage.class);

        // then
        assertThat(files).extracting(ExampleSources.File::name)
                .contains("RecordDisplayPage.java", "RecordDisplayPage.html", "RecordDisplayPage$ContactLink.html");
    }
}
