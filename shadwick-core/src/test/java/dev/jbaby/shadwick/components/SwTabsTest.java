package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.TabsBehavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class SwTabsTest {
    private static final String MARKUP = "<div wicket:id='tabs'><div wicket:id='tablist'><button wicket:id='tabButtons'>"
            + "<span wicket:id='tabLabel'></span></button></div><div wicket:id='tabPanels'><span wicket:id='panelContent'></span></div></div>";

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
    }

    @AfterEach
    void after() {
        if (tester.getLastResponse() != null) assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<TagTester> tags(String role) {
        return TagTester.createTagsByAttribute(html(), "role", role, false);
    }

    private void render(SwTabs<?> tabs) {
        tester.startComponentInPage(tabs, Markup.of(MARKUP));
    }

    private static SwTabs<String> tabs() {
        return Sw.Components.tabs("tabs", Model.ofList(List.of("<Account>", "Password", "History")),
                (item, title) -> item.add(new Label("tabLabel", title)), (item, title) -> item.add(new Label("panelContent", title + " content")));
    }

    /** Account, a disabled Password and a hidden History tab, each a link to its own address. */
    private static SwTabs<String> linkedTabs() {
        return new SwTabs<>("tabs", Model.ofList(List.of("Account", "Password", "History"))) {
            @Override
            protected void populateTab(ListItem<String> item) {
                item.add(new Label("tabLabel", item.getModelObject()));
            }

            @Override
            protected void populatePanel(ListItem<String> item) {
                item.add(new Label("panelContent", item.getModelObject()));
            }

            @Override
            protected CharSequence tabUrl(String item, int index) {
                return "/settings?tab=" + index;
            }

            @Override
            protected boolean isTabEnabled(String item, int index) {
                return index != 1;
            }

            @Override
            protected boolean isTabVisible(String item, int index) {
                return index != 2;
            }
        };
    }

    /** A model of these titles that counts its reads and detaches. */
    private static IModel<List<String>> counting(List<String> titles, AtomicInteger reads, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public List<String> getObject() {
                reads.incrementAndGet();
                return titles;
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    @Test
    void givenThreeTabs_whenTheyRender_thenEachTabControlsItsPanelAndIsLabelledByIt() {
        // given
        SwTabs<String> tabs = tabs();

        // when
        render(tabs);

        // then
        assertThat(tags("tab")).hasSize(3);
        assertThat(tags("tabpanel")).hasSize(3);
        for (int i = 0; i < 3; i++) {
            TagTester tab = tags("tab").get(i);
            TagTester panel = tags("tabpanel").get(i);
            assertThat(tab.getAttribute("aria-controls")).isEqualTo(panel.getAttribute("id"));
            assertThat(panel.getAttribute("aria-labelledby")).isEqualTo(tab.getAttribute("id"));
        }
    }

    @Test
    void givenTheSecondTabSelectedOnTheServer_whenTheTabsRender_thenOnlyItIsSelectedAndOnlyItsPanelIsShown() {
        // given
        SwTabs<String> tabs = tabs().setSelectedTab(1);

        // when
        render(tabs);

        // then
        assertThat(tags("tab")).extracting(tab -> tab.getAttribute("aria-selected")).containsExactly("false", "true", "false");
        assertThat(tags("tabpanel")).extracting(panel -> panel.getAttribute("hidden")).containsExactly("hidden", null, "hidden");
    }

    @Test
    void givenTabs_whenTheyRender_thenEachTabIsAButtonThatSubmitsNothing() {
        // given
        SwTabs<String> tabs = tabs();

        // when
        render(tabs);

        // then
        assertThat(tags("tab")).extracting(tab -> tab.getAttribute("type")).containsOnly("button");
    }

    @Test
    void givenALabel_whenTheTabsRender_thenItLabelsTheTabList() {
        // given
        SwTabs<String> tabs = tabs().setLabel("Settings");

        // when
        render(tabs);

        // then
        assertThat(tags("tablist").get(0).getAttribute("aria-label")).isEqualTo("Settings");
    }

    @Test
    void givenATitleWithMarkupCharacters_whenTheTabsRender_thenItIsEscaped() {
        // given
        SwTabs<String> tabs = tabs();

        // when
        render(tabs);

        // then
        assertThat(tester.getTagsByWicketId("tabLabel").get(0).getValue()).isEqualTo("&lt;Account&gt;");
        assertThat(html()).doesNotContain("<Account>");
    }

    @Test
    void givenVerticalManuallyActivatedLineTabs_whenTheyRender_thenTheOptionsAreDataAndAriaAttributes() {
        // given
        SwTabs<String> tabs = tabs().setOrientation(TabsBehavior.Orientation.VERTICAL)
                .setActivation(TabsBehavior.Activation.MANUAL).setVariant(TabsBehavior.Variant.LINE);

        // when
        render(tabs);

        // then
        TagTester root = tester.getTagByWicketId("tabs");
        assertThat(root.getAttribute("data-orientation")).isEqualTo("vertical");
        assertThat(root.getAttribute("data-activation")).isEqualTo("manual");
        assertThat(tags("tablist").get(0).getAttribute("aria-orientation")).isEqualTo("vertical");
        assertThat(tags("tablist").get(0).getAttribute("data-variant")).isEqualTo("line");
    }

    @Test
    void givenTabsWithAddressesAndAHiddenTab_whenTheyRender_thenTheHiddenTabAndItsPanelAreLeftOut() {
        // given
        SwTabs<String> tabs = linkedTabs();

        // when
        render(tabs);

        // then
        assertThat(tags("tab")).hasSize(2);
        assertThat(tags("tabpanel")).hasSize(2);
        assertThat(html()).doesNotContain("History");
    }

    @Test
    void givenTabsWithAddresses_whenTheyRender_thenAnEnabledTabIsALinkToItsAddress() {
        // given
        SwTabs<String> tabs = linkedTabs();

        // when
        render(tabs);

        // then
        assertThat(tags("tab").get(0).getName()).isEqualTo("a");
        assertThat(tags("tab").get(0).getAttribute("href")).isEqualTo("/settings?tab=0");
    }

    @Test
    void givenTheDisabledTabSelected_whenTheTabsRender_thenTheFirstEnabledTabIsSelectedAndTheDisabledOneHasNoAddress() {
        // given
        SwTabs<String> tabs = linkedTabs().setSelectedTab(1);

        // when
        render(tabs);

        // then
        assertThat(tags("tab").get(0).getAttribute("aria-selected")).isEqualTo("true");
        assertThat(tags("tab").get(1).getAttribute("href")).isNull();
        assertThat(tags("tab").get(1).getAttribute("aria-disabled")).isEqualTo("true");
    }

    @Test
    void givenAListModel_whenTheTabsRender_thenItIsReadOnceForTabsAndPanelsAndDetached() {
        // given
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();
        IModel<List<String>> model = counting(List.of("One", "Two"), reads, detaches);

        // when
        render(SwTabs.of("tabs", model, (item, title) -> item.add(new Label("tabLabel", title)),
                (item, title) -> item.add(new Label("panelContent", title))));

        // then
        assertThat(reads.get()).isEqualTo(1);
        assertThat(detaches.get()).isPositive();
    }

    @Test
    void givenASelectionPastTheEnd_whenTheTabsRender_thenTheFirstTabIsSelected() {
        // given
        SwTabs<String> tabs = tabs().setSelectedTab(99);

        // when
        render(tabs);

        // then
        assertThat(tags("tab").get(0).getAttribute("aria-selected")).isEqualTo("true");
    }

    @Test
    void givenNoTabs_whenTheyRender_thenThereAreNoTabsOrPanels() {
        // given
        SwTabs<String> tabs = SwTabs.of("tabs", Model.ofList(List.<String>of()), (item, title) -> { }, (item, title) -> { });

        // when
        render(tabs);

        // then
        assertThat(tags("tab")).isEmpty();
        assertThat(tags("tabpanel")).isEmpty();
    }

    @Test
    void givenTabs_whenANegativeTabIsSelected_thenItIsRefused() {
        // given
        SwTabs<String> tabs = tabs();

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> tabs.setSelectedTab(-1));
    }
}
