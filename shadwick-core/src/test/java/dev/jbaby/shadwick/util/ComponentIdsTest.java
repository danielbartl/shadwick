package dev.jbaby.shadwick.util;

import dev.jbaby.shadwick.components.SwDialog;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** One check, one message, for factories and fixed slots alike. */
class ComponentIdsTest {
    final WicketTester tester = new WicketTester();

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    @Test
    void givenAComponentWithTheIdItsFactoryWasGiven_whenItIsChecked_thenItIsReturned() {
        // given
        Label label = new Label("step");

        // when
        Label checked = ComponentIds.fromFactory(label, "step", "A wizard step");

        // then
        assertThat(checked).isSameAs(label);
    }

    @Test
    void givenAComponentWithAnotherId_whenItIsCheckedAsAFactorysResult_thenTheMessageNamesBothIds() {
        // given
        Label label = new Label("other");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> ComponentIds.fromFactory(label, "step", "A wizard step"))
                .withMessage("A wizard step must use the id its factory is given (\"step\"), but was \"other\"");
    }

    @Test
    void whenAFactoryReturnsNull_thenTheMessageSaysSo() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> ComponentIds.fromFactory(null, "step", "A wizard step"))
                .withMessageEndingWith("but was null");
    }

    @Test
    void givenAComponentWithAnotherId_whenItIsPutInAFixedSlot_thenTheMessageNamesTheSlotAndBothIds() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Title");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> dialog.setContent(new Label("body")))
                .withMessage("The dialog's content (SwDialog.CONTENT_ID) must use the id \"content\", but was \"body\"");
    }

    @Test
    void givenADialog_whenNullIsPutInItsContentSlot_thenTheMessageSaysSoInsteadOfANullPointerException() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Title");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> dialog.setContent(null)).withMessageEndingWith("but was null");
    }
}
