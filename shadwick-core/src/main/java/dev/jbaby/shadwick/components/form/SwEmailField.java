package dev.jbaby.shadwick.components.form;

import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.markup.html.form.EmailTextField;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.validation.ValidatorAdapter;
import org.apache.wicket.validation.validator.EmailAddressValidator;

/**
 * A shadcn-styled form field wrapping a native {@code <input type="email">}
 * ({@link EmailTextField}). Like Wicket's field it refuses a value that isn't an email address;
 * {@link #setAddressValidation setAddressValidation(false)} leaves that to the application, e.g. to a use case that
 * checks all its rules at once.
 */
public class SwEmailField extends BaseSwInputField<String, EmailTextField, SwEmailField> {

    /**
     * Label looked up by {@code id} in the {@code .properties} files, model inherited
     * from a parent {@code CompoundPropertyModel}.
     */
    public SwEmailField(String id) {
        this(id, null, null, null);
    }

    /** Label looked up by {@code id} in the {@code .properties} files. */
    public SwEmailField(String id, IModel<String> model) {
        this(id, null, model, null);
    }

    /** Label supplied explicitly; model inherited from a CompoundPropertyModel. */
    public SwEmailField(String id, String label) {
        this(id, Model.of(label), null, null);
    }

    public SwEmailField(String id, String label, IModel<String> model) {
        this(id, Model.of(label), model, null);
    }

    public SwEmailField(String id, IModel<String> label, IModel<String> model) {
        this(id, label, model, null);
    }

    public SwEmailField(String id, IModel<String> label, IModel<String> model, IModel<String> description) {
        super(id, label, model, description);
    }

    /**
     * Whether the field refuses a value that isn't an email address (Wicket's {@link EmailAddressValidator}), as by
     * default. {@code false} keeps the email input, its keyboard and autofill, but accepts any text, for an
     * application that checks addresses itself, such as with Bean Validation, and shows all errors of a submit at once.
     */
    public SwEmailField setAddressValidation(boolean addressValidation) {
        EmailAddressValidator validator = EmailAddressValidator.getInstance();
        // Wicket wraps the validator in a ValidatorAdapter
        boolean validating = getInput().getValidators().stream()
                .anyMatch(v -> v == validator || v instanceof ValidatorAdapter<?> adapter && adapter.getValidator() == validator);
        if (validating && !addressValidation) getInput().remove(validator);
        if (!validating && addressValidation) getInput().add(validator);
        return this;
    }

    @Override
    protected EmailTextField newInput(String id, IModel<String> model) {
        return new EmailTextField(id, model) {
            @Override
            protected void onComponentTag(ComponentTag tag) {
                tag.put("type", "email");
                super.onComponentTag(tag);
            }
        };
    }
}
