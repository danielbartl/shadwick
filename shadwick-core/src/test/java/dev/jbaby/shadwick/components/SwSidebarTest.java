package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.SidebarBehavior;
import dev.jbaby.shadwick.behaviors.SidebarProviderBehavior;
import jakarta.servlet.http.Cookie;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.authorization.strategies.page.SimplePageAuthorizationStrategy;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.link.AbstractLink;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class SwSidebarTest {
    private WicketTester tester;

    @BeforeEach
    void before() {
        tester = new WicketTester();
    }

    @AfterEach
    void after() {
        if (tester.getLastResponse() != null) assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private void render(SwSidebar sidebar) {
        tester.startComponentInPage(sidebar, Markup.of("<nav wicket:id='sidebar'></nav>"));
    }

    private void render(MenuItem... items) {
        render(new SwSidebar("sidebar", Model.ofList(List.of(items))));
    }

    private List<TagTester> tags(String attr, String value) {
        return TagTester.createTagsByAttribute(html(), attr, value, false);
    }

    private TagTester provider() {
        return tester.getTagByWicketId("provider");
    }

    private void provider(SidebarProviderBehavior behavior, String cookie) {
        if (cookie != null) tester.getRequest().addCookie(new Cookie("sw-sidebar-state", cookie));
        tester.startComponentInPage(new WebMarkupContainer("provider").add(behavior), Markup.of("<div wicket:id='provider'></div>"));
    }

    private WebPage restoredNavigationPage() {
        tester.startPage(NavigationPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        return (WebPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage()));
    }

    private static MenuItem team() {
        return MenuItem.group("Team", MenuItem.of("Members", WebPage.class));
    }

    private static IModel<List<MenuItem>> counting(AtomicInteger reads, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public List<MenuItem> getObject() {
                reads.incrementAndGet();
                return List.of(MenuItem.of("Home", WebPage.class));
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    /** A sidebar whose one entry is an Ajax link that counts its clicks and refreshes the menu. */
    private static SwSidebar withAjaxLink(AtomicInteger clicks) {
        return new SwSidebar("sidebar", Model.ofList(List.of(MenuItem.of("Refresh", WebPage.class)))) {
            @Override
            protected AbstractLink newMenuLink(String id, MenuItem entry) {
                return new AjaxLink<Void>(id) {
                    @Override
                    public void onClick(AjaxRequestTarget target) {
                        clicks.incrementAndGet();
                        target.add(getMenu());
                    }
                };
            }
        };
    }

    private static void denyPrivatePages(WicketTester tester) {
        tester.getApplication().getSecuritySettings().setAuthorizationStrategy(new SimplePageAuthorizationStrategy(PrivatePage.class, WebPage.class) {
            @Override
            protected boolean isAuthorized() {
                return false;
            }
        });
    }

    public static class PrivatePage extends WebPage {
    }

    /** A provider with a grouped sidebar (Current with a badge, Other), a trigger and a button that reads the badge. */
    public static class NavigationPage extends WebPage implements IMarkupResourceStreamProvider {
        final Model<Integer> count = Model.of(4);
        final SwSidebar sidebar;

        public NavigationPage() {
            this(new PageParameters());
        }

        public NavigationPage(PageParameters parameters) {
            super(parameters);
            sidebar = new SwSidebar("sidebar", Model.ofList(List.of(MenuItem.group("Workspace",
                    MenuItem.of("Current", NavigationPage.class, new PageParameters().set("tab", "inbox")).withBadge(count),
                    MenuItem.of("Other", NavigationPage.class, new PageParameters().set("tab", "other"))))));
            var provider = new WebMarkupContainer("provider");
            provider.add(Sw.Behaviors.sidebarProvider());
            add(provider);
            provider.add(sidebar);
            provider.add(new SwSidebarTrigger("trigger", sidebar));
            provider.add(SwButton.onClick("read", "Read", target -> {
                count.setObject(0);
                target.add(sidebar.getMenu());
            }));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='provider'><nav wicket:id='sidebar'></nav>"
                    + "<button wicket:id='trigger'></button><button wicket:id='read'></button></div></body></html>");
        }
    }

    /**
     * A page mounted at {@code /tickets} with entries for URLs: the browser is at {@code /servlet/tickets} relative to
     * the servlet context, as WicketTester maps Wicket's filter to {@code /servlet}.
     */
    public static class UrlNavigationPage extends WebPage implements IMarkupResourceStreamProvider {
        public UrlNavigationPage() {
            SwSidebar sidebar = new SwSidebar("sidebar", Model.ofList(List.of(MenuItem.group("Workspace",
                    MenuItem.of("Tickets", "/servlet/tickets/?status=open"),
                    MenuItem.of("New ticket", "/servlet/tickets/new"),
                    MenuItem.of("Elsewhere", "https://example.com/servlet/tickets")))));
            add(sidebar);
            add(SwButton.onClick("refresh", "Refresh", target -> target.add(sidebar.getMenu())));
            add(new Link<Void>("newTicket") {
                @Override
                public void onClick() {
                    setResponsePage(new NewTicketPage());
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><nav wicket:id='sidebar'></nav>"
                    + "<button wicket:id='refresh'></button><a wicket:id='newTicket'>New</a></body></html>");
        }
    }

    /** The same sidebar on a page mounted at {@code /tickets/new}, which {@link UrlNavigationPage} opens as an instance. */
    public static class NewTicketPage extends UrlNavigationPage {
    }

    private void openUrlNavigationPage() {
        tester.getApplication().mountPage("/tickets", UrlNavigationPage.class);
        tester.startPage(UrlNavigationPage.class);
    }

    private TagTester linkTo(String label) {
        return TagTester.createTagsByAttribute(html(), "wicket:id", "link", false).stream()
                .filter(tag -> tag.getValue().contains(">" + label + "<")).findFirst().orElseThrow();
    }

    @Test
    void givenAnEntryWithAPath_whenTheSidebarRenders_thenItLinksToThePathUnderTheContextPath() {
        // given
        MenuItem entry = MenuItem.of("Reports", "/reports?year=2026");

        // when
        render(entry);

        // then
        assertThat(linkTo("Reports").getAttribute("href")).isEqualTo("/context/reports?year=2026");
    }

    @Test
    void givenAnEntryWithAFullUrl_whenTheSidebarRenders_thenItLinksThereAsItIs() {
        // given
        MenuItem entry = MenuItem.of(Model.of("Help"), Model.of("https://example.com/help"));

        // when
        render(entry);

        // then
        assertThat(linkTo("Help").getAttribute("href")).isEqualTo("https://example.com/help");
    }

    @Test
    void givenTheBrowserAtAnEntrysPath_whenTheSidebarRenders_thenOnlyThatLinkIsCurrentAndItsGroupOpen() {
        // given
        tester.getApplication().mountPage("/tickets", UrlNavigationPage.class);

        // when
        tester.startPage(UrlNavigationPage.class);

        // then
        assertThat(tags("aria-current", "page")).singleElement().satisfies(tag -> assertThat(tag.getValue()).contains(">Tickets<"));
        assertThat(tester.getTagByWicketId("details").getAttribute("open")).isNotNull();
    }

    @Test
    void givenTheBrowserAtAnEntrysPath_whenAnAjaxRequestUpdatesTheMenu_thenTheLinkStaysCurrent() {
        // given
        openUrlNavigationPage();

        // when
        tester.clickLink("refresh");

        // then
        assertThat(tags("aria-current", "page")).singleElement().satisfies(tag -> assertThat(tag.getValue()).contains(">Tickets<"));
    }

    @Test
    void givenALinkToAnotherPageInstance_whenWicketRendersItBeforeRedirecting_thenTheNewPagesEntryIsCurrent() {
        // given
        tester.getApplication().mountPage("/tickets/new", NewTicketPage.class);
        openUrlNavigationPage();

        // when
        tester.clickLink("newTicket");

        // then
        assertThat(tags("aria-current", "page")).singleElement().satisfies(tag -> assertThat(tag.getValue()).contains(">New ticket<"));
    }

    @Test
    void givenPagesTheUserMayNotOpen_whenTheSidebarHasAnEntryWithAUrl_thenItIsShown() {
        // given
        denyPrivatePages(tester);

        // when
        render(MenuItem.of("Private", PrivatePage.class), MenuItem.of("Reports", "/reports"));

        // then
        assertThat(html()).contains(">Reports<").doesNotContain(">Private<");
    }

    @Test
    void givenAnEntryWithAUrl_whenItHasABadgeOrIsASubmenuChild_thenItIsAccepted() {
        // given
        MenuItem reports = MenuItem.of("Reports", "/reports").withBadge("3");

        // when
        render(MenuItem.submenu("Analytics", reports));

        // then
        assertThat(linkTo("Reports").getAttribute("href")).isEqualTo("/context/reports");
        assertThat(html()).contains(">3<");
    }

    @Test
    void whenAnEntryHasBothAPageAndAUrlOrAUrlWithPageParameters_thenItIsRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new MenuItem(Model.of("A"), WebPage.class, null, Model.of("/a"),
                null, List.of(), null, List.of(), false, false, null, null, null, false, true));
        assertThatIllegalArgumentException().isThrownBy(() -> new MenuItem(Model.of("A"), null, new PageParameters(), Model.of("/a"),
                null, List.of(), null, List.of(), false, false, null, null, null, false, true));
    }

    @Test
    void givenARestoredPage_whenItRenders_thenItsGroupedSidebarIsCompleteAndConnected() {
        // given
        WebPage restored = restoredNavigationPage();

        // when
        tester.startPage(restored);

        // then
        assertThat(html()).contains("Workspace", "Current");
        assertThat(tester.getTagByWicketId("close").getAttribute("popovertarget")).isEqualTo(tester.getTagByWicketId("sidebar").getAttribute("id"));
        assertThat(tester.getTagByWicketId("group").getAttribute("aria-labelledby")).isEqualTo(tester.getTagByWicketId("label").getAttribute("id"));
    }

    @Test
    void givenALinkWithABadgeAndAnIcon_whenTheSidebarRenders_thenItIsANamedPopoverNavWithoutMenuRoles() {
        // given
        MenuItem inbox = MenuItem.of("<Inbox>", WebPage.class).withBadge("3").withIcon("mail");

        // when
        render(inbox);

        // then
        TagTester nav = tester.getTagByWicketId("sidebar");
        assertThat(nav.getName()).isEqualTo("nav");
        assertThat(nav.getAttribute("popover")).isEqualTo("auto");
        assertThat(nav.getAttribute("aria-label")).isEqualTo("Main navigation");
        assertThat(html()).contains("&lt;Inbox&gt;").doesNotContain("role=\"menu");
    }

    @Test
    void givenALinkWithABadgeAndAnIcon_whenTheSidebarRenders_thenTheLinkHasAnAddressALabelTooltipAndIsDescribedByTheBadge() {
        // given
        MenuItem inbox = MenuItem.of("<Inbox>", WebPage.class).withBadge("3").withIcon("mail");

        // when
        render(inbox);

        // then
        TagTester link = tester.getTagByWicketId("link");
        assertThat(link.getAttribute("href")).isNotBlank();
        assertThat(link.getAttribute("data-tooltip-mode")).isEqualTo("label");
        assertThat(link.getAttribute("aria-describedby")).isEqualTo(tester.getTagByWicketId("menuBadge").getAttribute("id"));
    }

    @Test
    void givenZeroBlankAndNoBadges_whenTheSidebarRenders_thenNoBadgeIsShownOrDescribesALink() {
        // given
        MenuItem[] entries = {MenuItem.of("A", WebPage.class).withBadge(Model.of(0)), MenuItem.of("B", WebPage.class).withBadge("  "),
                MenuItem.of("C", WebPage.class)};

        // when
        render(entries);

        // then
        assertThat(tags("wicket:id", "menuBadge")).isEmpty();
        assertThat(tags("wicket:id", "link")).allSatisfy(tag -> assertThat(tag.getAttribute("aria-describedby")).isNull());
    }

    @Test
    void givenAGroup_whenTheSidebarRenders_thenItIsLabelledNativeDetailsWithItsEntries() {
        // given
        MenuItem group = team();

        // when
        render(group);

        // then
        assertThat(tester.getTagByWicketId("details").getName()).isEqualTo("details");
        assertThat(tester.getTagByWicketId("group").getAttribute("aria-labelledby")).isNotBlank();
        assertThat(html()).contains("Members", "Team");
    }

    @Test
    void givenAGroupWithoutTheCurrentPage_whenTheSidebarRenders_thenItIsClosed() {
        // given
        MenuItem group = team();

        // when
        render(group);

        // then
        assertThat(tester.getTagByWicketId("details").getAttribute("open")).isNull();
    }

    @Test
    void givenGroupsOpen_whenTheSidebarIsAsked_thenItSaysSo() {
        // given
        var sidebar = new SwSidebar("sidebar");

        // when
        sidebar.setGroupsOpen(true);

        // then
        assertThat(sidebar.isGroupsOpen()).isTrue();
    }

    @Test
    void givenGroupsOpen_whenTheSidebarRenders_thenEveryGroupIsOpen() {
        // given
        var sidebar = new SwSidebar("sidebar", Model.ofList(List.of(team(), MenuItem.group("Help", MenuItem.of("Support", WebPage.class)))))
                .setGroupsOpen(true);

        // when
        render(sidebar);

        // then
        assertThat(tags("wicket:id", "details")).hasSize(2).allSatisfy(details -> assertThat(details.getAttribute("open")).isNotNull());
    }

    @Test
    void givenPagesTheUserMayNotSee_whenTheSidebarRenders_thenTheirLinksAndGroupsWithoutOtherEntriesAreLeftOut() {
        // given
        denyPrivatePages(tester);

        // when
        render(MenuItem.of("Secret", PrivatePage.class), MenuItem.group("Hidden group", MenuItem.of("Private", PrivatePage.class)),
                MenuItem.group("Mixed", MenuItem.of("Public", WebPage.class), MenuItem.of("Hidden child", PrivatePage.class)));

        // then
        assertThat(html()).contains("Mixed", "Public").doesNotContain("Secret", "Hidden group", "Hidden child", ">Private<");
    }

    @Test
    void givenTheCurrentPagesParameters_whenTheSidebarRenders_thenItsLinkIsCurrentAndItsGroupOpen() {
        // given
        var parameters = new PageParameters().set("tab", "inbox");

        // when
        tester.startPage(NavigationPage.class, parameters);

        // then
        assertThat(tags("aria-current", "page")).singleElement().satisfies(tag -> assertThat(tag.getValue()).contains("Current"));
        assertThat(tester.getTagByWicketId("details").getAttribute("open")).isNotNull();
    }

    @Test
    void givenParametersNoEntryLinksTo_whenTheSidebarRenders_thenNoLinkIsCurrentAndTheGroupIsClosed() {
        // given
        var parameters = new PageParameters().set("tab", "absent");

        // when
        tester.startPage(NavigationPage.class, parameters);

        // then
        assertThat(tags("aria-current", "page")).isEmpty();
        assertThat(tester.getTagByWicketId("details").getAttribute("open")).isNull();
    }

    @Test
    void givenABadge_whenItsCountDropsToZeroAndTheMenuIsRefreshedOverAjax_thenOnlyTheMenuIsReplacedWithoutTheBadge() {
        // given
        tester.startPage(NavigationPage.class);
        String menu = tester.getTagByWicketId("menu").getAttribute("id");

        // when
        tester.clickLink("provider:read");

        // then
        assertThat(html()).contains("<component id=\"" + menu + "\"", "sw-sidebar-menu").doesNotContain("sw-sidebar-menu-badge");
    }

    @Test
    void whenThePageRenders_thenTheTriggerAndTheCloseButtonTargetTheSidebarsId() {
        // when
        tester.startPage(NavigationPage.class);

        // then
        String id = tester.getTagByWicketId("sidebar").getAttribute("id");
        assertThat(tester.getTagByWicketId("trigger").getAttribute("popovertarget")).isEqualTo(id);
        assertThat(tester.getTagByWicketId("trigger").getAttribute("aria-controls")).isEqualTo(id);
        assertThat(tester.getTagByWicketId("close").getAttribute("popovertarget")).isEqualTo(id);
        assertThat(tester.getTagByWicketId("close").getAttribute("popovertargetaction")).isEqualTo("hide");
    }

    @Test
    void givenSideVariantCollapsingAndLabel_whenTheSidebarRenders_thenTheNavHasThem() {
        // given
        var sidebar = new SwSidebar("sidebar").setSide(SidebarBehavior.Side.END).setVariant(SidebarBehavior.Variant.FLOATING)
                .setCollapsible(SidebarBehavior.Collapsible.ICON).setLabel("Project navigation");

        // when
        render(sidebar);

        // then
        TagTester nav = tester.getTagByWicketId("sidebar");
        assertThat(nav.getAttribute("data-side")).isEqualTo("right");
        assertThat(nav.getAttribute("data-variant")).isEqualTo("floating");
        assertThat(nav.getAttribute("data-collapsible")).isEqualTo("icon");
        assertThat(nav.getAttribute("aria-label")).isEqualTo("Project navigation");
    }

    @Test
    void givenASidebar_whenAHeaderWithAnotherIdIsSet_thenItIsRefused() {
        // given
        SwSidebar sidebar = new SwSidebar("sidebar");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> sidebar.setHeader(new WebMarkupContainer("wrong")));
    }

    @Test
    void givenAHeaderAndAFooter_whenTheSidebarRenders_thenBothAreShown() {
        // given
        SwSidebar sidebar = new SwSidebar("sidebar");
        sidebar.setHeader(new WebMarkupContainer(SwSidebar.HEADER_ID));
        sidebar.setFooter(new WebMarkupContainer(SwSidebar.FOOTER_ID));

        // when
        render(sidebar);

        // then
        assertThat(tester.getTagByWicketId(SwSidebar.HEADER_ID)).isNotNull();
        assertThat(tester.getTagByWicketId(SwSidebar.FOOTER_ID)).isNotNull();
    }

    @Test
    void givenAnItemsModel_whenTheSidebarRenders_thenItIsReadOnceAndDetached() {
        // given
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();

        // when
        render(new SwSidebar("sidebar", counting(reads, detaches)));

        // then
        assertThat(reads.get()).isEqualTo(1);
        assertThat(detaches.get()).isPositive();
    }

    @Test
    void givenAnEntryFromOatsConstructor_whenAnIconAndABadgeAreAdded_thenItHasBoth() {
        // given
        MenuItem entry = new MenuItem(Model.of("A"), WebPage.class, null, null, null);

        // when
        MenuItem changed = entry.withIcon("house").withBadge("New");

        // then
        assertThat(changed.icon().getObject()).isEqualTo("house");
        assertThat(changed.badge().getObject()).isEqualTo("New");
    }

    @Test
    void whenAGroupIsEmptyNestedOrBadgedOrALinkHasNoPage_thenItIsRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> MenuItem.group("Empty"));
        assertThatIllegalArgumentException().isThrownBy(() -> MenuItem.group("Nested", MenuItem.group("Child", MenuItem.of("A", WebPage.class))));
        assertThatIllegalStateException().isThrownBy(() -> MenuItem.group("G", MenuItem.of("A", WebPage.class)).withBadge("1"));
        assertThatNullPointerException().isThrownBy(() -> MenuItem.of("Missing page", (Class<WebPage>) null));
    }

    @Test
    void givenACollapsedStateCookie_whenTheProviderRenders_thenItIsCollapsed() {
        // given
        var behavior = new SidebarProviderBehavior();

        // when
        provider(behavior, "collapsed");

        // then
        assertThat(provider().getAttribute("data-state")).isEqualTo("collapsed");
    }

    @Test
    void givenAnInvalidStateCookie_whenTheProviderRenders_thenItIsExpanded() {
        // given
        var behavior = new SidebarProviderBehavior();

        // when
        provider(behavior, "invalid");

        // then
        assertThat(provider().getAttribute("data-state")).isEqualTo("expanded");
    }

    @Test
    void givenAProviderThatDoesntRememberAndStartsCollapsed_whenItRendersWithAnExpandedCookie_thenItIsCollapsedAndSaysItDoesntRemember() {
        // given
        var behavior = new SidebarProviderBehavior().setRememberState(false).setDefaultState(SidebarProviderBehavior.State.COLLAPSED);

        // when
        provider(behavior, "expanded");

        // then
        assertThat(provider().getAttribute("data-state")).isEqualTo("collapsed");
        assertThat(provider().getAttribute("data-sidebar-remember")).isEqualTo("false");
    }

    @Test
    void whenACookieNameIsNoPlainName_thenItIsRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> new SidebarProviderBehavior().setCookieName("a;path=/"));
    }

    @Test
    void givenACustomAjaxLink_whenItIsClicked_thenItsActionRunsAndTheMenuIsReplacedWithTheSameAnatomy() {
        // given
        AtomicInteger clicks = new AtomicInteger();
        render(withAjaxLink(clicks));
        String menu = tester.getTagByWicketId("menu").getAttribute("id");

        // when
        tester.clickLink("sidebar:menu:items:0:link");

        // then
        assertThat(clicks.get()).isEqualTo(1);
        assertThat(html()).contains("<component id=\"" + menu + "\"", "Refresh", "sw-sidebar-menu-button");
    }

    @Test
    void givenAProviderWithItsOwnCookieName_whenItRenders_thenItReadsThatCookieAndNamesIt() {
        // given
        tester.getRequest().addCookie(new Cookie("project-navigation", "collapsed"));

        // when
        provider(new SidebarProviderBehavior().setCookieName("project-navigation"), "expanded");

        // then
        assertThat(provider().getAttribute("data-state")).isEqualTo("collapsed");
        assertThat(provider().getAttribute("data-sidebar-cookie")).isEqualTo("project-navigation");
    }

    @Test
    void givenTheApplicationsNavLabelledByAHeading_whenTheSidebarBehaviorStylesIt_thenItKeepsThatName() {
        // given
        var nav = new WebMarkupContainer("nav");
        nav.add(Sw.Behaviors.sidebar());

        // when
        tester.startComponentInPage(nav, Markup.of("<nav wicket:id='nav' aria-labelledby='workspace-title'></nav>"));

        // then
        assertThat(tester.getTagByWicketId("nav").getAttribute("aria-label")).isNull();
        assertThat(tester.getTagByWicketId("nav").getAttribute("aria-labelledby")).isEqualTo("workspace-title");
    }

    @Test
    void givenTheApplicationsNamedTrigger_whenTheTriggerBehaviorStylesIt_thenItKeepsItsName() {
        // given
        var trigger = new WebMarkupContainer("trigger");
        trigger.add(Sw.Behaviors.sidebarTrigger(new WebMarkupContainer("nav")));

        // when
        tester.startComponentInPage(trigger, Markup.of("<button wicket:id='trigger' aria-label='Open workspace navigation'></button>"));

        // then
        assertThat(tester.getTagByWicketId("trigger").getAttribute("aria-label")).isEqualTo("Open workspace navigation");
    }
}
