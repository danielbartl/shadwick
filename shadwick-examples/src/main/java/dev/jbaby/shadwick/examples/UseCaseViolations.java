package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.components.form.BaseSwField;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.apache.wicket.Component;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.util.visit.IVisit;

/**
 * Shows a use case's Bean Validation errors on a form: each violation on the field whose id is the violated property,
 * the others on the form (for {@code SwFormErrors}). Call it where the form calls the use case.
 */
public final class UseCaseViolations {
    private UseCaseViolations() {
    }

    public static void show(Form<?> form, ConstraintViolationException exception) {
        for (ConstraintViolation<?> violation : exception.getConstraintViolations()) {
            BaseSwField<?, ?, ?> field = field(form, property(violation));
            if (field != null) {
                field.getInput().error(violation.getMessage());
            } else {
                form.error(violation.getMessage());
            }
        }
    }

    // The last name in the path: "email" for create.command.email
    private static String property(ConstraintViolation<?> violation) {
        String property = null;
        for (Path.Node node : violation.getPropertyPath()) property = node.getName();
        return property;
    }

    private static BaseSwField<?, ?, ?> field(Form<?> form, String property) {
        if (property == null) return null;
        return form.visitChildren(BaseSwField.class, (Component field, IVisit<BaseSwField<?, ?, ?>> visit) -> {
            if (property.equals(field.getId())) visit.stop((BaseSwField<?, ?, ?>) field);
        });
    }
}
