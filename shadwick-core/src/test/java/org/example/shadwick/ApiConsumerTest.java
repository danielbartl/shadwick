package org.example.shadwick;

import dev.jbaby.shadwick.components.ValueFormat;
import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.components.chart.ChartSeries;
import dev.jbaby.shadwick.components.chart.SwChart;
import dev.jbaby.shadwick.components.form.SwNumberField;
import dev.jbaby.shadwick.components.form.SwTextField;
import dev.jbaby.shadwick.components.SwButton;
import dev.jbaby.shadwick.components.SwSplitButton;
import dev.jbaby.shadwick.components.SwDescriptionList;
import dev.jbaby.shadwick.components.SwTimeline;
import dev.jbaby.shadwick.components.SwLazyLoadPanel;
import dev.jbaby.shadwick.components.SwAvatar;
import dev.jbaby.shadwick.components.SwAvatarGroup;
import dev.jbaby.shadwick.components.SwSteps;
import dev.jbaby.shadwick.components.form.SwTagInput;
import dev.jbaby.shadwick.behaviors.TimelineEventBehavior;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.feedback.FeedbackMessage;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.apache.wicket.validation.ValidationError;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Compiles and runs as an application outside every library package, using Java 21 source syntax. */
class ApiConsumerTest {
    private final WicketTester tester = new WicketTester();

    @AfterEach
    void stop() {
        tester.destroy();
    }

    @SuppressWarnings("unchecked")
    private static <T extends Serializable> T roundTrip(T value) throws Exception {
        var bytes = new ByteArrayOutputStream();
        try (var output = new ObjectOutputStream(bytes)) {
            output.writeObject(value);
        }
        try (var input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return (T) input.readObject();
        }
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    /** A draft form with a required name, hours from 1 to 80 and an Ajax save button that counts saves. */
    private static Form<Draft> draftForm() {
        Form<Draft> form = new Form<>("form", new CompoundPropertyModel<>(new Draft()));
        SwTextField<String> name = new SwTextField<String>("name").setRequired(true).setPlaceholder("Project name");
        SwNumberField<Integer> hours = new SwNumberField<Integer>("hours").setRequired(true).setMin(1).setMax(80);
        form.add(name, hours, Sw.Components.submitButton("save", Model.of("Save"), target -> form.getModelObject().saved++));
        return form;
    }

    private void renderDraftForm(Form<Draft> form) {
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='name'></div>"
                + "<div wicket:id='hours'></div><button wicket:id='save'></button></form>"));
    }

    private void saveDraft(String name, String hours) {
        var input = tester.newFormTester("form");
        input.setValue("name:input", name);
        input.setValue("hours:input", hours);
        tester.executeAjaxEvent("form:save", "click");
    }

    /** Tools in a button group adding 1, and a split button whose action adds 10 and whose menu action adds 100. */
    private static WebMarkupContainer actions() {
        var count = Model.of(0);
        var root = new WebMarkupContainer("root", count);
        root.add(Sw.Components.buttonGroup("group", Model.ofList(List.of("One", "Two")), (item, value) ->
                        item.add(SwButton.onClick("button", value, target -> count.setObject(count.getObject() + 1))))
                .setLabel("Tools"));
        var split = new SwSplitButton("split", Model.of("Save"), target -> count.setObject(count.getObject() + 10));
        split.addAction("Draft", target -> count.setObject(count.getObject() + 100));
        root.add(split);
        return root;
    }

    private void renderActions(WebMarkupContainer root) {
        tester.startComponentInPage(root, Markup.of("<div wicket:id='root'><menu wicket:id='group'>"
                + "<li wicket:id='items'><button wicket:id='button'></button></li></menu><div wicket:id='split'></div></div>"));
    }

    private static SwTagInput tagInput() {
        var input = new SwTagInput("tags", "Topics", Model.ofList(List.of("original"))).setPlaceholder("Add a topic").setRequired(true);
        input.addValidator(value -> {
            if (value.getValue().size() > 2) value.error(new ValidationError().setMessage("Two tags maximum"));
        });
        return input;
    }

    private void renderInForm(SwTagInput input) {
        var form = new Form<Void>("form");
        form.add(input);
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='tags'></div></form>"));
    }

    private void submitTags(String tags) {
        var input = tester.newFormTester("form");
        input.setValue("tags:input", tags);
        input.submit();
    }

    @Test
    void givenAFormRestoredFromSerialization_whenItsAjaxButtonSubmitsInvalidValues_thenNothingIsSavedAndTheErrorsAreShown() throws Exception {
        // given
        Form<Draft> restored = roundTrip(draftForm());
        renderDraftForm(restored);

        // when
        saveDraft("", "0");

        // then
        assertThat(restored.getModelObject().saved).isZero();
        assertThat(tester.getMessages(FeedbackMessage.ERROR)).isNotEmpty();
    }

    @Test
    void givenAFormRestoredFromSerialization_whenItsAjaxButtonSubmitsValidValues_thenTheRestoredFormSavesThem() throws Exception {
        // given
        Form<Draft> original = draftForm();
        Form<Draft> restored = roundTrip(original);
        renderDraftForm(restored);

        // when
        saveDraft("Customer portal", "8");

        // then
        tester.assertNoErrorMessage();
        assertThat(restored.getModelObject().name).isEqualTo("Customer portal");
        assertThat(restored.getModelObject().hours).isEqualTo(8);
        assertThat(restored.getModelObject().saved).isEqualTo(1);
        assertThat(original.getModelObject().saved).isZero();
    }

    @Test
    void givenActionsRestoredFromSerialization_whenAButtonInTheGroupIsClicked_thenItsCallbackRunsOnTheRestoredModel() throws Exception {
        // given
        WebMarkupContainer original = actions();
        WebMarkupContainer restored = roundTrip(original);
        renderActions(restored);

        // when
        tester.executeAjaxEvent("root:group:items:1:button", "click");

        // then
        assertThat(restored.getDefaultModelObject()).isEqualTo(1);
        assertThat(original.getDefaultModelObject()).isEqualTo(0);
    }

    @Test
    void givenActionsRestoredFromSerialization_whenTheSplitButtonsActionIsClicked_thenItsCallbackRuns() throws Exception {
        // given
        WebMarkupContainer restored = roundTrip(actions());
        renderActions(restored);

        // when
        tester.executeAjaxEvent("root:split:primary", "click");

        // then
        assertThat(restored.getDefaultModelObject()).isEqualTo(10);
    }

    @Test
    void givenActionsRestoredFromSerialization_whenTheSplitButtonsMenuActionIsClicked_thenItsCallbackRuns() throws Exception {
        // given
        WebMarkupContainer restored = roundTrip(actions());
        renderActions(restored);

        // when
        tester.executeAjaxEvent("root:split:menu:items:0", "click");

        // then
        assertThat(restored.getDefaultModelObject()).isEqualTo(100);
    }

    @Test
    void givenRecordDetailsAndATypedHistoryRestoredFromSerialization_whenTheyRender_thenTheyShowTheirValues() throws Exception {
        // given
        Draft draft = new Draft();
        draft.name = "Customer portal";
        draft.hours = 1234;
        var model = Model.of(draft);
        var root = new WebMarkupContainer("root", model);
        root.add(new SwDescriptionList("details", model).addProperty("name").addProperty("hours")
                .addItem(Model.of("Status"), id -> new Label(id, "Active"))
                .setTimeZone(ZoneId.of("Europe/Berlin")));
        root.add(new SwTimeline<>("history", Model.ofList(List.of(new Project("Created", 8))), Project::name,
                project -> LocalDate.of(2026, 11, 8))
                .setDescription(project -> "Hours " + project.hours())
                .setVariant(project -> TimelineEventBehavior.Variant.OUTLINE));
        WebMarkupContainer restored = roundTrip(root);

        // when
        tester.startComponentInPage(restored, Markup.of("<div wicket:id='root'><dl wicket:id='details'></dl><div wicket:id='history'></div></div>"));

        // then
        assertThat(html()).contains("Customer portal", "Active", "Created", "Hours 8", "datetime=\"2026-11-08\"");
    }

    @Test
    void givenALazyPanelRestoredFromSerialization_whenItFirstRenders_thenItHasNotLoadedYet() throws Exception {
        // given
        SwLazyLoadPanel<?> restored = roundTrip(new ConsumerLazy("lazy", Model.of(0)));

        // when
        tester.startComponentInPage(restored);

        // then
        assertThat(restored.getDefaultModelObject()).isEqualTo(0);
    }

    @Test
    void givenALazyPanelRestoredFromSerialization_whenItsTimerFires_thenItsTypedFactoryLoadsTheContentOnce() throws Exception {
        // given
        ConsumerLazy original = new ConsumerLazy("lazy", Model.of(0));
        SwLazyLoadPanel<?> restored = roundTrip(original);
        tester.startComponentInPage(restored);

        // when
        tester.executeAllTimerBehaviors(tester.getLastRenderedPage());

        // then
        assertThat(restored.getDefaultModelObject()).isEqualTo(1);
        assertThat(html()).contains("Consumer report 1");
        assertThat(original.getDefaultModelObject()).isEqualTo(0);
    }

    @Test
    void givenAChartWithMethodReferencesRestoredFromSerialization_whenItRenders_thenItShowsItsSeries() throws Exception {
        // given
        SwChart<Project> original = new SwChart<>("chart", Model.ofList(List.of(new Project("Customer portal", 8))), Project::name);
        original.setTitle("Planned hours").setValueFormat(ValueFormat.INTEGER).addSeries(ChartSeries.bar("Hours", Project::hours));
        SwChart<Project> restored = roundTrip(original);

        // when
        tester.startComponentInPage(restored);

        // then
        assertThat(html()).contains("Customer portal", "Planned hours", "Hours", ">8<");
    }

    @Test
    void givenATagInputRestoredFromSerialization_whenTooManyTagsAreSubmitted_thenItsValidatorKeepsTheModel() throws Exception {
        // given
        SwTagInput restored = roundTrip(tagInput());
        renderInForm(restored);

        // when
        submitTags("a,b,c");

        // then
        assertThat(restored.getModelObject()).containsExactly("original");
    }

    @Test
    void givenATagInputRestoredFromSerialization_whenTagsWithSpacesAndADuplicateAreSubmitted_thenItsConverterCleansThem() throws Exception {
        // given
        SwTagInput original = tagInput();
        SwTagInput restored = roundTrip(original);
        renderInForm(restored);

        // when
        submitTags(" wicket,java,wicket ");

        // then
        tester.assertNoErrorMessage();
        assertThat(restored.getModelObject()).containsExactly("wicket", "java");
        assertThat(original.getModelObject()).containsExactly("original");
    }

    @Test
    void givenStepsRestoredFromSerialization_whenAnEarlierStepIsSelected_thenTheRestoredStepsShowItAsCurrent() throws Exception {
        // given
        var current = Model.of(2);
        var original = new SwSteps("steps", List.of("Details", "Review", "Publish"), current)
                .setLabel("Project stages").setOnSelect((target, index) -> current.setObject(index));
        var restored = roundTrip(original);
        tester.startComponentInPage(restored);

        // when
        tester.executeAjaxEvent("steps:list:items:1:link", "click");
        tester.startComponentInPage(restored);

        // then
        assertThat(current.getObject()).isEqualTo(2);
        TagTester step = TagTester.createTagByAttribute(html(), "aria-current", "step");
        assertThat(step.getValue()).contains("Review", "Current");
    }

    @Test
    void givenAnAvatarGroupFromATypedFactoryRestoredFromSerialization_whenItRenders_thenItShowsEachAvatarAtItsSize() throws Exception {
        // given
        var original = Sw.Components.avatarGroup("group", Model.ofList(List.of("Ada Lovelace", "Grace Hopper")),
                SwAvatarGroup.Size.LARGE,
                (item, name) -> item.add(new SwAvatar("avatar", SwAvatar.initialsOf(name)).setLabel(name))).setLabel("Team");
        var restored = roundTrip(original);

        // when
        tester.startComponentInPage(restored, Markup.of("<ul wicket:id='group'><li wicket:id='avatars'><span wicket:id='avatar'></span></li></ul>"));

        // then
        assertThat(tester.getTagsByWicketId("initials")).extracting(TagTester::getValue).containsExactly("AL", "GH");
        assertThat(tester.getTagByWicketId("group").getAttribute("data-size")).isEqualTo("lg");
    }

    public static final class Draft implements Serializable {
        public String name;
        public Integer hours;
        public int saved;
    }

    /** Counts its loads in its model and shows the count. */
    public static final class ConsumerLazy extends SwLazyLoadPanel<Label> {
        public ConsumerLazy(String id, Model<Integer> model) {
            super(id, model);
        }

        @Override
        public Label getLazyLoadComponent(String id) {
            int calls = (Integer) getDefaultModelObject() + 1;
            setDefaultModelObject(calls);
            return new Label(id, "Consumer report " + calls);
        }
    }

    private record Project(String name, Integer hours) implements Serializable {}
}
