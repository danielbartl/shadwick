package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

/** Roadmap O10: per-entry size, look, disabled state, badge labels and group options; the trigger's look. */
class SidebarOptionsTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() { tester = new WicketTester(); }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private String html() { return tester.getLastResponseAsString(); }

    private void render(SwSidebar sidebar) {
        tester.startComponentInPage(sidebar, Markup.of("<nav wicket:id='sidebar'></nav>"));
    }

    private TagTester link(String text) {
        return TagTester.createTagsByAttribute(html(), "wicket:id", "link", false).stream()
                .filter(tag -> tag.getValue().contains(text)).findFirst().orElseThrow();
    }

    @Test
    void entriesWithoutOptionsRenderAsBefore() {
        render(new SwSidebar("sidebar", Model.ofList(List.of(MenuItem.of("Inbox", WebPage.class).withBadge("3"),
                MenuItem.group("Team", MenuItem.of("Members", WebPage.class))))));
        String menu = tester.getTagByWicketId("menu").getValue();
        assertThat(menu).doesNotContain("data-size", "data-variant", "aria-disabled", "data-icon-hidden");
        assertThat(link("Inbox").getAttribute("href")).isNotBlank();
        assertThat(TagTester.createTagByName(html(), "details").getAttribute("class")).isEqualTo("sw-sidebar-group-collapsible");
        assertThat(tester.getTagByWicketId("menuBadge").getAttribute("aria-hidden")).isNull();
    }

    @Test
    void entriesTakeTheirOwnSizeAndLookOrTheSidebarsSize() {
        render(new SwSidebar("sidebar", Model.ofList(List.of(
                MenuItem.of("Acme", WebPage.class).withSize(MenuItem.Size.LARGE).withVariant(MenuItem.Variant.OUTLINE),
                MenuItem.of("Inbox", WebPage.class),
                MenuItem.of("Reports", WebPage.class).withSize(MenuItem.Size.DEFAULT)
                        .withChildren(MenuItem.of("Revenue", WebPage.class))))).setSize(MenuItem.Size.SMALL));
        assertThat(link("Acme").getAttribute("data-size")).isEqualTo("lg");
        assertThat(link("Acme").getAttribute("data-variant")).isEqualTo("outline");
        assertThat(link("Inbox").getAttribute("data-size")).isEqualTo("sm");
        assertThat(link("Reports").getAttribute("data-size")).isNull();
        // A sub-menu entry takes the sidebar's small size too
        assertThat(link("Revenue").getAttribute("class")).isEqualTo("sw-sidebar-menu-sub-button");
        assertThat(link("Revenue").getAttribute("data-size")).isEqualTo("sm");
    }

    @Test
    void aDisabledEntryCantBeFollowedOrFocused() {
        render(new SwSidebar("sidebar", Model.ofList(List.of(MenuItem.of("Billing", WebPage.class).withDisabled(true)))));
        TagTester billing = link("Billing");
        assertThat(billing.getName()).isEqualTo("a");
        assertThat(billing.getAttribute("href")).isNull();
        assertThat(billing.getAttribute("aria-disabled")).isEqualTo("true");
        assertThat(billing.getAttribute("tabindex")).isEqualTo("-1");
        assertThat(billing.getAttribute("aria-current")).isNull();
    }

    @Test
    void aBadgeLabelIsWhatScreenReadersHear() {
        render(new SwSidebar("sidebar", Model.ofList(List.of(
                MenuItem.of("Inbox", WebPage.class).withBadge("12").withBadgeLabel("12 unread messages"),
                MenuItem.of("Drafts", WebPage.class).withBadge(Model.of(0)).withBadgeLabel("No drafts")))));
        TagTester label = TagTester.createTagsByAttribute(html(), "wicket:id", "badgeLabel", false).getFirst();
        assertThat(label.getValue()).isEqualTo("12 unread messages");
        assertThat(label.getAttribute("hidden")).isNotNull();
        assertThat(link("Inbox").getAttribute("aria-describedby")).isEqualTo(label.getAttribute("id"));
        assertThat(tester.getTagByWicketId("menuBadge").getAttribute("aria-hidden")).isEqualTo("true");
        // A badge hidden for zero takes its label with it
        assertThat(TagTester.createTagsByAttribute(html(), "wicket:id", "badgeLabel", false)).hasSize(1);
        assertThat(link("Drafts").getAttribute("aria-describedby")).isNull();
    }

    @Test
    void aGroupCanStayOpenForGoodAndBeLeftOutOfTheIconStrip() {
        render(new SwSidebar("sidebar", Model.ofList(List.of(
                MenuItem.group("Projects", MenuItem.of("Website", WebPage.class)).withCollapsible(false).withIconHidden(true)))));
        TagTester group = tester.getTagByWicketId("group");
        assertThat(group.getAttribute("data-icon-hidden")).isNotNull();
        assertThat(html()).doesNotContain("<details", "<summary");
        TagTester content = tester.getTagByWicketId("details");
        assertThat(content.getName()).isEqualTo("div");
        assertThat(content.getAttribute("class")).isEqualTo("sw-sidebar-group-content");
        TagTester heading = tester.getTagByWicketId("summary");
        assertThat(heading.getName()).isEqualTo("div");
        assertThat(heading.getAttribute("class")).isEqualTo("sw-sidebar-group-label");
        assertThat(heading.getValue()).contains("Projects");
        assertThat(group.getAttribute("aria-labelledby")).isEqualTo(tester.getTagByWicketId("label").getAttribute("id"));
    }

    @Test
    void groupOptionsBelongToGroupsAndOldConstructorsStillWork() {
        MenuItem link = MenuItem.of("Inbox", WebPage.class);
        assertThatIllegalStateException().isThrownBy(() -> link.withCollapsible(false));
        assertThatIllegalStateException().isThrownBy(() -> link.withIconHidden(true));
        assertThatIllegalStateException().isThrownBy(() -> MenuItem.group("Team", link).withBadgeLabel("x"));

        MenuItem old = new MenuItem(Model.of("Inbox"), WebPage.class, null, null, List.of(), null, List.of(), false);
        assertThat(old.collapsible()).isTrue();
        assertThat(old.disabled()).isFalse();
        assertThat(old.size()).isNull();
        assertThat(old.withIcon("mail").withDisabled(true).withSize(MenuItem.Size.LARGE).icon().getObject()).isEqualTo("mail");
    }

    @Test
    void theTriggerTakesALookAndAnIconSize() {
        SwSidebar sidebar = new SwSidebar("sidebar");
        SwSidebarTrigger trigger = new SwSidebarTrigger("trigger", sidebar)
                .setVariant(ButtonBehavior.Variant.OUTLINE).setSize(ButtonBehavior.Size.ICON_SMALL);
        tester.startComponentInPage(trigger, Markup.of("<button wicket:id='trigger'></button>"));
        assertThat(tester.getTagByWicketId("trigger").getAttribute("data-variant")).isEqualTo("outline");
        assertThat(tester.getTagByWicketId("trigger").getAttribute("data-size")).isEqualTo("icon-sm");
        assertThatIllegalArgumentException().isThrownBy(() -> trigger.setSize(ButtonBehavior.Size.SMALL));
    }
}
