package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.ButtonGroupBehavior;
import dev.jbaby.shadwick.behaviors.DropdownMenuItemBehavior;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.core.request.handler.ListenerInvocationNotAllowedException;
import org.apache.wicket.ajax.AjaxEventBehavior;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.util.ListModel;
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
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ButtonActionsTest {
    private WicketTester tester;

    @BeforeEach
    void start() {
        tester = new WicketTester();
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester primary() {
        return tester.getTagByWicketId("primary");
    }

    private TagTester trigger() {
        return tester.getTagByWicketId("trigger");
    }

    private TagTester menu() {
        return tester.getTagByWicketId("menu");
    }

    private void refresh() {
        tester.clickLink("refresh");
    }

    private void choose(int action) {
        tester.executeAjaxEvent("split:menu:items:" + action, "click");
    }

    private void renderAgain() {
        tester.startPage(tester.getLastRenderedPage());
    }

    private void callListenerOf(String path) {
        tester.executeBehavior(tester.getComponentFromLastRenderedPage(path).getBehaviors(AjaxEventBehavior.class).getFirst());
    }

    /** A split button "Save" with "Draft" and a destructive "Discard"; the refresh button re-renders it over Ajax. */
    public static class ActionsPage extends WebPage implements IMarkupResourceStreamProvider {
        final List<String> chosen = new ArrayList<>();
        final Model<String> label = Model.of("Save <quote>");
        final SwSplitButton split = new SwSplitButton("split", label, target -> chosen.add("save"))
                .setVariant(ButtonBehavior.Variant.OUTLINE).setSize(ButtonBehavior.Size.SMALL);
        final SwSplitButton.MenuAction draft = split.addAction("Draft <quote>", target -> chosen.add("draft"));
        final SwSplitButton.MenuAction discard = split.addAction("Discard", target -> chosen.add("discard"))
                .setVariant(DropdownMenuItemBehavior.Variant.DESTRUCTIVE);

        public ActionsPage() {
            add(split);
            add(SwButton.onClick("refresh", "Refresh", target -> target.add(split)));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer c, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='split'></div><button wicket:id='refresh'></button></body></html>");
        }
    }

    /** First, Hidden and Last as outlined buttons in a labelled vertical group; Hidden's item is hidden. */
    private static SwButtonGroup<String> recordActions() {
        return Sw.Components.buttonGroup("group", Model.ofList(List.of("First", "Hidden", "Last")), (item, value) -> {
            item.setVisible(!value.equals("Hidden"));
            item.add(SwButton.onClick("button", value, target -> { }).setVariant(ButtonBehavior.Variant.OUTLINE));
        }).setLabel("Record actions").setOrientation(ButtonGroupBehavior.Orientation.VERTICAL);
    }

    /** A list model that counts its detaches in counts[0]. */
    private static ListModel<String> countingList(int[] counts, String... values) {
        return new ListModel<>(new ArrayList<>(List.of(values))) {
            @Override
            public void detach() {
                counts[0]++;
            }
        };
    }

    /** A label model that counts its detaches in counts[1]. */
    private static Model<String> countingLabel(int[] counts) {
        return new Model<>("Tools") {
            @Override
            public void detach() {
                counts[1]++;
            }
        };
    }

    /** A model that counts its detaches in counts[0]. */
    private static IModel<String> countingDetaches(int[] counts) {
        return new IModel<>() {
            @Override
            public String getObject() {
                return "Hidden";
            }

            @Override
            public void detach() {
                counts[0]++;
            }
        };
    }

    private void renderGroup(SwButtonGroup<String> group) {
        tester.startComponentInPage(group, Markup.of("<div wicket:id='group'><span wicket:id='items'><button wicket:id='button'></button></span></div>"));
    }

    @Test
    void whenTheSplitButtonRenders_thenThePrimaryIsAnEscapedButtonAndTheTriggerANamedMenuButton() {
        // when
        tester.startPage(ActionsPage.class);

        // then
        assertThat(primary().getValue()).isEqualTo("Save &lt;quote&gt;");
        assertThat(primary().getAttribute("type")).isEqualTo("button");
        assertThat(trigger().getAttribute("type")).isEqualTo("button");
        assertThat(trigger().getAttribute("aria-label")).isEqualTo("More actions");
        assertThat(trigger().getAttribute("aria-haspopup")).isEqualTo("menu");
    }

    @Test
    void whenTheSplitButtonRenders_thenTheTriggerAndTheMenuAreConnectedBothWays() {
        // when
        tester.startPage(ActionsPage.class);

        // then
        assertThat(trigger().getAttribute("aria-controls")).isEqualTo(menu().getAttribute("id"));
        assertThat(trigger().getAttribute("popovertarget")).isEqualTo(menu().getAttribute("id"));
        assertThat(menu().getAttribute("aria-labelledby")).isEqualTo(trigger().getAttribute("id"));
        assertThat(menu().getAttribute("data-align")).isEqualTo("end");
    }

    @Test
    void givenASmallOutlinedSplitButton_whenItRenders_thenThePrimaryAndTheTriggerAreSmallAndOutlined() {
        // given
        ActionsPage page = new ActionsPage();

        // when
        tester.startPage(page);

        // then
        assertThat(primary().getAttribute("data-size")).isEqualTo("sm");
        assertThat(trigger().getAttribute("data-size")).isEqualTo("sm");
        assertThat(primary().getAttribute("data-variant")).isEqualTo("outline");
        assertThat(trigger().getAttribute("data-variant")).isEqualTo("outline");
    }

    @Test
    void givenThePrimarysOwnLook_whenTheSplitButtonRenders_thenTheTriggerKeepsTheSplitButtonsLook() {
        // given
        ActionsPage page = new ActionsPage();
        page.split.getPrimaryButton().setVariant(ButtonBehavior.Variant.GHOST);

        // when
        tester.startPage(page);

        // then
        assertThat(primary().getAttribute("data-variant")).isEqualTo("ghost");
        assertThat(trigger().getAttribute("data-variant")).isEqualTo("outline");
    }

    @Test
    void whenTheSplitButtonRenders_thenTheMenuActionsAreEscapedWithTheirVariants() {
        // when
        tester.startPage(ActionsPage.class);

        // then
        assertThat(html()).contains("Draft &lt;quote&gt;", "data-variant=\"destructive\"")
                .doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @Test
    void givenTheSplitButton_whenThePrimaryAndAMenuActionAreClicked_thenEachRunsItsOwnCallback() {
        // given
        ActionsPage page = tester.startPage(ActionsPage.class);

        // when
        tester.executeAjaxEvent("split:primary", "click");
        choose(0);

        // then
        assertThat(page.chosen).containsExactly("save", "draft");
    }

    @Test
    void givenTheSplitButton_whenAMenuActionIsClicked_thenTheMenuCloses() {
        // given
        tester.startPage(ActionsPage.class);
        String menu = menu().getAttribute("id");

        // when
        choose(0);

        // then
        assertThat(html()).contains("Shadwick.closePopover(\"" + menu);
    }

    @Test
    void givenActionsDisabledAndHiddenAfterRendering_whenTheyAreClicked_thenTheirCallbacksDontRun() {
        // given
        ActionsPage page = tester.startPage(ActionsPage.class);
        page.draft.setEnabled(false);
        page.discard.setVisible(false);

        // when
        choose(0);
        choose(1);

        // then
        assertThat(page.chosen).isEmpty();
    }

    @Test
    void givenNoUsableAction_whenTheSplitButtonIsRefreshed_thenTheTriggerAndTheDisabledActionAreDisabledAndTheHiddenOneGone() {
        // given
        ActionsPage page = tester.startPage(ActionsPage.class);
        page.draft.setEnabled(false);
        page.discard.setVisible(false);

        // when
        refresh();

        // then
        assertThat(trigger().getAttribute("disabled")).isNotNull();
        assertThat(tester.getTagByWicketId("items").getAttribute("disabled")).isNotNull();
        assertThat(html()).doesNotContain(">Discard<");
    }

    @Test
    void givenAnActionEnabledAgain_whenTheSplitButtonIsRefreshed_thenTheTriggerIsEnabled() {
        // given
        ActionsPage page = tester.startPage(ActionsPage.class);
        page.draft.setEnabled(false);
        page.discard.setVisible(false);
        refresh();
        page.draft.setEnabled(true);

        // when
        refresh();

        // then
        assertThat(trigger().getAttribute("disabled")).isNull();
    }

    @Test
    void givenADisabledSplitButton_whenItIsRefreshed_thenThePrimaryAndTheTriggerAreDisabled() {
        // given
        ActionsPage page = tester.startPage(ActionsPage.class);
        page.split.setEnabled(false);

        // when
        refresh();

        // then
        assertThat(primary().getAttribute("disabled")).isNotNull();
        assertThat(trigger().getAttribute("disabled")).isNotNull();
    }

    @Test
    void givenADisabledSplitButton_whenThePrimaryOrAnActionIsCalled_thenWicketRefusesBoth() {
        // given
        ActionsPage page = tester.startPage(ActionsPage.class);
        page.split.setEnabled(false);
        refresh();

        // when / then
        assertThatThrownBy(() -> callListenerOf("split:primary")).isInstanceOf(ListenerInvocationNotAllowedException.class);
        assertThatThrownBy(() -> callListenerOf("split:menu:items:0")).isInstanceOf(ListenerInvocationNotAllowedException.class);
        assertThat(page.chosen).isEmpty();
    }

    @Test
    void givenASplitButtonWithoutActions_whenItRenders_thenTheTriggerIsDisabledAndThePrimaryUsable() {
        // given
        var split = new SwSplitButton("split", "Save", target -> { });

        // when
        tester.startComponentInPage(split);

        // then
        assertThat(trigger().getAttribute("disabled")).isNotNull();
        assertThat(primary().getAttribute("disabled")).isNull();
    }

    @Test
    void givenARenderedSplitButtonWithoutActions_whenAnActionIsAddedAndItRendersAgain_thenTheTriggerIsEnabled() {
        // given
        var split = new SwSplitButton("split", "Save", target -> { });
        tester.startComponentInPage(split);
        split.addAction("New", target -> { });

        // when
        renderAgain();

        // then
        assertThat(trigger().getAttribute("disabled")).isNull();
    }

    @ParameterizedTest
    @CsvSource({"en-US,More actions", "de-AT,Weitere Aktionen", "es,Más acciones", "fr,Plus d’actions",
            "it,Altre azioni", "ja,その他の操作", "nl,Meer acties", "pt-BR,Mais ações", "hr,Više radnji", "fi,More actions"})
    void givenASessionLanguage_whenTheSplitButtonRenders_thenTheTriggerIsNamedInIt(String language, String expected) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(language));

        // when
        tester.startPage(ActionsPage.class);

        // then
        assertThat(trigger().getAttribute("aria-label")).isEqualTo(expected);
    }

    @Test
    void givenAHiddenActionsLabelModel_whenTheSplitButtonRenders_thenTheModelIsDetached() {
        // given
        int[] detached = {0};
        var split = new SwSplitButton("split", "Save", target -> { });
        split.addAction(countingDetaches(detached), target -> { }).setVisible(false);

        // when
        tester.startComponentInPage(split);

        // then
        assertThat(detached[0]).isPositive();
    }

    @Test
    void givenARestoredPage_whenAnActionIsClicked_thenItsCallbackRunsOnTheRestoredPage() {
        // given
        ActionsPage page = tester.startPage(ActionsPage.class);
        page.draft.setEnabled(false);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        var restored = (ActionsPage) serializer.deserialize(serializer.serialize(page));
        tester.startPage(restored);

        // when
        choose(1);

        // then
        assertThat(restored.chosen).containsExactly("discard");
    }

    @Test
    void givenARestoredPageWithANewLabel_whenTheSplitButtonIsRefreshed_thenItShowsTheLabelAndKeepsTheDisabledAction() {
        // given
        ActionsPage page = tester.startPage(ActionsPage.class);
        page.draft.setEnabled(false);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        var restored = (ActionsPage) serializer.deserialize(serializer.serialize(page));
        tester.startPage(restored);
        restored.label.setObject("Publish");

        // when
        refresh();

        // then
        assertThat(primary().getValue()).isEqualTo("Publish");
        assertThat(tester.getTagByWicketId("items").getAttribute("disabled")).isNotNull();
    }

    @Test
    void givenALabelledVerticalGroupInAMenu_whenItRenders_thenItIsANamedGroupOfPresentationItems() {
        // given
        SwButtonGroup<String> group = recordActions();

        // when
        tester.startComponentInPage(group, Markup.of("<menu wicket:id='group'><li wicket:id='items'><button wicket:id='button'></button></li></menu>"));

        // then
        assertThat(tester.getTagByWicketId("group").getAttribute("role")).isEqualTo("group");
        assertThat(tester.getTagByWicketId("group").getAttribute("aria-label")).isEqualTo("Record actions");
        assertThat(tester.getTagByWicketId("group").getAttribute("data-orientation")).isEqualTo("vertical");
        assertThat(tester.getTagByWicketId("items").getAttribute("role")).isEqualTo("presentation");
        assertThat(html()).contains("sw-button-group-item", ">First<", ">Last<").doesNotContain(">Hidden<");
    }

    @Test
    void givenTheApplicationsLabelledGroup_whenTheBehaviorStylesIt_thenItKeepsItsClassLabelAndNativeTabOrder() {
        // given
        var group = new WebMarkupContainer("group");
        group.add(Sw.Behaviors.buttonGroup());

        // when
        tester.startComponentInPage(group, Markup.of("<div wicket:id='group' class='host' aria-label='Tools'>"
                + "<button type='button'>One</button><a href='/'>Two</a></div>"));

        // then
        var tag = tester.getTagByWicketId("group");
        assertThat(tag.getAttribute("class")).contains("host", "sw-button-group");
        assertThat(tag.getAttribute("aria-label")).isEqualTo("Tools");
        assertThat(html()).doesNotContain("tabindex=");
    }

    @Test
    void givenListAndLabelModels_whenTheGroupRenders_thenBothAreDetached() {
        // given
        int[] detached = {0, 0};
        var group = SwButtonGroup.of("group", countingList(detached, "One", "Two"),
                (item, value) -> item.add(SwButton.onClick("button", value, target -> { }))).setLabel(countingLabel(detached));

        // when
        renderGroup(group);

        // then
        assertThat(detached[0]).isPositive();
        assertThat(detached[1]).isPositive();
    }

    @Test
    void givenChangedValuesAfterRendering_whenTheGroupRendersAgainAndAButtonIsClicked_thenItIsTheNewValuesButton() {
        // given
        var chosen = new ArrayList<String>();
        var values = countingList(new int[2], "One", "Two");
        renderGroup(SwButtonGroup.of("group", values, (item, value) -> item.add(SwButton.onClick("button", value, target -> chosen.add(value)))));
        values.setObject(new ArrayList<>(List.of("Three")));
        renderAgain();

        // when
        tester.executeAjaxEvent("group:items:0:button", "click");

        // then
        assertThat(chosen).containsExactly("Three");
    }
}
