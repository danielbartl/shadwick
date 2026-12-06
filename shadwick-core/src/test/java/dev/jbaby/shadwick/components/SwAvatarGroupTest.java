package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.AvatarGroupBehavior;
import dev.jbaby.shadwick.behaviors.StyledBehavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class SwAvatarGroupTest {
    private WicketTester tester;

    @BeforeEach
    void start() {
        tester = new WicketTester();
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    private <T> void render(SwAvatarGroup<T> group) {
        tester.startComponentInPage(group, Markup.of("<ul wicket:id='group'><li wicket:id='avatars'><span wicket:id='avatar'></span></li></ul>"));
    }

    private void renderAgain() {
        tester.startPage(tester.getLastRenderedPage());
    }

    private static SwAvatarGroup<String> group(IModel<List<String>> model) {
        return SwAvatarGroup.of("group", model, (item, name) -> item.add(new SwAvatar("avatar", SwAvatar.initialsOf(name)).setLabel(name)));
    }

    private static SwAvatarGroup<String> plainGroup(List<String> initials) {
        return SwAvatarGroup.of("group", Model.ofList(initials), (item, value) -> item.add(new SwAvatar("avatar", value)));
    }

    private TagTester groupTag() {
        return tester.getTagByWicketId("group");
    }

    /** The initials each rendered avatar shows, in order. */
    private List<String> initials() {
        return tester.getTagsByWicketId("initials").stream().map(TagTester::getValue).toList();
    }

    private int items() {
        return tester.getTagsByWicketId("avatars").size();
    }

    private static WebMarkupContainer fixedGroup(AvatarGroupBehavior behavior) {
        WebMarkupContainer fixed = new WebMarkupContainer("group");
        fixed.add(behavior);
        return fixed;
    }

    @Test
    void givenALabelledGroup_whenItRenders_thenItIsANativeListLabelledAsTheGroup() {
        // given
        SwAvatarGroup<String> group = group(Model.ofList(List.of("Ada Lovelace", "Grace Hopper"))).setLabel("Team");

        // when
        render(group);

        // then
        assertThat(groupTag().getAttribute("role")).isEqualTo("list");
        assertThat(groupTag().getAttribute("aria-label")).isEqualTo("Team");
        assertThat(groupTag().getAttribute("class")).contains("sw-avatar-group");
        assertThat(tester.getTagByWicketId("avatars").getAttribute("class")).contains("sw-avatar-group-item");
    }

    @Test
    void givenAGroupOfPeople_whenItRenders_thenItShowsTheirAvatarsInTheGivenOrder() {
        // given
        SwAvatarGroup<String> group = group(Model.ofList(List.of("Ada Lovelace", "Grace Hopper")));

        // when
        render(group);

        // then
        assertThat(initials()).containsExactly("AL", "GH");
    }

    @ParameterizedTest
    @EnumSource(SwAvatarGroup.Size.class)
    void givenASizeFromTheFactory_whenTheGroupRenders_thenItIsTheDataSize(SwAvatarGroup.Size size) {
        // given
        var group = Sw.Components.avatarGroup("group", Model.ofList(List.of("Ada")), size, (item, value) -> item.add(new SwAvatar("avatar", value)));

        // when
        render(group);

        // then
        assertThat(groupTag().getAttribute("data-size")).isEqualTo(size.getClassName());
    }

    @Test
    void givenARenderedGroup_whenItIsMadeSmallAndRendersAgain_thenItsDataSizeIsSmall() {
        // given
        var group = plainGroup(List.of("Ada")).setSize(SwAvatarGroup.Size.LARGE);
        render(group);
        group.setSize(SwAvatarGroup.Size.SMALL);

        // when
        renderAgain();

        // then
        assertThat(groupTag().getAttribute("data-size")).isEqualTo("sm");
    }

    @Test
    void givenARenderedGroup_whenItIsSetToTheDefaultSizeAndRendersAgain_thenItHasNoDataSize() {
        // given
        var group = plainGroup(List.of("Ada")).setSize(SwAvatarGroup.Size.LARGE);
        render(group);
        group.setSize(SwAvatarGroup.Size.DEFAULT);

        // when
        renderAgain();

        // then
        assertThat(groupTag().getAttribute("data-size")).isNull();
    }

    @Test
    void whenTheSizesClassNamesAreRead_thenTheyAreShadcns() {
        // when
        String small = SwAvatarGroup.Size.SMALL.getClassName();
        String large = SwAvatarGroup.Size.LARGE.getClassName();

        // then
        assertThat(small).isEqualTo("sm");
        assertThat(large).isEqualTo("lg");
    }

    @Test
    void givenASubclassPopulatingItsItems_whenItRenders_thenItKeepsOatsPopulateItemContract() {
        // given
        var group = new SwAvatarGroup<String>("group", Model.ofList(List.of("AL"))) {
            @Override
            protected void populateItem(ListItem<String> item) {
                item.add(new SwAvatar("avatar", item.getModelObject()));
            }
        };

        // when
        render(group);

        // then
        assertThat(initials()).containsExactly("AL");
    }

    @Test
    void givenTheFacadesFactoryWithoutASize_whenTheGroupRenders_thenItsPopulatorFillsTheItems() {
        // given
        var group = Sw.Components.avatarGroup("group", Model.ofList(List.of("GH")), (item, value) -> item.add(new SwAvatar("avatar", value)));

        // when
        render(group);

        // then
        assertThat(initials()).containsExactly("GH");
    }

    @Test
    void givenNoList_whenTheGroupRenders_thenItIsEmpty() {
        // given
        var group = group(Model.ofList(null));

        // when
        render(group);

        // then
        assertThat(items()).isZero();
    }

    @Test
    void givenARenderedEmptyGroup_whenItsModelGetsAPersonAndItRendersAgain_thenItShowsThem() {
        // given
        var model = Model.<String>ofList(null);
        render(group(model));
        model.setObject(List.of("Grace Hopper"));

        // when
        renderAgain();

        // then
        assertThat(initials()).containsExactly("GH");
    }

    @Test
    void givenARenderedGroup_whenItsModelBecomesEmptyAndItRendersAgain_thenItIsEmpty() {
        // given
        var model = Model.ofList(List.of("Grace Hopper"));
        render(group(model));
        model.setObject(List.of());

        // when
        renderAgain();

        // then
        assertThat(items()).isZero();
    }

    @Test
    void givenModels_whenTheGroupRenders_thenTheListIsReadOnceAndBothAreDetached() {
        // given
        var members = new CountingModel<List<String>>(List.of("Ada Lovelace"));
        var label = new CountingModel<>("Team");

        // when
        render(group(members).setLabel(label));

        // then
        assertThat(members.reads).isEqualTo(1);
        assertThat(members.detaches).isEqualTo(1);
        assertThat(label.detaches).isEqualTo(1);
    }

    @Test
    void givenARenderedGroupThatIsHidden_whenThePageRendersAgain_thenTheListIsNotReadButBothModelsAreDetached() {
        // given
        var members = new CountingModel<List<String>>(List.of("Ada Lovelace"));
        var label = new CountingModel<>("Team");
        var group = group(members).setLabel(label);
        render(group);
        group.setVisible(false);

        // when
        renderAgain();

        // then
        assertThat(members.reads).isEqualTo(1);
        assertThat(members.detaches).isEqualTo(2);
        assertThat(label.detaches).isEqualTo(2);
    }

    @Test
    void givenAHiddenGroupShownAgain_whenThePageRenders_thenTheListIsReadAgain() {
        // given
        var members = new CountingModel<List<String>>(List.of("Ada Lovelace"));
        var group = group(members);
        render(group);
        group.setVisible(false);
        renderAgain();
        group.setVisible(true);

        // when
        renderAgain();

        // then
        assertThat(members.reads).isEqualTo(2);
    }

    @Test
    void givenAPopulatorThatAddsToTheList_whenTheGroupRenders_thenOnlyTheRowsReadBeforeAreShown() {
        // given
        var values = new ArrayList<>(List.of("Ada", "Grace"));
        var group = SwAvatarGroup.of("group", Model.ofList(values), (item, value) -> {
            if (item.getIndex() == 0) values.add("Katherine");
            item.add(new SwAvatar("avatar", value));
        });

        // when
        render(group);

        // then
        assertThat(items()).isEqualTo(2);
        assertThat(values).hasSize(3);
    }

    @Test
    void givenALabelAndANameWithMarkupCharacters_whenTheGroupRenders_thenBothAreEscaped() {
        // given
        var group = group(Model.ofList(List.of("<Ada>"))).setLabel("Team <all>");

        // when
        render(group);

        // then
        assertThat(tester.getLastResponseAsString()).contains("aria-label=\"Team &lt;all&gt;\"");
        assertThat(tester.getTagByWicketId("initials").getAttribute("aria-label")).isEqualTo("<Ada>");
    }

    @Test
    void givenAFixedGroupWithItsOwnRoleAndLabelling_whenTheBehaviorStylesIt_thenBothStay() {
        // given
        WebMarkupContainer fixed = fixedGroup(Sw.Behaviors.avatarGroup());

        // when
        tester.startComponentInPage(fixed, Markup.of("<div wicket:id='group' role='region' aria-labelledby='team-heading'></div>"));

        // then
        assertThat(groupTag().getAttribute("role")).isEqualTo("region");
        assertThat(groupTag().getAttribute("aria-labelledby")).isEqualTo("team-heading");
    }

    @Test
    void givenAFixedGroupWithALabelModel_whenTheBehaviorStylesIt_thenItIsALabelledGroup() {
        // given
        WebMarkupContainer fixed = fixedGroup(Sw.Behaviors.avatarGroup().setLabel(Model.of("Team")).setSize(SwAvatarGroup.Size.LARGE));

        // when
        tester.startComponentInPage(fixed, Markup.of("<div wicket:id='group' aria-label='old'></div>"));

        // then
        assertThat(groupTag().getAttribute("role")).isEqualTo("group");
        assertThat(groupTag().getAttribute("aria-label")).isEqualTo("Team");
    }

    @Test
    void givenAFixedGroupWhoseLabelBecameBlank_whenItRendersAgain_thenItHasNoLabel() {
        // given
        var label = Model.of("Team");
        tester.startComponentInPage(fixedGroup(Sw.Behaviors.avatarGroup().setLabel(label)),
                Markup.of("<div wicket:id='group' aria-label='old'></div>"));
        label.setObject(" ");

        // when
        renderAgain();

        // then
        assertThat(groupTag().getAttribute("aria-label")).isNull();
    }

    @Test
    void givenAHiddenItemAndTheApplicationsOwnCount_whenTheGroupRenders_thenTheApplicationDecidesBoth() {
        // given
        var group = SwAvatarGroup.of("group", Model.ofList(List.of("Ada", "Hidden")), (item, value) -> {
            item.setVisible(!value.equals("Hidden"));
            item.add(new SwAvatar("avatar", value));
        });
        group.add(new Label("more", "+3").add(new StyledBehavior("sw-avatar-group-count")));

        // when
        tester.startComponentInPage(group, Markup.of("<ul wicket:id='group'><li wicket:id='avatars'><span wicket:id='avatar'></span></li>"
                + "<li class='sw-avatar-group-item'><span wicket:id='more'></span></li></ul>"));

        // then
        assertThat(items()).isEqualTo(1);
        assertThat(tester.getTagByWicketId("more").getValue()).isEqualTo("+3");
    }

    @Test
    void whenAGroupHasNoModelNoSizeOrNoPopulator_thenItIsRefused() {
        // when / then
        assertThatNullPointerException().isThrownBy(() -> group(null));
        assertThatNullPointerException().isThrownBy(() -> group(Model.ofList(List.of())).setSize(null));
        assertThatNullPointerException().isThrownBy(() -> SwAvatarGroup.of("group", Model.ofList(List.of()), null));
    }

    static class CountingModel<T> implements IModel<T> {
        T value;
        int reads;
        int detaches;

        CountingModel(T value) {
            this.value = value;
        }

        @Override
        public T getObject() {
            reads++;
            return value;
        }

        @Override
        public void detach() {
            detaches++;
        }
    }
}
