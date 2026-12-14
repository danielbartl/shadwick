package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.behaviors.SidebarBehavior;
import dev.jbaby.shadwick.behaviors.SidebarActionBehavior;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Component;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.authorization.strategies.page.SimplePageAuthorizationStrategy;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class SwAppLayoutTest {
    private WicketTester tester;

    @BeforeEach
    void before() {
        tester = new WicketTester(new MockApplication() {
            @Override
            protected void init() {
                super.init();
                Shadwick.install(this);
                getCspSettings().blocking().strict();
            }
        });
        tester.getApplication().getSecuritySettings().setAuthorizationStrategy(new SimplePageAuthorizationStrategy(Secret.class, WebPage.class) {
            @Override
            protected boolean isAuthorized() {
                return false;
            }
        });
    }

    @AfterEach
    void after() {
        if (tester.getLastResponse() != null) assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> tags(String attribute, String value) {
        return TagTester.createTagsByAttribute(html(), attribute, value, false);
    }

    private String topBar() {
        return tester.getTagByWicketId("topNav").getValue();
    }

    private String sidebarMenuId() {
        return TagTester.createTagByAttribute(tester.getTagByWicketId("sidebar").getValue(), "wicket:id", "menu").getAttribute("id");
    }

    private static IModel<String> countingDetaches(AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public String getObject() {
                return "More for <Inbox>";
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    private static MenuItem leaf() {
        return MenuItem.of("Leaf", LayoutPage.class).withBadge("2").withIcon("mail");
    }

    private static MenuItem parent(MenuItem leaf) {
        return MenuItem.of("Parent", LayoutPage.class).withChildren(leaf).withIcon("folder").withPanelOnly(true).withBadge("New");
    }

    public static class Secret extends WebPage {
    }

    public static class LayoutPage extends SwAppLayout {
        final Model<Integer> count = Model.of(3);
        int actions;

        public LayoutPage() {
            this(new PageParameters());
        }

        public LayoutPage(PageParameters parameters) {
            super(parameters);
            add(new Label("heading", "Page content"));
        }

        public LayoutPage(IModel<?> model) {
            super(model);
            add(new Label("heading", "Page content"));
        }

        @Override
        protected IModel<List<MenuItem>> sidebarMenuItemsModel() {
            return Model.ofList(List.of(MenuItem.of("Inbox", getClass(), new PageParameters().set("view", "inbox")).withIcon("mail").withBadge(count),
                    MenuItem.group("Workspace", MenuItem.submenu("Projects",
                            MenuItem.of("Recent", getClass(), new PageParameters().set("view", "recent")),
                            MenuItem.of("Secret child", Secret.class)).withIcon("folder"),
                            MenuItem.of("Settings", getClass(), new PageParameters().set("view", "settings")).withIcon("settings")
                                    .withChildren(MenuItem.of("Billing", getClass(), new PageParameters().set("view", "billing")))),
                    MenuItem.submenu("Secret submenu", MenuItem.of("Secret", Secret.class)),
                    MenuItem.of("Phone help", WebPage.class).withPanelOnly(true)));
        }

        @Override
        protected Component newMenuAction(String id, MenuItem item) {
            if (!"Inbox".equals(item.label().getObject())) return super.newMenuAction(id, item);
            return new AjaxLink<Void>(id) {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    actions++;
                    count.setObject(0);
                    target.add(getSidebar().getMenu());
                }
            }.add(AttributeModifier.replace("aria-label", "Mark Inbox as read"));
        }

        @Override
        protected Component newGroupAction(String id, MenuItem group) {
            return new AjaxLink<Void>(id) {
                @Override
                public void onClick(AjaxRequestTarget target) {
                    actions++;
                    count.setObject(5);
                    target.add(getSidebar().getMenu());
                }
            }.add(AttributeModifier.replace("aria-label", "Add workspace item"));
        }
    }

    /** A layout mounted at {@code /reports} whose sidebar links to URLs; WicketTester's filter is at {@code /servlet}. */
    public static class UrlLayoutPage extends LayoutPage {
        @Override
        protected IModel<List<MenuItem>> sidebarMenuItemsModel() {
            return Model.ofList(List.of(MenuItem.of("Reports", "/servlet/reports"), MenuItem.of("Tickets", "/servlet/tickets")));
        }
    }

    @Test
    void givenTheBrowserAtTheSidebarLinksPath_whenTheLayoutRenders_thenThatLinkGoesThereAndIsCurrent() {
        // given
        tester.getApplication().mountPage("/reports", UrlLayoutPage.class);

        // when
        tester.startPage(UrlLayoutPage.class);

        // then
        assertThat(TagTester.createTagsByAttribute(html(), "aria-current", "page", false)).singleElement().satisfies(tag -> {
            assertThat(tag.getValue()).contains(">Reports<");
            assertThat(tag.getAttribute("href")).isEqualTo("/context/servlet/reports");
        });
    }

    public static class HeaderPage extends LayoutPage {
        public HeaderPage(PageParameters parameters) {
            super(parameters);
        }

        @Override
        protected SidebarBehavior.Placement sidebarPlacement() {
            return SidebarBehavior.Placement.HEADER;
        }
    }

    public static class StartPage extends LayoutPage {
        public StartPage(PageParameters parameters) {
            super(parameters);
        }

        @Override
        protected Component newTopNavStart(String id) {
            return new Label(id, "Projects / Board");
        }
    }

    public static class HeaderStartPage extends StartPage {
        public HeaderStartPage(PageParameters parameters) {
            super(parameters);
        }

        @Override
        protected SidebarBehavior.Placement sidebarPlacement() {
            return SidebarBehavior.Placement.HEADER;
        }
    }

    public static class WrongStartPage extends LayoutPage {
        public WrongStartPage(PageParameters parameters) {
            super(parameters);
        }

        @Override
        protected Component newTopNavStart(String id) {
            return new Label("breadcrumb", "Projects");
        }
    }

    @Test
    void givenNoStart_whenTheLayoutRenders_thenTheTopBarShowsTheTriggerAndThenTheAppName() {
        // given
        Class<LayoutPage> page = LayoutPage.class;

        // when
        tester.startPage(page);

        // then
        assertThat(topBar()).doesNotContain("sw-separator", "sw-app-layout-start", "topNavStart", "topNavSeparator");
        assertThat(tester.getTagByWicketId("appName").getAttribute("class")).isEqualTo("sw-app-name");
        assertThat(topBar().indexOf("wicket:id=\"trigger\"")).isLessThan(topBar().indexOf("wicket:id=\"appName\""));
    }

    @Test
    void givenNoStartAndTheHeaderPlacement_whenTheLayoutRenders_thenTheTopBarHasNoSeparatorOrStart() {
        // given
        Class<HeaderPage> page = HeaderPage.class;

        // when
        tester.startPage(page, new PageParameters());

        // then
        assertThat(topBar()).doesNotContain("sw-separator", "sw-app-layout-start");
    }

    @ParameterizedTest
    @ValueSource(classes = {StartPage.class, HeaderStartPage.class})
    void givenAStart_whenTheLayoutRenders_thenItReplacesTheAppNameAfterADecorativeVerticalSeparator(Class<? extends LayoutPage> page) {
        // given
        var parameters = new PageParameters();

        // when
        tester.startPage(page, parameters);

        // then
        assertThat(tags("wicket:id", "appName")).isEmpty();
        TagTester separator = tester.getTagByWicketId("topNavSeparator");
        assertThat(separator.getAttribute("class")).contains("sw-separator");
        assertThat(separator.getAttribute("data-orientation")).isEqualTo("vertical");
        assertThat(separator.getAttribute("role")).isEqualTo("none");
        TagTester start = tester.getTagByWicketId("topNavStart");
        assertThat(start.getAttribute("class")).isEqualTo("sw-app-layout-start");
        assertThat(start.getValue()).isEqualTo("Projects / Board");
    }

    @ParameterizedTest
    @ValueSource(classes = {StartPage.class, HeaderStartPage.class})
    void givenAStart_whenTheLayoutRenders_thenTheTopBarHasTheTriggerSeparatorStartAndEndInThatOrder(Class<? extends LayoutPage> page) {
        // given
        var parameters = new PageParameters();

        // when
        tester.startPage(page, parameters);

        // then
        String header = topBar();
        assertThat(header.indexOf("wicket:id=\"trigger\"")).isLessThan(header.indexOf("wicket:id=\"topNavSeparator\""));
        assertThat(header.indexOf("wicket:id=\"topNavSeparator\"")).isLessThan(header.indexOf("wicket:id=\"topNavStart\""));
        assertThat(header.indexOf("wicket:id=\"topNavStart\"")).isLessThan(header.indexOf("sw-site-header-end"));
    }

    @Test
    void givenAStartAndTheHeaderPlacement_whenTheLayoutRenders_thenTheNavigationIsInTheHeader() {
        // given
        Class<HeaderStartPage> page = HeaderStartPage.class;

        // when
        tester.startPage(page, new PageParameters());

        // then
        assertThat(tester.getTagByWicketId("headerNavigation").getAttribute("data-placement")).isEqualTo("header");
    }

    @Test
    void givenAStartWithAnotherId_whenTheLayoutRenders_thenItFailsNamingTheFactoryAndBothIds() {
        // given
        Class<WrongStartPage> page = WrongStartPage.class;

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> tester.startPage(page, new PageParameters()))
                .withMessageContaining("newTopNavStart").withMessageContaining("\"topNavStart\"").withMessageContaining("breadcrumb");
    }

    @Test
    void givenAGermanSession_whenTheLayoutRenders_thenItShowsThePagesContentAndTheGermanAppTitleInAGermanDocument() {
        // given
        tester.getSession().setLocale(Locale.GERMANY);

        // when
        tester.startPage(LayoutPage.class);

        // then
        assertThat(tester.getTagByWicketId("heading").getValue()).isEqualTo("Page content");
        assertThat(tester.getTagByWicketId("appTitle").getValue()).isEqualTo("Shadwick-Anwendung");
        assertThat(TagTester.createTagByName(html(), "html").getAttribute("lang")).isEqualTo("de-DE");
    }

    @Test
    void whenTheLayoutRenders_thenItHasOneFocusableMainAndASkipLinkToIt() {
        // when
        tester.startPage(LayoutPage.class);

        // then
        assertThat(tags("wicket:id", "main")).singleElement().satisfies(tag -> {
            assertThat(tag.getName()).isEqualTo("main");
            assertThat(tag.getAttribute("id")).isEqualTo("sw-main");
            assertThat(tag.getAttribute("tabindex")).isEqualTo("-1");
        });
        assertThat(tester.getTagByWicketId("skip").getAttribute("href")).isEqualTo("#sw-main");
    }

    @Test
    void whenTheLayoutRenders_thenTheModeScriptLoadsBeforeTheStylesAndTheSidebarAndAppearanceMenuArePopovers() {
        // when
        tester.startPage(LayoutPage.class);

        // then
        assertThat(html().indexOf("js/theme")).isLessThan(html().indexOf("css/shadwick"));
        assertThat(tags("popover", "auto")).hasSize(2);
    }

    @Test
    void whenTheLayoutRenders_thenSubclassesCanReachItsProviderAndTopBar() {
        // when
        LayoutPage page = tester.startPage(LayoutPage.class);

        // then
        assertThat(page.getProvider()).isNotNull();
        assertThat(page.getTopNav()).isNotNull();
    }

    @Test
    void givenTheParametersOfANestedPage_whenTheLayoutRenders_thenItsLinkIsCurrentAndItsGroupAndSubmenuAreOpen() {
        // given
        var parameters = new PageParameters().set("view", "recent");

        // when
        LayoutPage page = tester.startPage(LayoutPage.class, parameters);

        // then
        assertThat(page.getPageParameters().get("view").toString()).isEqualTo("recent");
        assertThat(tags("aria-current", "page")).singleElement().satisfies(tag -> assertThat(tag.getValue()).contains("Recent"));
        assertThat(tags("wicket:id", "submenu").get(0).getAttribute("open")).isNotNull();
        assertThat(tester.getTagByWicketId("details").getAttribute("open")).isNotNull();
    }

    @Test
    void givenPagesTheUserMayNotSee_whenTheLayoutRenders_thenTheirEntriesAreLeftOutAndNoEntryIsAMenuItem() {
        // given
        var parameters = new PageParameters().set("view", "recent");

        // when
        tester.startPage(LayoutPage.class, parameters);

        // then
        assertThat(html()).doesNotContain("Secret child", "Secret submenu", ">Secret<");
        assertThat(tester.getTagByWicketId("sidebar").getValue()).doesNotContain("role=\"menuitem");
    }

    @Test
    void givenTheParametersOfASectionsChild_whenTheLayoutRenders_thenTheChildIsCurrentAndTheSectionKeepsItsLinkBesideANamedDisclosure() {
        // given
        var parameters = new PageParameters().set("view", "billing");

        // when
        tester.startPage(LayoutPage.class, parameters);

        // then
        assertThat(tags("aria-current", "page")).singleElement().satisfies(tag -> assertThat(tag.getValue()).contains("Billing"));
        var submenuSummaries = tags("wicket:id", "summary").stream()
                .filter(tag -> !tag.getAttribute("class").contains("sw-sidebar-group-label")).toList();
        assertThat(submenuSummaries.get(0).getAttribute("aria-label")).isNull();
        assertThat(submenuSummaries.get(1).getAttribute("aria-label")).isEqualTo("Settings pages");
        assertThat(html()).contains("view=settings", "sw-sidebar-menu-sub-collapsible");
    }

    @Test
    void givenAnEntryOnlyForThePanel_whenTheLayoutRenders_thenItIsMarkedSo() {
        // given
        var parameters = new PageParameters();

        // when
        tester.startPage(LayoutPage.class, parameters);

        // then
        assertThat(tags("data-panel-only", "")).hasSize(1);
    }

    @Test
    void givenAnEntrysAction_whenItIsClicked_thenItRunsAndOnlyTheMenuIsReplacedWithoutTheBadge() {
        // given
        LayoutPage page = tester.startPage(LayoutPage.class);
        String menu = sidebarMenuId();

        // when
        tester.clickLink(page.getSidebar().getPageRelativePath() + ":menu:items:0:action");

        // then
        assertThat(page.actions).isEqualTo(1);
        assertThat(html()).contains("<component id=\"" + menu + "\"").doesNotContain("sw-sidebar-menu-badge");
    }

    @Test
    void givenAGroupsAction_whenItIsClicked_thenItRunsAndTheMenuShowsTheNewBadge() {
        // given
        LayoutPage page = tester.startPage(LayoutPage.class);
        String sidebar = page.getSidebar().getPageRelativePath();
        tester.clickLink(sidebar + ":menu:items:0:action");

        // when
        tester.clickLink(sidebar + ":menu:items:1:group:groupAction");

        // then
        assertThat(page.actions).isEqualTo(2);
        assertThat(html()).contains(">5</span>");
    }

    @Test
    void givenTheHeaderPlacement_whenTheLayoutRenders_thenOneNavigationIsInTheHeaderAndOneMainBelowIt() {
        // given
        Class<HeaderPage> page = HeaderPage.class;

        // when
        tester.startPage(page, new PageParameters());

        // then
        assertThat(topBar()).contains("wicket:id=\"headerNavigation\"");
        assertThat(tester.getTagByWicketId("headerNavigation").getAttribute("data-placement")).isEqualTo("header");
        assertThat(html()).contains("sw-sidebar-inset").doesNotContain("wicket:id=\"sidebar\"");
        assertThat(tags("wicket:id", "main")).hasSize(1);
    }

    @Test
    void givenTheHeaderPlacement_whenTheLayoutRenders_thenTheBrandAndThePanelOnlyEntryAreOnlyForThePanel() {
        // given
        Class<HeaderPage> page = HeaderPage.class;

        // when
        tester.startPage(page, new PageParameters());

        // then
        assertThat(tags("data-panel-only", "")).hasSize(2);
    }

    @Test
    void givenAPageModel_whenTheLayoutRenders_thenThePageKeepsItAndTheAppTitleIsntBoundToIt() {
        // given
        var page = new LayoutPage(Model.of("Page model"));

        // when
        tester.startPage(page);

        // then
        assertThat(page.getDefaultModelObject()).isEqualTo("Page model");
        assertThat(tester.getTagByWicketId("appTitle").getValue()).isEqualTo("Shadwick Application");
    }

    @Test
    void givenALinkWithBadgeAndIcon_whenChildrenAPanelOnlyMarkAndANewBadgeAreAdded_thenItHasThemAll() {
        // given
        MenuItem leaf = leaf();

        // when
        MenuItem parent = parent(leaf);

        // then
        assertThat(parent.children()).containsExactly(leaf);
        assertThat(parent.panelOnly()).isTrue();
        assertThat(parent.badge().getObject()).isEqualTo("New");
    }

    @Test
    void whenAnEntryIsMadeWithOatsConstructorAndNoChildren_thenItHasNone() {
        // when
        MenuItem old = new MenuItem(Model.of("Old"), LayoutPage.class, null, null, List.of());

        // then
        assertThat(old.children()).isEmpty();
    }

    @Test
    void whenASubmenuIsEmptyTooDeepOrHoldsAGroup_thenItIsRefused() {
        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> MenuItem.submenu("Empty"));
        assertThatIllegalArgumentException().isThrownBy(() -> MenuItem.submenu("Too deep", parent(leaf())));
        assertThatIllegalArgumentException().isThrownBy(() -> MenuItem.submenu("Group", MenuItem.group("G", leaf())));
    }

    @Test
    void givenAGroupWhoseLabelMustNotBeRead_whenItIsNestedInAGroup_thenItIsRefusedWithoutReadingTheLabel() {
        // given
        IModel<String> unloaded = () -> {
            throw new AssertionError("Validation must not load a label");
        };

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> MenuItem.group("Nested", MenuItem.group(unloaded, leaf())));
    }

    @Test
    void whenAGroupGetsChildrenOrASubmenuABadge_thenItIsRefused() {
        // when / then
        assertThatIllegalStateException().isThrownBy(() -> MenuItem.group("G", leaf()).withChildren(leaf()));
        assertThatIllegalStateException().isThrownBy(() -> MenuItem.submenu("S", leaf()).withBadge("1"));
    }

    @Test
    void givenDeniedChildrenParentsAndSubmenus_whenTheSidebarRenders_thenOnlyTheAllowedParentRemainsWithoutAnEmptyDisclosure() {
        // given
        SwSidebar sidebar = new SwSidebar("sidebar", Model.ofList(List.of(
                MenuItem.of("Allowed parent", WebPage.class).withChildren(MenuItem.of("Hidden child", Secret.class)),
                MenuItem.of("Denied parent", Secret.class).withChildren(MenuItem.of("Public child", WebPage.class)),
                MenuItem.group("Empty section", MenuItem.submenu("Empty submenu", MenuItem.of("Private", Secret.class))))));

        // when
        tester.startComponentInPage(sidebar, Markup.of("<nav wicket:id='sidebar'></nav>"));

        // then
        assertThat(html()).contains("Allowed parent").doesNotContain("Denied parent", "Public child", "Hidden child", "Empty section", "Empty submenu");
        assertThat(tags("wicket:id", "submenu")).isEmpty();
    }

    @Test
    void givenTheApplicationsDisabledActionWithANameModel_whenTheActionBehaviorStylesIt_thenItIsNamedEscapedNativelyDisabledAndTheModelDetached() {
        // given
        AtomicInteger detaches = new AtomicInteger();
        WebMarkupContainer action = new WebMarkupContainer("action");
        action.setEnabled(false);
        action.add(new SidebarActionBehavior(SidebarActionBehavior.Kind.MENU).setLabel(countingDetaches(detaches)).setShowOnHover(true));

        // when
        tester.startComponentInPage(action, Markup.of("<button wicket:id='action'><svg aria-hidden='true'></svg></button>"));

        // then
        var tag = tester.getTagByWicketId("action");
        assertThat(tag.getAttribute("aria-label")).isEqualTo("More for <Inbox>");
        assertThat(tag.getAttribute("disabled")).isNotNull();
        assertThat(html()).contains("More for &lt;Inbox&gt;").doesNotContain("sw-button");
        assertThat(detaches.get()).isPositive();
    }
}
