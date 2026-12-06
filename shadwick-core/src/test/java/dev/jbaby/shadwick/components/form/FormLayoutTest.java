package dev.jbaby.shadwick.components.form;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.components.SwFeedbackPanel;
import dev.jbaby.shadwick.components.SwFieldGroup;
import dev.jbaby.shadwick.components.SwFormErrors;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.form.AjaxButton;
import org.apache.wicket.feedback.DefaultCleanupFeedbackMessageFilter;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.form.Button;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.FormComponent;
import org.apache.wicket.markup.html.form.validation.AbstractFormValidator;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNoException;

/** Field orientation, field groups and the form error summary. */
class FormLayoutTest {
    private WicketTester tester;

    /** A sign-up form with a form-level rule, an outer feedback panel and the summary. */
    public static class SignUpPage extends WebPage implements IMarkupResourceStreamProvider {
        final Form<Void> form = new Form<>("form");
        final SwFormErrors errors = new SwFormErrors("errors", form);
        final SwPasswordField password = new SwPasswordField("password", "Password", Model.of(""));
        final SwPasswordField repeat = new SwPasswordField("repeat", "Repeat password", Model.of(""));

        public SignUpPage() {
            add(new SwFeedbackPanel("pageFeedback"));
            add(form);
            form.add(errors);
            form.add(new SwTextField<>("email", "Email", Model.of("")).setRequired(true), password, repeat);
            form.add(new AbstractFormValidator() {
                @Override
                public FormComponent<?>[] getDependentFormComponents() {
                    return new FormComponent<?>[]{password.getInput(), repeat.getInput()};
                }

                @Override
                public void validate(Form<?> f) {
                    if (!Objects.equals(password.getInput().getConvertedInput(), repeat.getInput().getConvertedInput())) {
                        f.error("The passwords <don't> match.");
                    }
                }
            });
            form.add(new Button("save"));
            form.add(new AjaxButton("ajaxSave") {
                @Override
                protected void onError(AjaxRequestTarget target) {
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><head></head><body><div wicket:id='pageFeedback'></div><form wicket:id='form'>"
                    + "<div wicket:id='errors'></div><div wicket:id='email'></div><div wicket:id='password'></div>"
                    + "<div wicket:id='repeat'></div><button wicket:id='save'>Save</button><button wicket:id='ajaxSave'>Save</button>"
                    + "</form></body></html>");
        }
    }

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
        // As in an application: messages shown in one request are gone in the next
        tester.getApplication().getApplicationSettings().setFeedbackMessageCleanupFilter(new DefaultCleanupFeedbackMessageFilter());
    }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(tester.getLastResponseAsString()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private String orientation() {
        return TagTester.createTagByAttribute(html(), "class", "sw-field").getAttribute("data-orientation");
    }

    private TagTester summary() {
        return TagTester.createTagByAttribute(html(), "class", "sw-alert sw-form-errors");
    }

    private TagTester title() {
        return TagTester.createTagByAttribute(html(), "class", "sw-alert-title");
    }

    private List<TagTester> items() {
        return TagTester.createTagsByAttribute(html(), "class", "sw-form-errors-item", false);
    }

    private String emailInputId() {
        return Objects.requireNonNull(TagTester.createTagByAttribute(html(), "name", "email:input").getAttribute("id"));
    }

    private SignUpPage signUp() {
        return tester.startPage(SignUpPage.class);
    }

    private void enterPasswords(String password, String repeat) {
        FormTester form = tester.newFormTester("form");
        form.setValue("password:input", password);
        form.setValue("repeat:input", repeat);
    }

    /** Submits without the required email and with passwords that don't match. */
    private void submitWithErrors() {
        FormTester form = tester.newFormTester("form");
        form.setValue("password:input", "secret1");
        form.setValue("repeat:input", "secret2");
        form.submit("save");
    }

    /** Submits only without the required email, which its field shows itself. */
    private void submitWithoutEmail() {
        FormTester form = tester.newFormTester("form");
        form.setValue("password:input", "same");
        form.setValue("repeat:input", "same");
        form.submit("save");
    }

    private void saveWithAjax() {
        tester.executeAjaxEvent("form:ajaxSave", "click");
    }

    private void fixEverything() {
        FormTester form = tester.newFormTester("form");
        form.setValue("email:input", "ada@example.com");
        form.setValue("password:input", "same");
        form.setValue("repeat:input", "same");
    }

    @Test
    void givenAFieldWithoutOrientation_whenItRenders_thenItIsVerticalWithoutAnAttribute() {
        // given
        SwTextField<String> name = new SwTextField<>("name", "Display name", Model.of("Ada"));

        // when
        tester.startComponentInPage(name);

        // then
        assertThat(name.getOrientation()).isEqualTo(BaseSwField.Orientation.VERTICAL);
        assertThat(orientation()).isNull();
    }

    @ParameterizedTest
    @CsvSource({"RESPONSIVE,responsive", "HORIZONTAL,horizontal"})
    void givenAFieldWithAnOrientation_whenItRenders_thenTheFieldCarriesIt(BaseSwField.Orientation orientation, String expected) {
        // given
        var name = new SwTextField<>("name", "Display name", Model.of("Ada")).setOrientation(orientation);

        // when
        tester.startComponentInPage(name);

        // then
        assertThat(orientation()).isEqualTo(expected);
    }

    @Test
    void givenAHorizontalFieldMadeNullAgain_whenItRenders_thenItHasNoOrientationAttribute() {
        // given
        var name = new SwTextField<>("name", "Display name", Model.of("Ada")).setOrientation(BaseSwField.Orientation.HORIZONTAL).setOrientation(null);

        // when
        tester.startComponentInPage(name);

        // then
        assertThat(orientation()).isNull();
    }

    @Test
    void givenAResponsiveField_whenItRenders_thenItsInputKeepsItsShortName() {
        // given
        var name = new SwTextField<>("name", "Display name", Model.of("Ada")).setOrientation(BaseSwField.Orientation.RESPONSIVE);

        // when
        tester.startComponentInPage(name);

        // then
        assertThat(tester.getTagByWicketId("input").getAttribute("name")).isEqualTo("name:input");
    }

    @Test
    void givenAResponsiveCheckbox_whenItRenders_thenItKeepsItsControlThenLabelLayout() {
        // given
        var agree = new SwCheckBox("agree", "Agree", Model.of(false)).setOrientation(BaseSwField.Orientation.RESPONSIVE);

        // when
        tester.startComponentInPage(agree);

        // then
        assertThat(orientation()).isEqualTo("horizontal");
    }

    @Test
    void givenAVerticalSwitch_whenItRenders_thenItKeepsItsControlThenLabelLayout() {
        // given
        var quiet = new SwSwitch("quiet", "Quiet hours", Model.of(true)).setOrientation(BaseSwField.Orientation.VERTICAL);

        // when
        tester.startComponentInPage(quiet);

        // then
        assertThat(orientation()).isEqualTo("horizontal");
    }

    @Test
    void givenAFieldGroupContainer_whenItRenders_thenItIsAFieldGroup() {
        // given
        var group = new SwFieldGroup("group");

        // when
        tester.startComponentInPage(group, Markup.of("<div wicket:id='group'></div>"));

        // then
        assertThat(tester.getTagByWicketId("group").getAttribute("class")).isEqualTo("sw-field-group");
    }

    @Test
    void givenTheFieldGroupBehaviorOnAForm_whenItRenders_thenTheFormIsAFieldGroupKeepingItsClass() {
        // given
        Form<Void> form = new Form<>("form");
        form.add(Sw.Behaviors.fieldGroup());

        // when
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form' class='settings'></form>"));

        // then
        assertThat(tester.getTagByWicketId("form").getAttribute("class")).isEqualTo("settings sw-field-group");
    }

    @Test
    void givenAnErrorSummary_whenTheFormFirstRenders_thenTheSummaryIsNotShown() {
        // given
        SignUpPage page = new SignUpPage();

        // when
        tester.startPage(page);

        // then
        assertThat(summary()).isNull();
    }

    @Test
    void givenAnErrorSummary_whenTheFormHasErrors_thenItIsAFocusableDestructiveAlertWithoutARole() {
        // given
        signUp();

        // when
        submitWithErrors();

        // then
        assertThat(summary()).isNotNull();
        assertThat(summary().getAttribute("data-variant")).isEqualTo("destructive");
        assertThat(summary().getAttribute("tabindex")).isEqualTo("-1");
        assertThat(summary().getAttribute("role")).isNull();
    }

    @Test
    void givenAnErrorSummaryShowingTheDefault_whenTheFormHasErrors_thenItListsOnlyTheFormsOwnErrorEscapedUnderItsTitle() {
        // given
        SignUpPage page = signUp();

        // when
        submitWithErrors();

        // then
        assertThat(page.errors.getShow()).isEqualTo(SwFormErrors.Show.GLOBAL);
        assertThat(html()).contains("There is a problem", "The passwords &lt;don&#039;t&gt; match.");
        assertThat(items()).hasSize(1);
    }

    @Test
    void givenAnErrorSummaryAndAnOuterFeedbackPanel_whenTheFormHasErrors_thenTheFormsErrorIsShownOnlyOnce() {
        // given
        signUp();

        // when
        submitWithErrors();

        // then
        assertThat(html().split("The passwords", -1)).hasSize(2);
    }

    @Test
    void givenAnErrorSummaryShowingAll_whenTheFormHasErrors_thenTheFormsErrorComesFirstAndAFieldErrorLinksToItsControl() {
        // given
        SignUpPage page = signUp();
        String emailId = emailInputId();
        page.errors.setShow(SwFormErrors.Show.ALL);

        // when
        submitWithErrors();

        // then
        assertThat(items()).hasSize(2);
        assertThat(items().get(0).getValue()).contains("The passwords");
        TagTester link = items().get(1).getChild("a");
        assertThat(link).isNotNull();
        assertThat(link.getAttribute("href")).isEqualTo("#" + emailId);
        assertThat(link.getValue()).contains("Email");
    }

    @Test
    void givenAnErrorSummaryShowingAll_whenTheFormHasErrors_thenTheFieldStillShowsItsOwnError() {
        // given
        signUp().errors.setShow(SwFormErrors.Show.ALL);

        // when
        submitWithErrors();

        // then
        assertThat(tester.getTagByWicketId("error").getValue()).contains("Email");
    }

    @Test
    void givenASummaryTitleOfYourOwnAtHeadingLevelTwo_whenTheFormHasErrors_thenTheTitleIsAnEscapedLevelTwoHeading() {
        // given
        signUp().errors.setHeadingLevel(2).setTitle("Check <these> details");

        // when
        submitWithErrors();

        // then
        assertThat(title().getAttribute("role")).isEqualTo("heading");
        assertThat(title().getAttribute("aria-level")).isEqualTo("2");
        assertThat(title().getValue()).isEqualTo("Check &lt;these&gt; details");
    }

    @Test
    void givenAnErrorSummary_whenHeadingLevelSevenIsSet_thenItIsRefused() {
        // given
        SwFormErrors errors = new SignUpPage().errors;

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> errors.setHeadingLevel(7));
    }

    @Test
    void givenAHeadingLevelAndTitleRemovedWithNull_whenTheFormHasErrors_thenTheDefaultTitleIsPlainText() {
        // given
        signUp().errors.setHeadingLevel(2).setTitle("Check <these> details").setHeadingLevel(null).setTitle((String) null);

        // when
        submitWithErrors();

        // then
        assertThat(title().getAttribute("role")).isNull();
        assertThat(title().getValue()).isEqualTo("There is a problem");
    }

    @ParameterizedTest
    @CsvSource({"it,C&#039;è un problema", "ja,問題があります"})
    void givenASessionLanguage_whenTheFormHasErrors_thenTheDefaultTitleIsTranslated(String language, String expected) {
        // given
        signUp();
        tester.getSession().setLocale(Locale.forLanguageTag(language));

        // when
        submitWithErrors();

        // then
        assertThat(title().getValue()).isEqualTo(expected);
    }

    @Test
    void givenAnAutofocusedSummary_whenTheFormHasErrors_thenTheSummaryIsMarkedAutofocus() {
        // given
        signUp().errors.setAutofocus(true);

        // when
        submitWithErrors();

        // then
        assertThat(summary().getAttribute("autofocus")).isEqualTo("autofocus");
    }

    @Test
    void givenAnAutofocusedSummary_whenAnAjaxSubmitHasErrors_thenTheSummaryIsFocused() {
        // given
        signUp().errors.setAutofocus(true);
        enterPasswords("secret1", "secret2");

        // when
        saveWithAjax();

        // then
        assertThat(html()).contains("Wicket.Focus.setFocusOnId('" + summary().getAttribute("id") + "')");
    }

    @Test
    void givenAnAutofocusedSummaryWithNothingToShow_whenTheFormFails_thenTheFirstControlWithAnErrorIsFocused() {
        // given
        signUp().errors.setAutofocus(true);
        String emailId = emailInputId();

        // when
        submitWithoutEmail();

        // then
        assertThat(summary()).isNull();
        assertThat(html()).contains("document.getElementById(\"" + emailId + "\")");
    }

    @Test
    void givenAnAutofocusedSummaryWithNothingToShow_whenAnAjaxSubmitFails_thenTheFirstControlWithAnErrorIsFocused() {
        // given
        signUp().errors.setAutofocus(true);
        String emailId = emailInputId();
        enterPasswords("same", "same");

        // when
        saveWithAjax();

        // then
        assertThat(html()).contains("Wicket.Focus.setFocusOnId('" + emailId + "')");
    }

    @Test
    void givenAnErrorSummary_whenAnAjaxSubmitHasAFormError_thenTheResponseShowsIt() {
        // given
        signUp();
        enterPasswords("secret1", "secret2");

        // when
        saveWithAjax();

        // then
        assertThat(html()).contains("The passwords");
    }

    @Test
    void givenASummaryShowingAnErrorAfterAjax_whenEverythingIsFixedAndSaved_thenTheResponseReplacesTheSummaryWithoutTheError() {
        // given
        signUp();
        String summaryId = Objects.requireNonNull(tester.getTagByWicketId("errors").getAttribute("id"));
        enterPasswords("secret1", "secret2");
        saveWithAjax();
        fixEverything();

        // when
        saveWithAjax();

        // then
        assertThat(html()).doesNotContain("The passwords").contains("id=\"" + summaryId + "\"");
    }

    @Test
    void givenARenderedErrorSummary_whenThePageIsSerialized_thenItSucceeds() throws IOException {
        // given
        SignUpPage page = signUp();

        // when / then
        try (var out = new ObjectOutputStream(new ByteArrayOutputStream())) {
            assertThatNoException().isThrownBy(() -> out.writeObject(page));
        }
    }
}
