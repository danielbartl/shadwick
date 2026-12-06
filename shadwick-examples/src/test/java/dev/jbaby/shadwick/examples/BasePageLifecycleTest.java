package dev.jbaby.shadwick.examples;

import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BasePageLifecycleTest {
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

    /** The mode page after a round trip through the application's serializer. */
    private ModePage restoredModePage() {
        tester.startPage(new ModePage(new PageParameters()));
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        return (ModePage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage()));
    }

    @Test
    void givenAPageWhoseModeHookReadsItsOwnField_whenItRenders_thenTheDocumentUsesThatField() {
        // given
        ModePage page = new ModePage(new PageParameters());

        // when
        tester.startPage(page);

        // then
        assertThat(html()).containsOnlyOnce("data-sw-mode-storage-key=\"shadwick-example-mode\"");
    }

    @Test
    void givenARestoredPage_whenItsModeControlsAreRefreshedWithAjax_thenTheyAreReplaced() {
        // given
        tester.startPage(restoredModePage());

        // when
        tester.clickLink("refresh");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("<component id=\"mode-primary\"", "<component id=\"mode-button\"");
    }

    @Test
    void givenARestoredPageRefreshedWithAjax_whenItRendersAgain_thenTheDocumentKeepsOneModeSetting() {
        // given
        ModePage page = restoredModePage();
        tester.startPage(page);
        tester.clickLink("refresh");

        // when
        tester.startPage(page);

        // then
        assertThat(html()).containsOnlyOnce("data-sw-mode-storage-key=\"shadwick-example-mode\"");
    }
}
