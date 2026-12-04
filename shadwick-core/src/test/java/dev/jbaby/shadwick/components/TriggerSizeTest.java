package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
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

import static org.assertj.core.api.Assertions.*;

/** Sizes for the buttons that composed components own (roadmap O5), and inset dropdown menu labels. */
class TriggerSizeTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() { tester = new WicketTester(); }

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

    @Test
    void aThemeToggleTakesTheIconSizesOnly() {
        tester.startComponentInPage(new SwThemeToggle("theme"));
        assertThat(size("trigger")).isEqualTo("icon");

        tester.startComponentInPage(new SwThemeToggle("theme").setSize(ButtonBehavior.Size.ICON_SMALL));
        assertThat(size("trigger")).isEqualTo("icon-sm");
        tester.startComponentInPage(new SwThemeToggle("theme").setPresentation(SwThemeToggle.Presentation.BUTTON)
                .setSize(ButtonBehavior.Size.ICON_LARGE));
        assertThat(size("button")).isEqualTo("icon-lg");

        for (ButtonBehavior.Size text : List.of(ButtonBehavior.Size.DEFAULT, ButtonBehavior.Size.SMALL, ButtonBehavior.Size.LARGE)) {
            assertThatIllegalArgumentException().isThrownBy(() -> new SwThemeToggle("theme").setSize(text));
        }
        assertThatIllegalArgumentException().isThrownBy(() -> new SwThemeToggle("theme").setSize(null));
    }

    @Test
    void aPopoverAndADropdownSizeTheirTrigger() {
        tester.startComponentInPage(new SwPopover("filters", "Filters", id -> new Label(id, "Only overdue")));
        assertThat(size("trigger")).isNull();
        tester.startComponentInPage(new SwPopover("filters", "Filters", id -> new Label(id, "Only overdue"))
                .setTriggerSize(ButtonBehavior.Size.SMALL));
        assertThat(size("trigger")).isEqualTo("sm");

        var choices = Model.ofList(List.of("Edit", "Export"));
        tester.startComponentInPage(SwDropdown.of("dropdown", "Actions", choices, value -> value, (target, value) -> { }));
        assertThat(size("trigger")).isNull();
        tester.startComponentInPage(SwDropdown.of("dropdown", "Actions", choices, value -> value, (target, value) -> { })
                .setTriggerSize(ButtonBehavior.Size.EXTRA_SMALL));
        assertThat(size("trigger")).isEqualTo("xs");
    }

    @Test
    void aDialogSizesItsTriggerAndItsFooterButtons() {
        tester.startComponentInPage(new SwDialog("dialog", "Edit").setTrigger("Edit"));
        assertThat(size("trigger")).isNull();
        assertThat(size("cancel")).isNull();
        assertThat(size("confirm")).isNull();

        tester.startComponentInPage(new SwDialog("dialog", "Edit").setTrigger("Edit")
                .setTriggerSize(ButtonBehavior.Size.SMALL).setButtonSize(ButtonBehavior.Size.SMALL));
        assertThat(size("trigger")).isEqualTo("sm");
        assertThat(size("cancel")).isEqualTo("sm");
        assertThat(size("confirm")).isEqualTo("sm");
        assertThat(tester.getTagByWicketId("cancel").getAttribute("data-variant")).isEqualTo("outline");

        assertThatIllegalArgumentException().isThrownBy(() -> new SwDialog("dialog", "Edit").setButtonSize(ButtonBehavior.Size.ICON));
        assertThatIllegalArgumentException().isThrownBy(() -> new SwDialog("dialog", "Edit").setButtonSize(null));
    }

    @ParameterizedTest
    @EnumSource(value = ButtonBehavior.Size.class, names = {"EXTRA_SMALL", "SMALL", "LARGE"})
    void aSheetAndAConfirmDialogKeepTheirOwnType(ButtonBehavior.Size buttons) {
        SwSheet sheet = new SwSheet("dialog", "Edit").setButtonSize(buttons).setTriggerSize(ButtonBehavior.Size.SMALL);
        tester.startComponentInPage(sheet);
        assertThat(size("confirm")).isEqualTo(buttons.value());

        SwConfirmDialog confirm = new SwConfirmDialog("dialog").setButtonSize(buttons).setTriggerSize(ButtonBehavior.Size.SMALL);
        tester.startComponentInPage(confirm);
        assertThat(size("cancel")).isEqualTo(buttons.value());
    }

    @Test
    void aMenuLabelCanBeInset() {
        WebMarkupContainer plain = new WebMarkupContainer("plain");
        plain.add(Sw.Behaviors.dropdownMenuLabel());
        WebMarkupContainer inset = new WebMarkupContainer("inset");
        inset.add(Sw.Behaviors.dropdownMenuLabel().setInset(true));
        WebMarkupContainer flush = new WebMarkupContainer("flush");
        flush.add(Sw.Behaviors.dropdownMenuLabel().setInset(false));
        WebMarkupContainer group = new WebMarkupContainer("group");
        group.add(plain, inset, flush);
        tester.startComponentInPage(group, Markup.of("<div wicket:id='group'><div wicket:id='plain'></div>"
                + "<div wicket:id='inset'></div><div wicket:id='flush' data-inset='true'></div></div>"));

        TagTester insetTag = tester.getTagByWicketId("inset");
        assertThat(insetTag.getAttribute("class")).isEqualTo("sw-dropdown-menu-label");
        assertThat(insetTag.getAttribute("data-inset")).isEqualTo("true");
        assertThat(tester.getTagByWicketId("plain").getAttribute("data-inset")).isNull();
        assertThat(tester.getTagByWicketId("flush").getAttribute("data-inset")).isNull();
    }
}
