package dev.jbaby.shadwick.examples;

import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TagInputPageTest {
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

    private FormTester tags(String form, String tags) {
        FormTester tester = this.tester.newFormTester(form);
        tester.setValue("fields:tags:input", tags);
        return tester;
    }

    /** The page after a round trip through the application's serializer, rendered again. */
    private void startRestoredPage() {
        tester.startPage(TagInputPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((TagInputPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));
    }

    @Test
    void givenOnlySeparators_whenTheNativeFormIsSubmitted_thenTheRequiredFieldIsInvalidAndNothingIsSaved() {
        // given
        tester.startPage(TagInputPage.class);
        FormTester form = tags("nativeForm", ", ,");

        // when
        form.submit("save");

        // then
        assertThat(html()).contains("value=\", ,\" name=\"fields:tags:input\"", "aria-invalid=\"true\"",
                "&#039;Project tags&#039; is required.").doesNotContain(">Saved tags:");
    }

    @Test
    void givenARepeatedTag_whenTheNativeFormIsSubmitted_thenEachTagIsSavedOnceInOrder() {
        // given
        tester.startPage(TagInputPage.class);
        FormTester form = tags("nativeForm", "a, b, a, c");

        // when
        form.submit("save");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("value=\"a,b,c\" name=\"fields:tags:input\"", ">Saved tags: a | b | c<");
    }

    @Test
    void givenFourTags_whenTheAjaxFormIsSubmitted_thenTheFieldShowsTheLimitInPlace() {
        // given
        tester.startPage(TagInputPage.class);
        tags("ajaxForm", "a,b,c,d");

        // when
        tester.executeAjaxEvent("ajaxForm:save", "click");

        // then
        assertThat(html()).contains("Shadwick.fieldFeedback", "Choose at most three tags.").doesNotContain("Saved tags:");
    }

    @Test
    void givenThreeTags_whenTheAjaxFormIsSubmitted_thenTheyAreSaved() {
        // given
        tester.startPage(TagInputPage.class);
        tags("ajaxForm", "a,b,c");

        // when
        tester.executeAjaxEvent("ajaxForm:save", "click");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("Saved tags: a | b | c");
    }

    @Test
    void givenTheAjaxForm_whenItsFieldIsReplaced_thenTheNewFieldShowsTheSavedTags() {
        // given
        tester.startPage(TagInputPage.class);

        // when
        tester.executeAjaxEvent("ajaxForm:replace", "click");

        // then
        assertThat(html()).contains("<label class=\"sw-label sw-field-label\"", "Project tags",
                "value=\"wicket,java\" name=\"fields:tags:input\"");
    }

    @Test
    void givenTheAjaxForm_whenThePresetIsChosen_thenTheFieldShowsThePresetTags() {
        // given
        tester.startPage(TagInputPage.class);

        // when
        tester.executeAjaxEvent("ajaxForm:preset", "click");

        // then
        assertThat(html()).contains("value=\"release,ready\" name=\"fields:tags:input\"");
    }

    @Test
    void givenTheAjaxForm_whenItsFieldsetIsToggled_thenTheFieldsetAndTheInputAreDisabled() {
        // given
        tester.startPage(TagInputPage.class);

        // when
        tester.executeAjaxEvent("ajaxForm:toggle", "click");

        // then
        assertThat(html()).containsPattern("<fieldset id=\"[^\"]+\" disabled=\"disabled\">")
                .contains("name=\"fields:tags:input\" disabled=\"disabled\"");
    }

    @Test
    void givenADisabledFieldset_whenItIsToggledAgain_thenTheFieldsetAndTheInputAreEnabled() {
        // given
        tester.startPage(TagInputPage.class);
        tester.executeAjaxEvent("ajaxForm:toggle", "click");

        // when
        tester.executeAjaxEvent("ajaxForm:toggle", "click");

        // then
        assertThat(html()).contains("name=\"fields:tags:input\"").doesNotContain("disabled=\"disabled\"");
    }

    @Test
    void givenARestoredPageWithThePresetAndNewTags_whenTheAjaxFormIsSubmitted_thenTheNewTagsAreSaved() {
        // given
        startRestoredPage();
        tester.executeAjaxEvent("ajaxForm:preset", "click");
        tags("ajaxForm", "serialized, tags");

        // when
        tester.executeAjaxEvent("ajaxForm:save", "click");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("Saved tags: serialized | tags");
    }

    @Test
    void whenThePageRenders_thenItLoadsTheTagInputScript() {
        // when
        tester.startPage(TagInputPage.class);

        // then
        assertThat(html()).contains("/js/tag-input-");
    }

    @Test
    void whenTheCatalogIsAskedForThePage_thenItIsAtTheTagInputRoute() {
        // when
        String route = CatalogPages.find(TagInputPage.class).route();

        // then
        assertThat(route).isEqualTo("tag-input");
    }

    @Test
    void whenThePageSourcesAreListed_thenTheyIncludeItsJavaAndMarkup() {
        // when
        var files = ExampleSources.files(TagInputPage.class);

        // then
        assertThat(files).extracting(ExampleSources.File::name).contains("TagInputPage.java", "TagInputPage.html");
    }
}
