package dev.jbaby.shadwick.examples;

import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ButtonGroupPageTest {
    private WicketTester tester;

    @BeforeEach
    void start() {
        tester = new WicketTester(new ExamplesApplication());
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    /** The page after a round trip through the application's serializer, rendered again. */
    private void startRestoredPage() {
        tester.startPage(ButtonGroupPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((ButtonGroupPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));
    }

    private void enterTitle(String title) {
        FormTester form = tester.newFormTester("form");
        form.setValue("title:input", title);
    }

    @Test
    void givenTheRequiredTitleIsEmpty_whenThePreviewActionIsClicked_thenThePreviewOpensWithoutValidatingTheForm() {
        // given
        tester.startPage(ButtonGroupPage.class);

        // when
        tester.executeAjaxEvent("form:commands:primary", "click");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("Preview opened (action 1)");
    }

    @Test
    void givenTheRequiredTitleIsEmpty_whenTheDraftPreviewMenuItemIsClicked_thenTheDraftPreviewOpensWithoutValidatingTheForm() {
        // given
        tester.startPage(ButtonGroupPage.class);

        // when
        tester.executeAjaxEvent("form:commands:menu:items:0", "click");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("Draft preview opened (action 1)");
    }

    @Test
    void givenAnEmptyTitle_whenTheQuoteIsSavedWithAjax_thenTheFieldSaysItIsRequired() {
        // given
        tester.startPage(ButtonGroupPage.class);

        // when
        tester.executeAjaxEvent("form:formActions:ajaxSave", "click");

        // then
        assertThat(html()).contains("Shadwick.fieldFeedback", "is required.");
    }

    @Test
    void givenATitle_whenTheQuoteIsSavedWithAjax_thenItIsSaved() {
        // given
        tester.startPage(ButtonGroupPage.class);
        enterTitle("Website");

        // when
        tester.executeAjaxEvent("form:formActions:ajaxSave", "click");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("Saved Website (submission 1)");
    }

    @Test
    void givenATitle_whenTheQuoteIsSavedNatively_thenItIsSaved() {
        // given
        tester.startPage(ButtonGroupPage.class);
        FormTester form = tester.newFormTester("form");
        form.setValue("title:input", "Store");

        // when
        form.submit("formActions:nativeSave");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("Saved Store (submission 1)");
    }

    @Test
    void givenARestoredPage_whenTheActionsAreRefreshed_thenThePrimaryActionNamesTheNextRevision() {
        // given
        startRestoredPage();

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("Save revision 2");
    }

    @Test
    void givenARestoredPage_whenSaveAsDraftIsChosen_thenTheDraftIsSaved() {
        // given
        startRestoredPage();

        // when
        tester.executeAjaxEvent("split:menu:items:0", "click");

        // then
        assertThat(html()).contains("Draft saved (action 1)");
    }

    @Test
    void givenARestoredPage_whenTheDraftActionIsToggled_thenTheMenuNoLongerOffersIt() {
        // given
        startRestoredPage();

        // when
        tester.clickLink("toggle");

        // then
        assertThat(html()).contains(">Discard<").doesNotContain(">Save as draft<");
    }

    @Test
    void givenTheDraftActionToggledOff_whenItIsToggledAgain_thenTheMenuOffersItAgain() {
        // given
        startRestoredPage();
        tester.clickLink("toggle");

        // when
        tester.clickLink("toggle");

        // then
        assertThat(html()).contains(">Save as draft<");
    }

    @Test
    void givenARestoredPageWithRefreshedActions_whenThePrimaryActionIsClicked_thenItSavesTheNewRevision() {
        // given
        startRestoredPage();
        tester.clickLink("refresh");

        // when
        tester.executeAjaxEvent("split:primary", "click");

        // then
        assertThat(html()).contains("Saved revision 2 (action 1)");
    }
}
