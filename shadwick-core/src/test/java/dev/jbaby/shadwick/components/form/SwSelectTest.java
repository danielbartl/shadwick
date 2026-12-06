package dev.jbaby.shadwick.components.form;

import dev.jbaby.shadwick.behaviors.SelectBehavior;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class SwSelectTest {
    private static final List<Team> TEAMS = List.of(new Team("design", "Design", "Product"),
            new Team("engineering", "Engineering", "Product"), new Team("support", "Support", "Service"));

    private WicketTester tester;

    record Team(String id, String name, String group) implements Serializable {
    }

    public static class Settings implements Serializable {
        public Team choice = TEAMS.get(0);
    }

    @BeforeEach
    void setup() {
        tester = new WicketTester();
    }

    @AfterEach
    void cleanup() {
        tester.destroy();
    }

    /** A team select bound to this model, Design selected, with stable ids. */
    private static SwSelect<Team> field(IModel<Team> model) {
        return new SwSelect<>("choice", "Team", model, Model.ofList(TEAMS), new ChoiceRenderer<>("name", "id"));
    }

    private void render(SwSelect<?> field) {
        render(new Form<>("form"), field);
    }

    private void render(Form<?> form, SwSelect<?> field) {
        form.add(field);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='choice'></div></form>"));
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester input() {
        return tester.getTagByWicketId("input");
    }

    private void submit(String value) {
        tester.newFormTester("form").setValue("choice:input", value).submit();
    }

    private static <T> IModel<T> counting(T value, AtomicInteger reads, AtomicInteger detaches) {
        return new IModel<>() {
            @Override
            public T getObject() {
                reads.incrementAndGet();
                return value;
            }

            @Override
            public void detach() {
                detaches.incrementAndGet();
            }
        };
    }

    /** A renderer that loads every id as a new Locked team of the Restricted group. */
    static class LockedTeams extends ChoiceRenderer<Team> {
        LockedTeams() {
            super("name", "id");
        }

        @Override
        public Team getObject(String id, IModel<? extends List<? extends Team>> choices) {
            return new Team(id, "Locked", "Restricted");
        }
    }

    /** A renderer that counts its loads and always loads Support. */
    static class CountingLoads extends ChoiceRenderer<Team> {
        final AtomicInteger loads;

        CountingLoads(AtomicInteger loads) {
            super("name", "id");
            this.loads = loads;
        }

        @Override
        public Team getObject(String id, IModel<? extends List<? extends Team>> choices) {
            loads.incrementAndGet();
            return TEAMS.get(2);
        }
    }

    /** A required small select with groups, icons, a separator and a description. */
    private static SwSelect<Team> decorated() {
        return field(Model.of(TEAMS.get(0))).setGroup(Team::group).setIcon(t -> "users").setSeparatorBefore(t -> t.id().equals("support"))
                .setSize(SelectBehavior.Size.SMALL).setDescription("Choose a team").setRequired(true);
    }

    @Test
    void givenGroupsIconsASeparatorAndASize_whenTheSelectRenders_thenItIsTheCustomSelectAroundANativeSelect() {
        // given
        var field = decorated();

        // when
        render(field);

        // then
        assertThat(input().getName()).isEqualTo("select");
        assertThat(html()).contains("sw-select-wrapper", "data-size=\"sm\"", "<selectedcontent>", "sw-select-item-indicator",
                "<optgroup class=\"sw-select-group\" label=\"Product\">", "<hr class=\"sw-select-separator\">").doesNotContain("style=", "onclick=");
    }

    @Test
    void givenARequiredSelectWithADescription_whenItRenders_thenItsSelectIsLabelledRequiredAndDescribedByTheError() {
        // given
        var field = decorated();

        // when
        render(field);

        // then
        assertThat(input().getAttribute("aria-required")).isEqualTo("true");
        assertThat(input().getAttribute("aria-describedby")).contains(tester.getTagByWicketId("error").getAttribute("id"));
        assertThat(tester.getTagByWicketId("label").getAttribute("for")).isEqualTo(input().getAttribute("id"));
    }

    @Test
    void givenASelect_whenAValidIdIsSubmitted_thenTheModelHasThatTeam() {
        // given
        IModel<Team> model = Model.of(TEAMS.get(0));
        render(field(model));

        // when
        submit("support");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isEqualTo(TEAMS.get(2));
    }

    @Test
    void givenAnOptionalSelect_whenNothingIsChosen_thenTheModelIsCleared() {
        // given
        IModel<Team> model = Model.of(TEAMS.get(0));
        var field = field(model);
        field.getInput().setNullValid(true);
        render(field);

        // when
        submit("");

        // then
        tester.assertNoErrorMessage();
        assertThat(model.getObject()).isNull();
    }

    @Test
    void givenARequiredSelect_whenNothingIsChosen_thenTheErrorIsShownInlineAndTheModelIsKept() {
        // given
        IModel<Team> model = Model.of(TEAMS.get(0));
        render(field(model).setRequired(true));

        // when
        submit("");

        // then
        assertThat(model.getObject()).isEqualTo(TEAMS.get(0));
        assertThat(html()).contains("aria-invalid=\"true\"", "required");
    }

    @Test
    void givenADisabledChoice_whenItIsForgedIntoTheRequest_thenItIsRefusedAndTheModelIsKept() {
        // given
        IModel<Team> model = Model.of(TEAMS.get(0));
        render(field(model).setDisabledWhen(t -> t.id().equals("support")));

        // when
        submit("support");

        // then
        assertThat(model.getObject()).isEqualTo(TEAMS.get(0));
        assertThat(input().getAttribute("aria-invalid")).isEqualTo("true");
    }

    @Test
    void givenASelect_whenAnUnknownIdIsForgedIntoTheRequest_thenItIsRefusedAndTheModelIsKept() {
        // given
        IModel<Team> model = Model.of(TEAMS.get(0));
        render(field(model));

        // when
        submit("missing");

        // then
        assertThat(model.getObject()).isEqualTo(TEAMS.get(0));
        assertThat(input().getAttribute("aria-invalid")).isEqualTo("true");
    }

    @Test
    void givenARendererThatLoadsObjects_whenAnUnknownIdIsSubmitted_thenTheRendererIsNotAskedAndTheChoiceIsRefused() {
        // given
        AtomicInteger loads = new AtomicInteger();
        render(new SwSelect<>("choice", "Team", Model.of(TEAMS.get(0)), Model.ofList(TEAMS), new CountingLoads(loads)));

        // when
        submit("foreign");

        // then
        assertThat(loads.get()).isZero();
        assertThat(input().getAttribute("aria-invalid")).isEqualTo("true");
    }

    @Test
    void givenARendererThatLoadsADisabledObject_whenItsIdIsSubmitted_thenTheChoiceIsRefusedAndTheModelIsKept() {
        // given
        IModel<Team> model = Model.of(TEAMS.get(0));
        render(new SwSelect<>("choice", "Team", model, Model.ofList(TEAMS), new LockedTeams()).setDisabledWhen(t -> t.group().equals("Restricted")));

        // when
        submit("support");

        // then
        assertThat(model.getObject()).isEqualTo(TEAMS.get(0));
        assertThat(input().getAttribute("aria-invalid")).isEqualTo("true");
    }

    @Test
    void givenAChoiceRemovedAfterTheSelectRendered_whenItIsSubmitted_thenItIsRefusedAndTheModelIsKept() {
        // given
        IModel<Team> model = Model.of(TEAMS.get(0));
        var choices = Model.ofList(TEAMS);
        render(new SwSelect<>("choice", "Team", model, choices, new ChoiceRenderer<>("name", "id")));
        choices.setObject(List.of(TEAMS.get(0)));

        // when
        submit("support");

        // then
        assertThat(model.getObject()).isEqualTo(TEAMS.get(0));
        assertThat(input().getAttribute("aria-invalid")).isEqualTo("true");
    }

    @Test
    void givenAChoicesModel_whenTheSelectRenders_thenItIsReadOnceAndDetached() {
        // given
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger detaches = new AtomicInteger();
        var field = new SwSelect<>("choice", "Team", Model.of(TEAMS.get(0)), counting(TEAMS, reads, detaches), new ChoiceRenderer<>("name", "id"));

        // when
        render(field);

        // then
        assertThat(reads.get()).isEqualTo(1);
        assertThat(detaches.get()).isPositive();
    }

    @Test
    void givenAHiddenSelect_whenThePageRenders_thenItsChoicesModelIsStillDetached() {
        // given
        AtomicInteger detaches = new AtomicInteger();
        var field = new SwSelect<>("choice", "Team", Model.of(TEAMS.get(0)), counting(TEAMS, new AtomicInteger(), detaches));
        field.setVisible(false);

        // when
        render(field);

        // then
        assertThat(detaches.get()).isPositive();
    }

    @Test
    void givenMarkupInAChoiceGroupAndPlaceholder_whenTheSelectRenders_thenEverythingIsEscaped() {
        // given
        var field = new SwSelect<>("choice", "Choice", Model.of("<img src=x>"), Model.ofList(List.of("<img src=x>")))
                .setGroup(t -> "\"<unsafe>").setPlaceholder("<script>bad</script>");

        // when
        render(field);

        // then
        assertThat(html()).contains("&lt;img", "&quot;&lt;unsafe&gt;", "&lt;script&gt;").doesNotContain("<img", "<script>bad");
    }

    @Test
    void givenNoChoicesModel_whenTheSelectRenders_thenItShowsItsPlaceholderAndAHiddenList() {
        // given
        var field = new SwSelect<String>("choice", "Choice", Model.of(), null);

        // when
        render(field);

        // then
        assertThat(html()).contains("data-placeholder=\"true\"", " hidden");
    }

    @Test
    void givenNoChoicesModel_whenNothingIsSubmitted_thenThereIsNoError() {
        // given
        render(new SwSelect<String>("choice", "Choice", Model.of(), null));

        // when
        submit("");

        // then
        tester.assertNoErrorMessage();
    }

    @Test
    void givenACompoundPropertyModel_whenATeamIsChosen_thenThePropertyHasIt() {
        // given
        Settings settings = new Settings();
        render(new Form<>("form", new CompoundPropertyModel<>(settings)), new SwSelect<>("choice", Model.ofList(TEAMS), new ChoiceRenderer<Team>("name", "id")));

        // when
        submit("engineering");

        // then
        tester.assertNoErrorMessage();
        assertThat(settings.choice).isEqualTo(TEAMS.get(1));
    }
}
