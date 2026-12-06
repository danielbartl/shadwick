package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.DropdownMenuBehavior;
import dev.jbaby.shadwick.behaviors.DropdownMenuItemBehavior;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxEventBehavior;
import org.apache.wicket.core.request.handler.ListenerInvocationNotAllowedException;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.link.ExternalLink;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.IModel;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class SwDropdownTest {
    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester trigger() {
        return tester.getTagByWicketId("trigger");
    }

    private TagTester menu() {
        return tester.getTagByWicketId("menu");
    }

    private List<TagTester> menuItems() {
        return TagTester.createTagsByAttribute(html(), "role", "menuitem", false);
    }

    private void refresh() {
        tester.clickLink("refresh");
    }

    /** Delete as a destructive item and Disabled as a disabled one. */
    private static SwDropdown<String> customItems() {
        return SwDropdown.of("dropdown", Model.of("Actions"), Model.ofList(List.of("Delete", "Disabled")), (item, value) -> {
            item.add(new Label("label", value));
            if ("Disabled".equals(value)) item.setEnabled(false);
            else item.getBehaviors(DropdownMenuItemBehavior.class).getFirst().setVariant(DropdownMenuItemBehavior.Variant.DESTRUCTIVE);
        });
    }

    /** A list model of "One" that counts its detaches in counts[0]. */
    private static IModel<List<String>> countingItems(int[] counts) {
        return new IModel<>() {
            @Override
            public List<String> getObject() {
                return List.of("One");
            }

            @Override
            public void detach() {
                counts[0]++;
            }
        };
    }

    /** A label model that counts its detaches in counts[1]. */
    private static Model<String> countingLabel(int[] counts) {
        return new Model<>("Actions") {
            @Override
            public void detach() {
                counts[1]++;
            }
        };
    }

    /** "Edit <item>" and "Export" from a list the test can change; the refresh button re-renders the dropdown. */
    public static class MenuPage extends WebPage implements IMarkupResourceStreamProvider {
        final List<String> chosen = new ArrayList<>();
        final IModel<List<String>> choices = Model.ofList(new ArrayList<>(List.of("Edit <item>", "Export")));
        final SwDropdown<String> dropdown = SwDropdown.of("dropdown", "Actions", choices, value -> value,
                (target, value) -> chosen.add(value));

        public MenuPage() {
            add(dropdown);
            add(SwButton.onClick("refresh", "Refresh", target -> target.add(dropdown)));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><div wicket:id='dropdown'></div><button wicket:id='refresh'></button></body></html>");
        }
    }

    /** The application's own trigger and menu: a label, a separator, a disabled link, a checkbox item and a checked radio item. */
    public static class ComposedPage extends WebPage implements IMarkupResourceStreamProvider {
        final WebMarkupContainer trigger = new WebMarkupContainer("trigger");
        final WebMarkupContainer menu = new WebMarkupContainer("menu");
        final Model<Boolean> checked = Model.of(false);
        final DropdownMenuBehavior behavior = Sw.Behaviors.dropdownMenu(trigger).setAlign(DropdownMenuBehavior.Align.END);

        public ComposedPage() {
            add(trigger);
            menu.add(behavior);
            add(menu);
            menu.add(new Label("heading", "Display").add(Sw.Behaviors.dropdownMenuLabel()));
            menu.add(new WebMarkupContainer("separator").add(Sw.Behaviors.dropdownMenuSeparator()));
            menu.add(new ExternalLink("link", "https://example.org/", "Documentation").add(Sw.Behaviors.dropdownMenuItem()).setEnabled(false));
            WebMarkupContainer selected = new WebMarkupContainer("checked");
            selected.add(Sw.Behaviors.dropdownMenuCheckboxItem(checked));
            selected.add(AjaxEventBehavior.onEvent("click", target -> {
                checked.setObject(!checked.getObject());
                target.add(selected);
            }));
            selected.setOutputMarkupId(true);
            menu.add(selected);
            menu.add(new WebMarkupContainer("radio").add(Sw.Behaviors.dropdownMenuRadioItem(Model.of(true))));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><button wicket:id='trigger' type='button'>View</button><div wicket:id='menu'>"
                    + "<div wicket:id='heading'></div><div wicket:id='separator'></div><a wicket:id='link'></a>"
                    + "<button wicket:id='checked' type='button'>Compact</button><button wicket:id='radio' type='button'>Name</button></div></body></html>");
        }
    }

    @Test
    void whenADropdownRenders_thenItsTriggerIsAClosedMenuButtonThatSubmitsNothing() {
        // when
        tester.startPage(MenuPage.class);

        // then
        assertThat(trigger().getAttribute("type")).isEqualTo("button");
        assertThat(trigger().getAttribute("aria-haspopup")).isEqualTo("menu");
        assertThat(trigger().getAttribute("aria-expanded")).isEqualTo("false");
    }

    @Test
    void whenADropdownRenders_thenTheTriggerAndTheNativePopoverMenuAreConnectedBothWays() {
        // when
        tester.startPage(MenuPage.class);

        // then
        assertThat(trigger().getAttribute("popovertarget")).isEqualTo(menu().getAttribute("id"));
        assertThat(trigger().getAttribute("aria-controls")).isEqualTo(menu().getAttribute("id"));
        assertThat(menu().getAttribute("aria-labelledby")).isEqualTo(trigger().getAttribute("id"));
        assertThat(menu().getAttribute("role")).isEqualTo("menu");
        assertThat(menu().getAttribute("popover")).isEqualTo("auto");
    }

    @Test
    void whenADropdownRenders_thenTheMenuOpensBelowAtTheStartAndTheDropdownHasAnId() {
        // when
        tester.startPage(MenuPage.class);

        // then
        assertThat(menu().getAttribute("data-side")).isEqualTo("bottom");
        assertThat(menu().getAttribute("data-align")).isEqualTo("start");
        assertThat(tester.getTagByWicketId("dropdown").getAttribute("id")).isNotBlank();
    }

    @Test
    void givenAnItemWithMarkupCharacters_whenTheDropdownRenders_thenItIsAnEscapedMenuItem() {
        // given
        MenuPage page = new MenuPage();

        // when
        tester.startPage(page);

        // then
        assertThat(tester.getTagsByWicketId("label").getFirst().getValue()).isEqualTo("Edit &lt;item&gt;");
        assertThat(tester.getTagByWicketId("items").getAttribute("role")).isEqualTo("menuitem");
        assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @Test
    void givenADropdown_whenAnItemIsClicked_thenItsActionRunsWithTheItem() {
        // given
        MenuPage page = tester.startPage(MenuPage.class);

        // when
        tester.executeAjaxEvent("dropdown:menu:items:1", "click");

        // then
        assertThat(page.chosen).containsExactly("Export");
    }

    @Test
    void givenADropdown_whenAnItemIsClicked_thenTheBrowserClosesTheMenu() {
        // given
        tester.startPage(MenuPage.class);
        String menu = menu().getAttribute("id");

        // when
        tester.executeAjaxEvent("dropdown:menu:items:1", "click");

        // then
        assertThat(html()).contains("Shadwick.closePopover(\"" + menu + "\")");
    }

    @Test
    void givenItemsPopulatedByTheApplication_whenTheDropdownRenders_thenOneIsDestructiveAndTheOtherDisabled() {
        // given
        var dropdown = customItems();

        // when
        tester.startComponentInPage(dropdown);

        // then
        assertThat(menuItems()).hasSize(2);
        assertThat(menuItems().get(0).getAttribute("data-variant")).isEqualTo("destructive");
        assertThat(menuItems().get(1).getAttribute("disabled")).isNotNull();
        assertThat(menuItems().get(1).getAttribute("aria-disabled")).isEqualTo("true");
    }

    @Test
    void givenAChangedList_whenTheDropdownIsRefreshed_thenItIsReplacedWithTheNewItems() {
        // given
        MenuPage page = tester.startPage(MenuPage.class);
        String dropdown = tester.getTagByWicketId("dropdown").getAttribute("id");
        page.choices.setObject(new ArrayList<>(List.of("Archive")));

        // when
        refresh();

        // then
        assertThat(html()).contains("<component id=\"" + dropdown + "\"");
        assertThat(tester.getTagsByWicketId("label").getFirst().getValue()).isEqualTo("Archive");
        assertThat(menuItems()).hasSize(1);
    }

    @Test
    void givenARefreshedList_whenItsNewItemIsClicked_thenItsActionRunsWithIt() {
        // given
        MenuPage page = tester.startPage(MenuPage.class);
        page.choices.setObject(new ArrayList<>(List.of("Archive")));
        refresh();

        // when
        tester.executeAjaxEvent("dropdown:menu:items:0", "click");

        // then
        assertThat(page.chosen).containsExactly("Archive");
    }

    @Test
    void givenAnItemDisabledSinceItWasRendered_whenItIsCalled_thenWicketRefusesIt() {
        // given
        MenuPage page = tester.startPage(MenuPage.class);
        var item = page.dropdown.get("menu:items:1");
        item.setEnabled(false);

        // when / then
        assertThatExceptionOfType(ListenerInvocationNotAllowedException.class)
                .isThrownBy(() -> tester.executeBehavior(item.getBehaviors(AjaxEventBehavior.class).getFirst()));
        assertThat(page.chosen).isEmpty();
    }

    @Test
    void givenNoItemsLeft_whenTheDropdownIsRefreshed_thenTheTriggerIsDisabled() {
        // given
        MenuPage page = tester.startPage(MenuPage.class);
        page.choices.setObject(new ArrayList<>());

        // when
        refresh();

        // then
        assertThat(trigger().getAttribute("disabled")).isNotNull();
    }

    @Test
    void givenAnEmptyDropdownGivenAnItemAgain_whenItIsRefreshed_thenTheTriggerIsEnabled() {
        // given
        MenuPage page = tester.startPage(MenuPage.class);
        page.choices.setObject(new ArrayList<>());
        refresh();
        page.choices.setObject(new ArrayList<>(List.of("Available")));

        // when
        refresh();

        // then
        assertThat(trigger().getAttribute("disabled")).isNull();
    }

    @ParameterizedTest
    @CsvSource({"TOP, top", "BOTTOM, bottom", "START, left", "END, right"})
    void givenASide_whenTheDropdownRenders_thenTheMenuIsOnThatPhysicalSide(DropdownMenuBehavior.Side side, String expected) {
        // given
        var dropdown = SwDropdown.of("dropdown", "Actions", Model.ofList(List.of("One")), x -> x, (target, value) -> { }).setSide(side);

        // when
        tester.startComponentInPage(dropdown);

        // then
        assertThat(menu().getAttribute("data-side")).isEqualTo(expected);
    }

    @Test
    void givenItemAndLabelModels_whenADisabledDropdownRenders_thenBothAreDetached() {
        // given
        int[] detached = {0, 0};
        var dropdown = SwDropdown.of("dropdown", countingLabel(detached), countingItems(detached), x -> x, (target, value) -> { });
        dropdown.setEnabled(false);

        // when
        tester.startComponentInPage(dropdown);

        // then
        assertThat(detached[0]).isPositive();
        assertThat(detached[1]).isPositive();
    }

    @Test
    void givenADisabledDropdown_whenItRenders_thenItsTriggerIsDisabled() {
        // given
        var dropdown = SwDropdown.of("dropdown", "Actions", Model.ofList(List.of("One")), x -> x, (target, value) -> { });
        dropdown.setEnabled(false);

        // when
        tester.startComponentInPage(dropdown);

        // then
        assertThat(trigger().getAttribute("disabled")).isNotNull();
    }

    @Test
    void givenTheApplicationsMenu_whenItRenders_thenItsDisabledLinkHasNoAddressAndTheItemsHaveTheirRoles() {
        // given
        ComposedPage page = new ComposedPage();

        // when
        tester.startPage(page);

        // then
        assertThat(tester.getTagByWicketId("link").getAttribute("href")).isNull();
        assertThat(tester.getTagByWicketId("link").getAttribute("aria-disabled")).isEqualTo("true");
        assertThat(tester.getTagByWicketId("checked").getAttribute("role")).isEqualTo("menuitemcheckbox");
        assertThat(tester.getTagByWicketId("radio").getAttribute("role")).isEqualTo("menuitemradio");
        assertThat(tester.getTagByWicketId("separator").getAttribute("role")).isEqualTo("separator");
    }

    @Test
    void givenCheckboxAndRadioItemsBoundToModels_whenTheMenuRenders_thenTheyAreCheckedAsTheirModelsSay() {
        // given
        ComposedPage page = new ComposedPage();

        // when
        tester.startPage(page);

        // then
        assertThat(tester.getTagByWicketId("checked").getAttribute("aria-checked")).isEqualTo("false");
        assertThat(tester.getTagByWicketId("radio").getAttribute("aria-checked")).isEqualTo("true");
    }

    @Test
    void givenAnUncheckedCheckboxItem_whenItIsClicked_thenItsModelAndItsCheckedStateChange() {
        // given
        ComposedPage page = tester.startPage(ComposedPage.class);

        // when
        tester.executeAjaxEvent("menu:checked", "click");

        // then
        assertThat(page.checked.getObject()).isTrue();
        assertThat(tester.getTagByWicketId("checked").getAttribute("aria-checked")).isEqualTo("true");
    }

    @Test
    void givenTheMenuBehaviorRemoved_whenThePageRendersAgain_thenTheTriggerLosesOnlyTheMenuConnection() {
        // given
        ComposedPage page = tester.startPage(ComposedPage.class);
        page.menu.remove(page.behavior);

        // when
        tester.startPage(page);

        // then
        assertThat(trigger().getAttribute("popovertarget")).isNull();
        assertThat(trigger().getAttribute("type")).isEqualTo("button");
    }
}
