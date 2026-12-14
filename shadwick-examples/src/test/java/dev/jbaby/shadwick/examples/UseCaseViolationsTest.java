package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.components.SwFormErrors;
import dev.jbaby.shadwick.components.SwSubmitButton;
import dev.jbaby.shadwick.components.form.SwEmailField;
import dev.jbaby.shadwick.components.form.SwPasswordField;
import dev.jbaby.shadwick.components.form.SwTextField;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UseCaseViolationsTest {
    private static final List<NewResident> CREATED = new ArrayList<>();
    private static final List<NewResident> ASKED = new ArrayList<>();
    private WicketTester tester;

    @BeforeEach
    void start() {
        CREATED.clear();
        ASKED.clear();
        tester = new WicketTester(new ExamplesApplication());
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    /** What the use case takes, with its rules. */
    record NewResident(@NotBlank(message = "Enter a name.") String name,
                       @NotBlank(message = "Enter an email address.") @Email(message = "Enter a valid email address.") String email,
                       @Size(min = 12, message = "Use at least 12 characters.") String password) {
        @AssertTrue(message = "A resident with this email address exists.")
        public boolean isNew() {
            return !"taken@example.com".equals(email);
        }
    }

    /** The use case: checks its rules all at once, as a Spring @Validated service would. */
    static final class Residents {
        private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

        static void create(NewResident resident) {
            ASKED.add(resident);
            var violations = VALIDATOR.validate(resident);
            if (!violations.isEmpty()) throw new ConstraintViolationException(violations);
            CREATED.add(resident);
        }
    }

    public static class RegistrationPage extends WebPage implements IMarkupResourceStreamProvider {
        private final Model<String> name = Model.of();
        private final Model<String> email = Model.of();
        private final Model<String> password = Model.of();

        @Override
        protected void onInitialize() {
            super.onInitialize();
            Form<Void> form = new Form<>("form");
            add(form);
            form.add(new SwFormErrors("errors", form));
            form.add(new SwTextField<>("name", "Name", name));
            form.add(new SwEmailField("email", "Email", email).setAddressValidation(false));
            form.add(new SwPasswordField("password", "Password", password).setRequired(false));
            form.add(SwSubmitButton.onSubmit("save", "Save", target -> {
                try {
                    Residents.create(new NewResident(name.getObject(), email.getObject(), password.getObject()));
                } catch (ConstraintViolationException e) {
                    UseCaseViolations.show(form, e);
                }
            }));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><head><title>Residents</title></head><body><form wicket:id='form'>"
                    + "<div wicket:id='errors'></div><div wicket:id='name'></div><div wicket:id='email'></div>"
                    + "<div wicket:id='password'></div><button wicket:id='save'></button></form></body></html>");
        }
    }

    private void submit(String name, String email, String password) {
        tester.startPage(RegistrationPage.class);
        var form = tester.newFormTester("form");
        form.setValue("name:input", name);
        form.setValue("email:input", email);
        form.setValue("password:input", password);
        tester.executeAjaxEvent("form:save", "click");
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    @Test
    void whenAFormWithSeveralMistakesIsSubmitted_thenTheUseCaseSeesItDespiteTheFieldsTypes() {
        // when
        submit("", "not-an-address", "");

        // then
        assertThat(ASKED).containsExactly(new NewResident(null, "not-an-address", null));
        assertThat(CREATED).isEmpty();
    }

    @Test
    void whenTheUseCaseRefusesSeveralFields_thenEachFieldShowsItsOwnMessageAtOnce() {
        // when
        submit("", "not-an-address", "short");

        // then
        assertThat(html()).contains("Shadwick.fieldFeedback(", "Enter a name.", "Enter a valid email address.",
                "Use at least 12 characters.");
        assertThat(html()).doesNotContain("style=", " onclick=", " onchange=");
    }

    @Test
    void whenAViolationNamesNoField_thenTheFormShowsIt() {
        // when
        submit("Ada", "taken@example.com", "a long enough password");

        // then
        assertThat(html()).contains("A resident with this email address exists.");
        assertThat(CREATED).isEmpty();
    }

    @Test
    void whenTheUseCaseAccepts_thenTheResidentIsCreated() {
        // when
        submit("Ada", "ada@example.com", "a long enough password");

        // then
        assertThat(CREATED).containsExactly(new NewResident("Ada", "ada@example.com", "a long enough password"));
    }
}
