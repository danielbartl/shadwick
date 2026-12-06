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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Roadmap O10: per-entry size, look, disabled state, badge labels and group options; the trigger's look. */
class SidebarOptionsTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private void render(MenuItem... items) {
        render(new SwSidebar("sidebar", Model.ofList(List.of(items))));
    }

    private void render(SwSidebar sidebar) {
        tester.startComponentInPage(sidebar, Markup.of("<nav wicket:id='sidebar'></nav>"));
    }

    private TagTester link(String text) {
        return TagTester.createTagsByAttribute(html(), "wicket:id", "link", false).stream()
                .filter(tag -> tag.getValue().contains(text)).findFirst().orElseThrow();
    }

    private List<TagTester> badgeLabels() {
        return TagTester.createTagsByAttribute(html(), "wicket:id", "badgeLabel", false);
    }

    private static MenuItem[] plainEntries() {
        return new MenuItem[] {MenuItem.of("Inbox", WebPage.class).withBadge("3"), MenuItem.group("Team", MenuItem.of("Members", WebPage.class))};
    }

    /** A small sidebar with a large outlined entry, an entry without a size and a default-sized entry with a sub-menu. */
    private static SwSidebar sizedSidebar() {
        return new SwSidebar("sidebar", Model.ofList(List.of(
                MenuItem.of("Acme", WebPage.class).withSize(MenuItem.Size.LARGE).withVariant(MenuItem.Variant.OUTLINE),
                MenuItem.of("Inbox", WebPage.class),
                MenuItem.of("Reports", WebPage.class).withSize(MenuItem.Size.DEFAULT).withChildren(MenuItem.of("Revenue", WebPage.class)))))
                .setSize(MenuItem.Size.SMALL);
    }

    private static MenuItem[] labelledBadges() {
        return new MenuItem[] {MenuItem.of("Inbox", WebPage.class).withBadge("12").withBadgeLabel("12 unread messages"),
                MenuItem.of("Drafts", WebPage.class).withBadge(Model.of(0)).withBadgeLabel("No drafts")};
    }

    private static MenuItem openGroupWithoutIcon() {
        return MenuItem.group("Projects", MenuItem.of("Website", WebPage.class)).withCollapsible(false).withIconHidden(true);
    }

    @Test
    void givenEntriesWithoutOptions_whenTheSidebarRenders_thenTheyHaveNoOptionAttributesAndGroupsCollapse() {
        // given
        MenuItem[] entries = plainEntries();

        // when
        render(entries);

        // then
        assertThat(tester.getTagByWicketId("menu").getValue()).doesNotContain("data-size", "data-variant", "aria-disabled", "data-icon-hidden");
        assertThat(link("Inbox").getAttribute("href")).isNotBlank();
        assertThat(TagTester.createTagByName(html(), "details").getAttribute("class")).isEqualTo("sw-sidebar-group-collapsible");
    }

    @Test
    void givenABadgeWithoutALabel_whenTheSidebarRenders_thenScreenReadersHearTheBadge() {
        // given
        MenuItem[] entries = plainEntries();

        // when
        render(entries);

        // then
        assertThat(tester.getTagByWicketId("menuBadge").getAttribute("aria-hidden")).isNull();
    }

    @Test
    void givenAnEntryWithItsOwnSizeAndLook_whenTheSidebarRenders_thenItHasBoth() {
        // given
        SwSidebar sidebar = sizedSidebar();

        // when
        render(sidebar);

        // then
        assertThat(link("Acme").getAttribute("data-size")).isEqualTo("lg");
        assertThat(link("Acme").getAttribute("data-variant")).isEqualTo("outline");
    }

    @Test
    void givenASmallSidebar_whenItRenders_thenEntriesWithoutASizeAndSubMenuEntriesAreSmall() {
        // given
        SwSidebar sidebar = sizedSidebar();

        // when
        render(sidebar);

        // then
        assertThat(link("Inbox").getAttribute("data-size")).isEqualTo("sm");
        assertThat(link("Revenue").getAttribute("class")).isEqualTo("sw-sidebar-menu-sub-button");
        assertThat(link("Revenue").getAttribute("data-size")).isEqualTo("sm");
    }

    @Test
    void givenASmallSidebarWithADefaultSizedEntry_whenItRenders_thenThatEntryHasNoSize() {
        // given
        SwSidebar sidebar = sizedSidebar();

        // when
        render(sidebar);

        // then
        assertThat(link("Reports").getAttribute("data-size")).isNull();
    }

    @Test
    void givenADisabledEntry_whenTheSidebarRenders_thenItCantBeFollowedOrFocused() {
        // given
        MenuItem billing = MenuItem.of("Billing", WebPage.class).withDisabled(true);

        // when
        render(billing);

        // then
        TagTester tag = link("Billing");
        assertThat(tag.getName()).isEqualTo("a");
        assertThat(tag.getAttribute("href")).isNull();
        assertThat(tag.getAttribute("aria-disabled")).isEqualTo("true");
        assertThat(tag.getAttribute("tabindex")).isEqualTo("-1");
        assertThat(tag.getAttribute("aria-current")).isNull();
    }

    @Test
    void givenABadgeLabel_whenTheSidebarRenders_thenScreenReadersHearTheLabelInsteadOfTheBadge() {
        // given
        MenuItem[] entries = labelledBadges();

        // when
        render(entries);

        // then
        TagTester label = badgeLabels().getFirst();
        assertThat(label.getValue()).isEqualTo("12 unread messages");
        assertThat(label.getAttribute("hidden")).isNotNull();
        assertThat(link("Inbox").getAttribute("aria-describedby")).isEqualTo(label.getAttribute("id"));
        assertThat(tester.getTagByWicketId("menuBadge").getAttribute("aria-hidden")).isEqualTo("true");
    }

    @Test
    void givenALabelledBadgeHiddenForZero_whenTheSidebarRenders_thenItsLabelIsLeftOutToo() {
        // given
        MenuItem[] entries = labelledBadges();

        // when
        render(entries);

        // then
        assertThat(badgeLabels()).hasSize(1);
        assertThat(link("Drafts").getAttribute("aria-describedby")).isNull();
    }

    @Test
    void givenAGroupThatStaysOpen_whenTheSidebarRenders_thenItHasAPlainLabelAndContentInsteadOfDetails() {
        // given
        MenuItem group = openGroupWithoutIcon();

        // when
        render(group);

        // then
        assertThat(html()).doesNotContain("<details", "<summary");
        TagTester content = tester.getTagByWicketId("details");
        assertThat(content.getName()).isEqualTo("div");
        assertThat(content.getAttribute("class")).isEqualTo("sw-sidebar-group-content");
        TagTester heading = tester.getTagByWicketId("summary");
        assertThat(heading.getName()).isEqualTo("div");
        assertThat(heading.getAttribute("class")).isEqualTo("sw-sidebar-group-label");
        assertThat(heading.getValue()).contains("Projects");
        assertThat(tester.getTagByWicketId("group").getAttribute("aria-labelledby")).isEqualTo(tester.getTagByWicketId("label").getAttribute("id"));
    }

    @Test
    void givenAGroupLeftOutOfTheIconStrip_whenTheSidebarRenders_thenItIsMarkedSo() {
        // given
        MenuItem group = openGroupWithoutIcon();

        // when
        render(group);

        // then
        assertThat(tester.getTagByWicketId("group").getAttribute("data-icon-hidden")).isNotNull();
    }

    @Test
    void givenALinkEntry_whenGroupOptionsAreSet_thenTheyAreRefused() {
        // given
        MenuItem link = MenuItem.of("Inbox", WebPage.class);

        // when / then
        assertThatIllegalStateException().isThrownBy(() -> link.withCollapsible(false));
        assertThatIllegalStateException().isThrownBy(() -> link.withIconHidden(true));
    }

    @Test
    void givenAGroup_whenABadgeLabelIsSet_thenItIsRefused() {
        // given
        MenuItem group = MenuItem.group("Team", MenuItem.of("Inbox", WebPage.class));

        // when / then
        assertThatIllegalStateException().isThrownBy(() -> group.withBadgeLabel("x"));
    }

    @Test
    void whenAnEntryIsMadeWithOatsConstructor_thenItHasNoOptions() {
        // when
        MenuItem old = new MenuItem(Model.of("Inbox"), WebPage.class, null, null, List.of());

        // then
        assertThat(old.collapsible()).isTrue();
        assertThat(old.disabled()).isFalse();
        assertThat(old.size()).isNull();
    }

    @Test
    void givenAnEntry_whenOptionsAreAddedOneAfterAnother_thenEachKeepsTheOthers() {
        // given
        MenuItem entry = new MenuItem(Model.of("Inbox"), WebPage.class, null, null, List.of());

        // when
        MenuItem changed = entry.withIcon("mail").withDisabled(true).withSize(MenuItem.Size.LARGE);

        // then
        assertThat(changed.icon().getObject()).isEqualTo("mail");
    }

    @Test
    void givenAnOutlinedSmallIconTrigger_whenItRenders_thenItHasThatLookAndSize() {
        // given
        SwSidebarTrigger trigger = new SwSidebarTrigger("trigger", new SwSidebar("sidebar"))
                .setVariant(ButtonBehavior.Variant.OUTLINE).setSize(ButtonBehavior.Size.ICON_SMALL);

        // when
        tester.startComponentInPage(trigger, Markup.of("<button wicket:id='trigger'></button>"));

        // then
        assertThat(tester.getTagByWicketId("trigger").getAttribute("data-variant")).isEqualTo("outline");
        assertThat(tester.getTagByWicketId("trigger").getAttribute("data-size")).isEqualTo("icon-sm");
    }

    @Test
    void givenATrigger_whenATextSizeIsSet_thenItIsRefused() {
        // given
        SwSidebarTrigger trigger = new SwSidebarTrigger("trigger", new SwSidebar("sidebar"));

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> trigger.setSize(ButtonBehavior.Size.SMALL));
    }
}
