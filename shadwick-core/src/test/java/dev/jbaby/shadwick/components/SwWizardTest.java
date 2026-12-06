package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.components.form.SwTextField;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.feedback.DefaultCleanupFeedbackMessageFilter;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Steps in order, each validated on Next, Back without validating, finished steps revisited, and plain posts. */
class SwWizardTest {
    private WicketTester tester;
    private final Model<String> name = new Model<>();
    private final Model<String> email = new Model<>();
    private final List<String> finished = new ArrayList<>();
    private final List<Boolean> finishedWithAjax = new ArrayList<>();

    @BeforeEach
    void start() {
        tester = new WicketTester();
        tester.getSession().setLocale(Locale.US);
        tester.getApplication().getApplicationSettings().setFeedbackMessageCleanupFilter(new DefaultCleanupFeedbackMessageFilter());
    }

    @AfterEach
    void stop() {
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<String> stepStates() {
        return TagTester.createTagsByAttribute(html(), "wicket:id", "items", false).stream()
                .map(step -> step.getAttribute("data-state")).toList();
    }

    /** Name and email, both required, then a review; finishing records the values and whether it came over Ajax. */
    private SwWizard wizard() {
        return Sw.Components.wizard("wizard", target -> {
                    finished.add(name.getObject() + " " + email.getObject());
                    finishedWithAjax.add(target != null);
                })
                .addStep("Name", id -> new SwTextField<>(id, "Name", name).setRequired(true))
                .addStep("Email", id -> new SwTextField<>(id, "Email", email).setRequired(true))
                .addStep("Review", id -> new Label(id, "All set"));
    }

    /** A wizard whose onNext always keeps the user on the step with a form error. */
    private static SwWizard refusingWizard() {
        SwWizard wizard = new SwWizard("wizard") {
            @Override
            protected void onNext(int step, AjaxRequestTarget target) {
                getForm().error("Not yet");
            }

            @Override
            protected void onFinish(AjaxRequestTarget target) {
            }
        };
        return wizard.addStep("One", id -> new Label(id, "1")).addStep("Two", id -> new Label(id, "2"));
    }

    private SwWizard render(SwWizard wizard) {
        tester.startComponentInPage(wizard);
        return wizard;
    }

    private void nextOverAjax() {
        tester.executeAjaxEvent("wizard:form:next", "click");
    }

    private void nextOverAjax(String value) {
        tester.newFormTester("wizard:form").setValue("group:step:input", value);
        nextOverAjax();
    }

    private void submit(String button) {
        tester.newFormTester("wizard:form").submit(button);
    }

    private void submit(String value, String button) {
        FormTester form = tester.newFormTester("wizard:form");
        form.setValue("group:step:input", value);
        form.submit(button);
    }

    @Test
    void givenThreeSteps_whenTheWizardRenders_thenTheFirstIsCurrentWithOnlyANextButton() {
        // given
        SwWizard wizard = wizard();

        // when
        render(wizard);

        // then
        assertThat(stepStates()).containsExactly("current", "upcoming", "upcoming");
        assertThat(tester.getTagByWicketId("back")).isNull();
        assertThat(tester.getTagByWicketId("finish")).isNull();
        assertThat(tester.getTagByWicketId("group").getAttribute("aria-label")).isEqualTo("Step 1 of 3: Name");
    }

    @Test
    void givenARequiredFieldLeftEmpty_whenNextIsClicked_thenTheWizardStaysAndShowsTheErrorAtTheField() {
        // given
        SwWizard wizard = render(wizard());

        // when
        nextOverAjax();

        // then
        assertThat(wizard.getCurrentStep()).isZero();
        assertThat(html()).contains("&#039;Name&#039; is required.");
    }

    @Test
    void givenTheFirstStepFilledIn_whenNextIsClicked_thenTheSecondIsCurrentAndTakesTheFocus() {
        // given
        SwWizard wizard = render(wizard());
        String group = tester.getTagByWicketId("group").getAttribute("id");

        // when
        nextOverAjax("Ada");

        // then
        assertThat(wizard.getCurrentStep()).isEqualTo(1);
        assertThat(stepStates()).containsExactly("done", "current", "upcoming");
        assertThat(html()).contains("Wicket.Focus.setFocusOnId('" + group + "')");
    }

    @Test
    void givenTheSecondStep_whenTheFinishedFirstStepIsSelected_thenItIsCurrentWithItsValue() {
        // given
        SwWizard wizard = render(wizard());
        nextOverAjax("Ada");

        // when
        tester.clickLink("wizard:steps:list:items:0:link");

        // then
        assertThat(wizard.getCurrentStep()).isZero();
        assertThat(tester.getTagByWicketId("input").getAttribute("value")).isEqualTo("Ada");
    }

    @Test
    void givenARevisitedFirstStep_whenTheWizardGoesForwardToTheLastStep_thenItHasNoNextButton() {
        // given
        SwWizard wizard = render(wizard());
        nextOverAjax("Ada");
        tester.clickLink("wizard:steps:list:items:0:link");
        nextOverAjax();

        // when
        nextOverAjax("ada@example.com");

        // then
        assertThat(wizard.getCurrentStep()).isEqualTo(2);
        assertThat(tester.getTagByWicketId("next")).isNull();
    }

    @Test
    void givenTheLastStep_whenFinishIsClickedOverAjax_thenOnFinishRunsWithTheValuesAndATarget() {
        // given
        render(wizard());
        nextOverAjax("Ada");
        nextOverAjax("ada@example.com");

        // when
        tester.executeAjaxEvent("wizard:form:finish", "click");

        // then
        assertThat(finished).containsExactly("Ada ada@example.com");
        assertThat(finishedWithAjax).containsExactly(true);
    }

    @Test
    void givenTheSecondStepWithAnEmptyRequiredField_whenBackIsClicked_thenTheWizardGoesBackWithoutValidating() {
        // given
        SwWizard wizard = render(wizard().setCurrentStep(1));

        // when
        tester.executeAjaxEvent("wizard:form:back", "click");

        // then
        assertThat(wizard.getCurrentStep()).isZero();
        assertThat(html()).doesNotContain("is required.");
    }

    @Test
    void givenAnOnNextThatAddsAnError_whenNextIsClicked_thenTheWizardStaysAndShowsTheErrorInTheSummary() {
        // given
        SwWizard wizard = render(refusingWizard());

        // when
        nextOverAjax();

        // then
        assertThat(wizard.getCurrentStep()).isZero();
        assertThat(html()).contains("sw-form-errors", "Not yet");
    }

    @Test
    void givenTheFirstStepFilledIn_whenNextIsPostedWithoutJavaScript_thenTheSecondIsCurrent() {
        // given
        SwWizard wizard = render(wizard());

        // when
        submit("Grace", "next");

        // then
        assertThat(wizard.getCurrentStep()).isEqualTo(1);
    }

    @Test
    void givenTheSecondStepEmpty_whenNextIsPostedWithoutJavaScript_thenTheWizardStaysAndShowsTheError() {
        // given
        SwWizard wizard = render(wizard());
        submit("Grace", "next");

        // when
        submit("next");

        // then
        assertThat(wizard.getCurrentStep()).isEqualTo(1);
        assertThat(html()).contains("&#039;Email&#039; is required.");
    }

    @Test
    void givenTheLastStepReachedWithoutJavaScript_whenFinishIsPosted_thenOnFinishRunsWithTheValuesAndNoTarget() {
        // given
        render(wizard());
        submit("Grace", "next");
        submit("grace@example.com", "next");

        // when
        submit("finish");

        // then
        assertThat(finished).containsExactly("Grace grace@example.com");
        assertThat(finishedWithAjax).containsExactly(false);
    }

    @Test
    void givenTheFirstStep_whenTheWizardRenders_thenEnterMovesOn() {
        // given
        SwWizard wizard = wizard();

        // when
        render(wizard);

        // then
        assertThat(wizard.getForm().getDefaultButton().getInputName()).isEqualTo("next");
    }

    @Test
    void givenTheLastStep_whenTheWizardRenders_thenEnterFinishes() {
        // given
        SwWizard wizard = wizard().setCurrentStep(2);

        // when
        render(wizard);

        // then
        assertThat(wizard.getForm().getDefaultButton().getInputName()).isEqualTo("finish");
    }

    @Test
    void givenAWizardWithoutSteps_whenItRenders_thenItFails() {
        // given
        SwWizard wizard = Sw.Components.wizard("w", target -> { });

        // when / then
        assertThatThrownBy(() -> render(wizard)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void givenOneStep_whenTheSecondIsMadeCurrent_thenItIsRefused() {
        // given
        SwWizard wizard = Sw.Components.wizard("w", target -> { }).addStep("One", Label::new);

        // when / then
        assertThatThrownBy(() -> wizard.setCurrentStep(1)).isInstanceOf(IndexOutOfBoundsException.class);
    }

    @Test
    void givenAStepFactoryReturningAnotherId_whenTheWizardRenders_thenItFailsNamingBothIds() {
        // given
        SwWizard wizard = Sw.Components.wizard("w", target -> { }).addStep("One", id -> new Label("other"));

        // when / then
        assertThatThrownBy(() -> render(wizard))
                .hasStackTraceContaining("A wizard step must use the id its factory is given (\"step\"), but was \"other\"");
    }

    @Test
    void givenAGermanSession_whenTheWizardRenders_thenItsTextsAreGerman() {
        // given
        tester.getSession().setLocale(Locale.GERMAN);

        // when
        render(serializableWizard());

        // then
        assertThat(html()).contains("Weiter", "Schritt 1 von 3: Name");
    }

    @Test
    void givenARenderedWizard_whenItIsSerialized_thenItSerializes() throws Exception {
        // given
        SwWizard wizard = render(serializableWizard());
        var bytes = new ByteArrayOutputStream();

        // when
        try (var out = new ObjectOutputStream(bytes)) {
            out.writeObject(wizard);
        }

        // then
        assertThat(bytes.size()).isPositive();
    }

    /** Built from local models only: the test class itself isn't serializable. */
    private static SwWizard serializableWizard() {
        Model<String> city = new Model<>();
        return Sw.Components.wizard("wizard", target -> city.setObject("done"))
                .addStep("Name", id -> new SwTextField<>(id, "Name", city))
                .addStep("Email", id -> new Label(id, "-"))
                .addStep("Review", id -> new Label(id, "-"));
    }
}
