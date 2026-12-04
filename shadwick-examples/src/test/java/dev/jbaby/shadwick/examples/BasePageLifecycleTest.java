package dev.jbaby.shadwick.examples;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jbaby.shadwick.behaviors.ModeBehavior;

import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.Test;

class BasePageLifecycleTest {
    @Test
    void themeHookCanUseSubclassStateAndSurvivesAjaxAndSerialization() {
        WicketTester tester = new WicketTester(new ExamplesApplication());
        try {
            tester.startPage(new ModePage(new PageParameters()));
            assertThat(tester.getLastResponseAsString())
                    .contains("data-sw-mode-storage-key=\"shadwick-example-mode\"");

            var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
            var restored =
                    (ModePage)
                            serializer.deserialize(
                                    serializer.serialize(tester.getLastRenderedPage()));
            tester.startPage(restored);
            tester.clickLink("refresh");
            tester.assertComponentOnAjaxResponse("primary");
            assertThat(restored.get("html").getBehaviors(ModeBehavior.class)).hasSize(1);
            tester.assertNoErrorMessage();
        } finally {
            tester.destroy();
        }
    }
}
