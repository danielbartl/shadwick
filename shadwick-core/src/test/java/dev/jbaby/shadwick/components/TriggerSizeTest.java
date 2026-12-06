package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.DropdownMenuLabelBehavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Sizes for the buttons that composed components own (roadmap O5), and inset dropdown menu labels. */
class TriggerSizeTest {

    private WicketTester tester;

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

    private String size(String wicketId) {
        return tester.getTagByWicketId(wicketId).getAttribute("data-size");
    }

    private static SwPopover popover() {
        return new SwPopover("filters", "Filters", id -> new Label(id, "Only overdue"));
    }

    private static SwDropdown<String> dropdown() {
        return SwDropdown.of("dropdown", "Actions", Model.ofList(List.of("Edit", "Export")), value -> value, (target, value) -> { });
    }

    private static WebMarkupContainer label(String id, DropdownMenuLabelBehavior behavior) {
        WebMarkupContainer label = new WebMarkupContainer(id);
        label.add(behavior);
        return label;
    }

    @Test
    void givenAModeToggle_whenItRenders_thenItsTriggerIsAnIconButton() {
        // given
        SwModeToggle toggle = new SwModeToggle("theme");

        // when
        tester.startComponentInPage(toggle);

        // then
        assertThat(size("trigger")).isEqualTo("icon");
    }

    @Test
    void givenASmallIconSize_whenTheModeToggleRenders_thenItsTriggerIsASmallIconButton() {
        // given
        SwModeToggle toggle = new SwModeToggle("theme").setSize(ButtonBehavior.Size.ICON_SMALL);

        // when
        tester.startComponentInPage(toggle);

        // then
        assertThat(size("trigger")).isEqualTo("icon-sm");
    }

    @Test
    void givenAModeToggleButtonWithALargeIconSize_whenItRenders_thenTheButtonIsALargeIconButton() {
        // given
        SwModeToggle toggle = new SwModeToggle("theme").setPresentation(SwModeToggle.Presentation.BUTTON).setSize(ButtonBehavior.Size.ICON_LARGE);

        // when
        tester.startComponentInPage(toggle);

        // then
        assertThat(size("button")).isEqualTo("icon-lg");
    }

    @ParameterizedTest
    @EnumSource(value = ButtonBehavior.Size.class, names = {"DEFAULT", "SMALL", "LARGE"})
    void givenAModeToggle_whenATextSizeIsSet_thenItIsRefused(ButtonBehavior.Size text) {
        // given
        SwModeToggle toggle = new SwModeToggle("theme");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> toggle.setSize(text));
    }

    @Test
    void givenAModeToggle_whenNoSizeIsSet_thenItIsRefused() {
        // given
        SwModeToggle toggle = new SwModeToggle("theme");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> toggle.setSize(null));
    }

    @Test
    void givenAPopover_whenItRenders_thenItsTriggerHasTheDefaultSize() {
        // given
        SwPopover popover = popover();

        // when
        tester.startComponentInPage(popover);

        // then
        assertThat(size("trigger")).isNull();
    }

    @Test
    void givenAPopoverWithASmallTrigger_whenItRenders_thenItsTriggerIsSmall() {
        // given
        SwPopover popover = popover().setTriggerSize(ButtonBehavior.Size.SMALL);

        // when
        tester.startComponentInPage(popover);

        // then
        assertThat(size("trigger")).isEqualTo("sm");
    }

    @Test
    void givenADropdown_whenItRenders_thenItsTriggerHasTheDefaultSize() {
        // given
        SwDropdown<String> dropdown = dropdown();

        // when
        tester.startComponentInPage(dropdown);

        // then
        assertThat(size("trigger")).isNull();
    }

    @Test
    void givenADropdownWithAnExtraSmallTrigger_whenItRenders_thenItsTriggerIsExtraSmall() {
        // given
        SwDropdown<String> dropdown = dropdown().setTriggerSize(ButtonBehavior.Size.EXTRA_SMALL);

        // when
        tester.startComponentInPage(dropdown);

        // then
        assertThat(size("trigger")).isEqualTo("xs");
    }

    @Test
    void givenADialogWithATrigger_whenItRenders_thenItsTriggerAndFooterButtonsHaveTheDefaultSize() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Edit").setTrigger("Edit");

        // when
        tester.startComponentInPage(dialog);

        // then
        assertThat(size("trigger")).isNull();
        assertThat(size("cancel")).isNull();
        assertThat(size("confirm")).isNull();
    }

    @Test
    void givenADialogWithSmallTriggerAndButtons_whenItRenders_thenAllThreeAreSmallAndCancelStaysOutlined() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Edit").setTrigger("Edit")
                .setTriggerSize(ButtonBehavior.Size.SMALL).setButtonSize(ButtonBehavior.Size.SMALL);

        // when
        tester.startComponentInPage(dialog);

        // then
        assertThat(size("trigger")).isEqualTo("sm");
        assertThat(size("cancel")).isEqualTo("sm");
        assertThat(size("confirm")).isEqualTo("sm");
        assertThat(tester.getTagByWicketId("cancel").getAttribute("data-variant")).isEqualTo("outline");
    }

    @Test
    void givenADialog_whenItsButtonsGetAnIconSizeOrNoSize_thenItIsRefused() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Edit");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> dialog.setButtonSize(ButtonBehavior.Size.ICON));
        assertThatIllegalArgumentException().isThrownBy(() -> dialog.setButtonSize(null));
    }

    @ParameterizedTest
    @EnumSource(value = ButtonBehavior.Size.class, names = {"EXTRA_SMALL", "SMALL", "LARGE"})
    void givenASheetWithAButtonSize_whenItRenders_thenItsConfirmButtonHasThatSize(ButtonBehavior.Size buttons) {
        // given
        SwSheet sheet = new SwSheet("dialog", "Edit").setButtonSize(buttons).setTriggerSize(ButtonBehavior.Size.SMALL);

        // when
        tester.startComponentInPage(sheet);

        // then
        assertThat(size("confirm")).isEqualTo(buttons.value());
    }

    @ParameterizedTest
    @EnumSource(value = ButtonBehavior.Size.class, names = {"EXTRA_SMALL", "SMALL", "LARGE"})
    void givenAConfirmDialogWithAButtonSize_whenItRenders_thenItsCancelButtonHasThatSize(ButtonBehavior.Size buttons) {
        // given
        SwConfirmDialog confirm = new SwConfirmDialog("dialog").setButtonSize(buttons).setTriggerSize(ButtonBehavior.Size.SMALL);

        // when
        tester.startComponentInPage(confirm);

        // then
        assertThat(size("cancel")).isEqualTo(buttons.value());
    }

    @Test
    void givenMenuLabelsPlainInsetAndFlushOnAnInsetTemplate_whenTheyRender_thenOnlyTheInsetOneIsInset() {
        // given
        WebMarkupContainer group = new WebMarkupContainer("group");
        group.add(label("plain", Sw.Behaviors.dropdownMenuLabel()),
                label("inset", Sw.Behaviors.dropdownMenuLabel().setInset(true)),
                label("flush", Sw.Behaviors.dropdownMenuLabel().setInset(false)));

        // when
        tester.startComponentInPage(group, Markup.of("<div wicket:id='group'><div wicket:id='plain'></div>"
                + "<div wicket:id='inset'></div><div wicket:id='flush' data-inset='true'></div></div>"));

        // then
        TagTester inset = tester.getTagByWicketId("inset");
        assertThat(inset.getAttribute("class")).isEqualTo("sw-dropdown-menu-label");
        assertThat(inset.getAttribute("data-inset")).isEqualTo("true");
        assertThat(tester.getTagByWicketId("plain").getAttribute("data-inset")).isNull();
        assertThat(tester.getTagByWicketId("flush").getAttribute("data-inset")).isNull();
    }
}
