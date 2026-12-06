package dev.jbaby.shadwick.examples;

import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class FormCompletionPageTest {
    private static final String PRICING = "pricing:pricing_body:";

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

    private FormTester projectCode(String form, String code) {
        FormTester tester = this.tester.newFormTester(form);
        tester.setValue(PRICING + "reference:input:code", code);
        return tester;
    }

    /** The page after a round trip through the application's serializer, rendered again. */
    private void startRestoredPage() {
        tester.startPage(FormCompletionPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((FormCompletionPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));
    }

    @Test
    void givenAFrenchSession_whenTheFaviconIsRequested_thenItIsAnSvgImage() {
        // given
        tester.getSession().setLocale(Locale.FRENCH);

        // when
        tester.executeUrl("favicon.ico");

        // then
        assertThat(tester.getLastResponse().getContentType()).contains("image/svg+xml");
        assertThat(html()).contains("<svg");
    }

    @Test
    void givenAFrenchSession_whenTheFaviconIsRequested_thenTheSessionKeepsItsLanguage() {
        // given
        tester.getSession().setLocale(Locale.FRENCH);

        // when
        tester.executeUrl("favicon.ico");

        // then
        assertThat(tester.getSession().getLocale()).isEqualTo(Locale.FRENCH);
    }

    @Test
    void givenANewQuote_whenItIsSubmittedNatively_thenEveryNestedFieldIsSaved() {
        // given
        tester.startPage(FormCompletionPage.class);
        FormTester form = projectCode("form", "QUOTE");
        form.setValue(PRICING + "budget:input", "1234.565");
        form.setValue(PRICING + "tax:input", "7.5%");
        form.setValue(PRICING + "priority:input", "8");

        // when
        form.submit("save");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("Saved budget 1234.56; tax 7.5%; priority 8; reference QUOTE-1.");
    }

    @Test
    void givenARestoredPageWithAReplacedQuoteAndNewValues_whenItIsSavedWithAjax_thenTheValuesAreConvertedAndSaved() {
        // given
        startRestoredPage();
        tester.clickLink("ajaxForm:replace");
        FormTester form = projectCode("ajaxForm", "NEW");
        form.setValue(PRICING + "budget:input", "20.555");

        // when
        tester.executeAjaxEvent("ajaxForm:save", "click");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("Saved budget 20.56", "reference NEW-2");
    }

    @Test
    void givenATooShortProjectCode_whenTheQuoteIsSavedWithAjax_thenTheCustomFieldShowsItsErrorInPlace() {
        // given
        tester.startPage(FormCompletionPage.class);
        projectCode("ajaxForm", "x");

        // when
        tester.executeAjaxEvent("ajaxForm:save", "click");

        // then
        assertThat(html()).contains(">Project reference</legend>", "aria-invalid=\"true\"",
                "is shorter than the minimum of 3 characters.").doesNotContain("Saved budget");
    }

    @Test
    void givenAnInvalidCodeAndAReplacedQuote_whenACorrectedCodeIsSavedWithAjax_thenTheQuoteIsSaved() {
        // given
        tester.startPage(FormCompletionPage.class);
        projectCode("ajaxForm", "x");
        tester.executeAjaxEvent("ajaxForm:save", "click");
        tester.clickLink("ajaxForm:replace");
        projectCode("ajaxForm", "FIXED");

        // when
        tester.executeAjaxEvent("ajaxForm:save", "click");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("reference FIXED-2");
    }

    @Test
    void givenTheQuoteForm_whenItsPricingIsToggled_thenThePricingFieldsetAndItsInputsAreDisabled() {
        // given
        tester.startPage(FormCompletionPage.class);

        // when
        tester.clickLink("form:toggle");

        // then
        assertThat(html()).containsPattern("<fieldset id=\"pricing[0-9a-f]+\" disabled=\"disabled\"")
                .contains("name=\"pricing:pricing_body:budget:input\" disabled=\"disabled\"");
    }

    @Test
    void givenDisabledPricingAndATamperedBudget_whenTheQuoteIsSubmitted_thenTheBudgetKeepsItsValue() {
        // given
        tester.startPage(FormCompletionPage.class);
        tester.clickLink("form:toggle");
        FormTester form = tester.newFormTester("form");
        form.setValue(PRICING + "budget:input", "999");

        // when
        form.submit("save");

        // then
        assertThat(html()).contains("value=\"1,250.00\" name=\"pricing:pricing_body:budget:input\" disabled=\"disabled\"",
                "Saved budget 1250.00;");
    }
}
