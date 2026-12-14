# Filter

A row of chips choosing one value, such as the status of the orders shown below it: as radio buttons over Ajax
(`SwFilter`), or as links that put the value in the address (`SwLinkFilter`).

> **New in 0.2.0.** `SwFilter` isn't in 0.1.0.

`SwFilter<T>` follows Wicket Oat's `OatFilter`. Choosing a chip sets the model and runs `onChange` over Ajax, for example
to re-render the list it filters:

```java
add(SwFilter.onChange("status", status, Model.ofList(List.of(Status.values())),
                target -> target.add(orders))
        .setChoiceRenderer(new EnumChoiceRenderer<>(this))
        .setNullValid(true));
```

```html
<div wicket:id="status"></div>
```

- **The chips** are native radio buttons in the [toggle](toggles-input-groups.md) style, outlined and small: Tab
  reaches the group, the arrow keys choose, and the chosen chip is filled. They aren't re-rendered when one is chosen,
  so the focus stays where the arrow keys put it.
- **"All".** `setNullValid(true)` adds a first chip for no value (`null`), named by the `SwFilter.all` resource
  ("All"). Without it a value must be chosen, also by a request made up or out of date.
- **Values.** Strings, numbers and enums are their own ids; set `setChoiceRenderer(...)` for other types and for
  translated texts (`new EnumChoiceRenderer<>(this)` looks up `Status.OPEN` and so on). The choices are read once per
  request; a `null` among them is left out.
- **The model** can be inherited from a `CompoundPropertyModel` by the filter's id, as a field's is.
- **Its name for screen readers** is looked up by its id in your `.properties` files, or set with `setLabel(...)`.

Without JavaScript an **Apply** button (`SwFilter.apply`) shows next to the chips: it submits the choice, and the page
renders again with the list filtered. `onChange` is only for Ajax.

## Counts

> **New in 0.3.0.** `setCount` isn't in 0.2.0.

`setCount(...)` shows a number after each chip's text, such as how many orders have that status: "Open 12". The number
is part of the chip's name for screen readers, quieter than the text except on the chosen chip, and formatted in the
page's locale ("1,203", "1.203"). The function is called once per chip and request, with `null` for "All"; return
`null` for a chip without a count:

```java
.setCount(status -> status == null ? orders.count() : orders.countByStatus(status))
```

## Filtering by the address

> **New in 0.3.0.** `SwLinkFilter` isn't in 0.2.0.

`SwLinkFilter<T>` is the same row of chips as links. Each links to the current page with a page parameter set to its
value (`?status=OPEN`), so the filtered list has its own address: it can be bookmarked and shared, Back returns to the
list before, and it works without JavaScript. The chosen chip is filled and marked `aria-current="page"`. The filter's
model is the value in the address; filter your list by it:

```java
SwLinkFilter<Status> status = new SwLinkFilter<>("status", Model.ofList(List.of(Status.values())), "status")
        .setChoiceRenderer(new EnumChoiceRenderer<>(this))
        .setNullValid(true)
        .setCount(value -> tickets.count(value))
        .setResetParameters("page");
add(status);
add(new TicketList("tickets", status.getModel()));
```

```html
<div wicket:id="status"></div>
```

- **The address.** The third argument names the page parameter. Values are written by the renderer's ids, as with
  `SwFilter`: strings, numbers and enums are their own (`?status=OPEN`). "All" (`setNullValid(true)`, the
  `SwLinkFilter.all` resource) links to the page without the parameter.
- **Other parameters stay,** such as a second filter or the sort order, so filters combine. `setResetParameters(...)`
  names the ones that must start again, such as a page number.
- **A missing or unknown value** is "All", or the first value when there is no "All": a page always shows a chosen
  chip, also for an address made up or out of date.
- **A default value** (**new in 0.4.0, not yet released**): `setDefault(value)` is chosen instead for a missing or
  unknown value, for example 30 days where the choices are 7, 30 and 90, without changing their order. Its link
  leaves the parameter out, so the page's plain address shows it. With "All" as well, "All" links with an empty
  value (`?days`), since the plain address stands for the default. The default must be one of the values.
- **The model** follows the address and can't be set; a link chooses. Its name for screen readers (the `<nav>`'s
  `aria-label`) is looked up by the filter's id or set with `setLabel(...)`.

Use `SwFilter` when the choice belongs to the page's state, such as a list updated over Ajax beside a selected item;
use `SwLinkFilter` when a filtered list deserves its own address.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-filter` |  |  |
| `sw-filter-count` |  |  |
<!-- /styling-hooks -->
