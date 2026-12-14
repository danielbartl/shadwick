# Text and number inputs

`SwEmailField`, `SwPasswordField`, `SwSearchField`, `SwTelField`, `SwUrlField` and
`SwNumberField<N>` share the same field wrapper, models and inline Ajax feedback:

```java
form.add(new SwEmailField("email").setRequired(true));
form.add(new SwPasswordField("password"));
form.add(new SwSearchField("query").setPlaceholder("Search projects"));
form.add(new SwTelField("telephone"));
form.add(new SwUrlField("website"));
form.add(new SwNumberField<Integer>("seats").setMin(1).setMax(10).setStep(1));
```

This example inherits models from a parent `CompoundPropertyModel`. Bind each field to a `<div wicket:id="...">`.
Email and URL use Wicket's server validators. Search and telephone accept arbitrary text; add application validators
when you need stricter rules. Password fields are required by default, clear their model on detach and never echo
values into HTML, following Wicket's `PasswordTextField`. Use `.setRequired(false)` for an optional password.

Number fields support integer and decimal types (including `BigDecimal`), min/max/step values or models, and native
HTML number formatting independent of the session locale. For an empty plain model, provide `.setType(Integer.class)`
(or the appropriate number class); compound models know their property type. Min/max are enforced by Wicket on the
server. **Step is a browser hint**, not a server validator: add a validator if alignment to the step is a domain rule.
A zero step renders Wicket's `step="any"` convention. Access the native component with `getInput()` for further options.

Native email, URL and number controls may perform browser validation before a submit. The showcase's **Inputs** page
uses `novalidate` on its forms so it can demonstrate Wicket's inline server errors, normal submission and Ajax focus
preservation. After an invalid Ajax submit the password stays in the existing browser input without being sent back
in the response; a full page render leaves it blank.

## Leaving the rules to the use case

> **New in 0.4.0, not yet released.** `SwEmailField.setAddressValidation` isn't in 0.3.0.

When the application checks its rules once, in the use case, for example with Bean Validation, a field's own rule
gets in the way: Wicket stops a submit at the first field error, before `onSubmit` runs, so the user sees an invalid
email address first and the use case's other errors only on the next submit. Turn the fields' own rules off and show
the use case's errors instead:

```java
form.add(new SwEmailField("email").setAddressValidation(false)); // still type="email", with its keyboard
form.add(new SwPasswordField("password").setRequired(false));    // required by default, as in Wicket
form.add(AttributeModifier.replace("novalidate", "novalidate")); // the browser's own email check too
```

The browser checks an email input itself before a submit; `novalidate` on the form leaves that to the server as well.
Catch the use case's `ConstraintViolationException` where the form calls it, and show each violation on the field whose
id is the violated property, the others on the form ([`SwFormErrors`](forms.md) lists those):

```java
form.add(SwSubmitButton.onSubmit("save", "Save", target -> {
    try {
        residents.create(new NewResident(name.getObject(), email.getObject(), password.getObject()));
    } catch (ConstraintViolationException e) {
        UseCaseViolations.show(form, e);
    }
}));
```

`UseCaseViolations` is a recipe in the examples app, not part of Shadwick; copy it into your application:

<!-- snippet: shadwick-examples/src/main/java/dev/jbaby/shadwick/examples/UseCaseViolations.java -->
```java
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
```

After an Ajax submit each field shows its error in place, as after Wicket's own validation.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-input` |  | `aria-invalid` (`true`) |
| `sw-textarea` |  | `aria-invalid` (`true`) |
<!-- /styling-hooks -->
