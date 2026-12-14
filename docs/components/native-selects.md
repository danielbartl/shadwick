# Native selections

`SwDropdownChoice<T>` wraps Wicket's native `DropDownChoice<T>`. `SwListMultipleChoice<T>` is a native
`<select multiple>` list box, and `SwCheckBoxMultipleChoice<T>` presents a collection as labelled checkboxes
inside a fieldset. All three accept a choices model and an optional `IChoiceRenderer`, use the standard field
wrapper, and inherit selected models and `.properties` labels by id:

```java
var teams = Model.ofList(List.of("Design", "Engineering", "Support"));
form.add(new SwDropdownChoice<>("team", teams).setRequired(true));
form.add(new SwListMultipleChoice<>("teams", teams).setMaxRows(3).setRequired(true));
form.add(new SwCheckBoxMultipleChoice<>("channels", Model.ofList(List.of("Email", "SMS", "In-app")))
        .setInline(true).setRequired(true));
```

Bind each field to a `<div wicket:id="...">`. The dropdown property holds one choice; multi-selection properties
hold a collection, such as a mutable `List<T>`. Wicket updates existing collections in place. A required
multi-selection needs at least one valid choice; unrecognised submitted IDs cannot satisfy that requirement.
Optional multi-selections can be cleared. Use `dropdown.getInput().setNullValid(true)` to keep a selectable null
option in an optional dropdown.

## The empty option

> **Changed in 0.4.0, not yet released.** In 0.3.0 `SwDropdownChoice.setPlaceholder` wrote a `placeholder` attribute,
> which a `<select>` ignores, and the empty option's text came only from Wicket's resources.

`setPlaceholder(...)` (a String or an `IModel<String>`) is the text of the empty option, as for the custom select's
[`SwSelect.setPlaceholder`](select.md): the prompt while nothing is chosen yet, and the option for no value where
choosing nothing is valid.

```java
form.add(new SwDropdownChoice<>("category", categories, renderer)
        .setPlaceholder("Choose a category"));               // shown until a category is chosen
SwDropdownChoice<Status> status = new SwDropdownChoice<>("status", statuses)
        .setPlaceholder(new ResourceModel("allStatuses"));   // "All statuses", a choice of its own
status.getInput().setNullValid(true);
```

Without a placeholder, Wicket's texts apply: "Choose One" while nothing is chosen, and an empty option where no value
is valid. In page properties, `input.null` and `input.nullValid` word those, following Wicket's resource lookup for
the wrapped control named `input`.

Use `AjaxFormComponentUpdatingBehavior("change")` for either native select and
`AjaxFormChoiceComponentUpdatingBehavior` for the checkbox group. Pass these to `.add(...)` to attach them to the
wrapped control. Inline feedback updates without replacing the select, checkbox nodes, current selection or focus.
The **Selections** showcase (`/selections`) demonstrates normal and Ajax submits, immediate updates, a custom
renderer with stable IDs, inline and stacked checkbox groups, and disabled selections. Multi-select keyboard
interaction follows the browser and operating system; checkbox groups provide an alternative without modifier keys.

## Size

> **New in 0.3.0.** `SwDropdownChoice.setSize` isn't in 0.2.0; there a native select always has
> the default height.

`setSize(SelectBehavior.Size.SMALL)` gives a dropdown shadcn's small (`sm`) height, for toolbars and dense forms;
`DEFAULT` keeps the usual one. It takes the same sizes as the custom select's [`SwSelect.setSize`](select.md),
so switching between the two keeps the call:

```java
form.add(new SwDropdownChoice<>("sort", Model.ofList(List.of("Newest", "Oldest", "Name")))
        .setSize(SelectBehavior.Size.SMALL));
```

A list box (`SwListMultipleChoice`) has no size: its height comes from the rows it shows (`setMaxRows`).

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-native-select` |  | `aria-invalid` (`true`) |
| `sw-native-select-icon` |  |  |
| `sw-native-select-wrapper` | `data-size` (`default`, `sm`) |  |
<!-- /styling-hooks -->
