package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.components.SwFormErrors;
import dev.jbaby.shadwick.components.SwSubmitButton;
import dev.jbaby.shadwick.components.form.SwEmailField;
import dev.jbaby.shadwick.components.form.SwNumberField;
import dev.jbaby.shadwick.components.form.SwPasswordField;
import dev.jbaby.shadwick.components.form.SwSearchField;
import dev.jbaby.shadwick.components.form.SwTelField;
import dev.jbaby.shadwick.components.form.SwTextField;
import dev.jbaby.shadwick.components.form.SwUrlField;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Button;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.validation.validator.StringValidator;

import java.io.Serializable;
import java.math.BigDecimal;

/** Everyday native input types with Wicket validation, normal and Ajax submission. */
public class InputPage extends BasePage {

    public InputPage(PageParameters parameters) {
        super(parameters);
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        add(normalForm());
        add(ajaxForm());
        add(useCaseForm());
    }

    private Form<Settings> normalForm() {
        Label saved = new Label("saved", Model.of(""));
        Form<Settings> form =
                new Form<>("form", new CompoundPropertyModel<>(new Settings())) {

                    @Override
                    protected void onSubmit() {
                        saved.setDefaultModelObject(
                                "Saved "
                                        + getModelObject().email
                                        + "; seats "
                                        + getModelObject().seats
                                        + ".");
                    }
                };
        addFields(form);
        form.add(new Button("save").add(Sw.Behaviors.button()));
        form.add(saved);
        return form;
    }

    private Form<Settings> ajaxForm() {
        Label ajaxSaved = new Label("saved", Model.of(""));
        ajaxSaved.setOutputMarkupId(true);
        Form<Settings> ajaxForm =
                new Form<>("ajaxForm", new CompoundPropertyModel<>(new Settings()));
        addFields(ajaxForm);
        ajaxForm.add(
                SwSubmitButton.onSubmit(
                        "save",
                        "Save settings",
                        target -> {
                            ajaxSaved.setDefaultModelObject(
                                    "Saved "
                                            + ajaxForm.getModelObject().email
                                            + "; seats "
                                            + ajaxForm.getModelObject().seats
                                            + ".");
                            target.add(ajaxSaved);
                        }));
        ajaxForm.add(ajaxSaved);
        return ajaxForm;
    }

    /**
     * The use case checks every rule at once with Bean Validation, so the fields check none of their own: the email
     * field keeps its type and keyboard, the password isn't required. Each violation shows on its field
     * ({@link UseCaseViolations}), the use case's own rule in the summary.
     */
    private Form<Account> useCaseForm() {
        Label created = new Label("created", Model.of(""));
        created.setOutputMarkupId(true);
        Form<Account> form = new Form<>("useCaseForm", new CompoundPropertyModel<>(new Account()));
        SwFormErrors errors = new SwFormErrors("errors", form);
        errors.setOutputMarkupId(true);
        form.add(errors);
        form.add(new SwTextField<String>("name"),
                new SwEmailField("email").setAddressValidation(false),
                new SwPasswordField("password").setRequired(false).setDescription("At least 12 characters."));
        form.add(SwSubmitButton.onSubmit("create", "Create account", target -> {
            Account account = form.getModelObject();
            try {
                Accounts.create(new NewAccount(account.name, account.email, account.password));
                created.setDefaultModelObject("Created an account for " + account.email + ".");
            } catch (ConstraintViolationException e) {
                UseCaseViolations.show(form, e);
                created.setDefaultModelObject("");
            }
            target.add(errors, created);
        }));
        form.add(created);
        return form;
    }

    /** What the use case takes, with its rules. */
    record NewAccount(@NotBlank(message = "Enter a name.") String name,
                      @NotBlank(message = "Enter an email address.") @Email(message = "Enter a valid email address.") String email,
                      @NotNull(message = "Choose a password.") @Size(min = 12, message = "Use at least 12 characters.") String password) {
        @AssertTrue(message = "An account with this email address exists already.")
        public boolean isNew() {
            return !"taken@example.com".equalsIgnoreCase(email);
        }
    }

    /** The use case: checks its rules all at once, as a Spring {@code @Validated} service would. */
    static final class Accounts {
        private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

        private Accounts() {
        }

        static void create(NewAccount account) {
            var violations = VALIDATOR.validate(account);
            if (!violations.isEmpty()) throw new ConstraintViolationException(violations);
        }
    }

    private static void addFields(Form<Settings> form) {
        form.add(email(), password(), search(), telephone(), website(), seats(), budget());
    }

    private static SwEmailField email() {
        return new SwEmailField("email").setRequired(true).setPlaceholder("you@example.com");
    }

    private static SwPasswordField password() {
        return new SwPasswordField("password")
                .setDescription("Required by default. Never rendered back into HTML.");
    }

    private static SwSearchField search() {
        return new SwSearchField("search")
                .setPlaceholder("Search projects")
                .addValidator(StringValidator.maximumLength(40));
    }

    private static SwTelField telephone() {
        return new SwTelField("telephone")
                .setDescription("International numbers and punctuation are allowed.");
    }

    private static SwUrlField website() {
        return new SwUrlField("website").setPlaceholder("https://example.com");
    }

    private static SwNumberField<Integer> seats() {
        return new SwNumberField<Integer>("seats")
                .setRequired(true)
                .setMin(1)
                .setMax(10)
                .setStep(1)
                .setDescription("From 1 to 10 seats.");
    }

    private static SwNumberField<BigDecimal> budget() {
        return new SwNumberField<BigDecimal>("budget")
                .setMin(BigDecimal.ZERO)
                .setMax(new BigDecimal("1000"))
                .setStep(new BigDecimal("0.5"))
                .setDescription("Decimal input; step is a browser hint.");
    }

    public static class Settings implements Serializable {

        public String email;
        public String password;
        public String search;
        public String telephone;
        public String website;
        public Integer seats = 2;
        public BigDecimal budget = new BigDecimal("12.5");
    }

    public static class Account implements Serializable {

        public String name;
        public String email;
        public String password;
    }

    @Override
    protected String getTitle() {
        return "Inputs";
    }
}
