# Empty state

Use `SwEmptyState` when a list, search or workspace has no content and the user needs context or a next step.

```java
add(new SwEmptyState("empty", "No projects yet", "Create one to get started.").setIcon("folder"));
```

```html
<div wicket:id="empty"></div>
```

The title and message accept strings or models. A blank message hides its description; `setIcon(null)` hides
media. A dashed outline marks out the empty state's area by default; `setBorder(false)` leaves it out where a card,
table or panel already frames it. Use `setContent(component)` with `SwEmptyState.CONTENT_ID` for a panel/fragment containing real actions.
The component rejects an incorrect slot ID. Give action buttons visible names and place the empty-state title in an appropriate page context. The component does not create a project or decide when a list
is empty; visibility and callbacks belong to the application. `SwDataTable.setEmptyState(...)` accepts custom
empty content for a filtered table.

> **New in 0.2.0.** `setBorder`; in 0.1.0 every empty state has the dashed outline.

> **New in 0.3.0, not yet released.** `setHeadingLevel` isn't in 0.2.0; there the title is always an `<h3>`.

The title is an `<h3>` by default. `setHeadingLevel(2)` makes it an `<h2>` (any level 1 to 6) to fit the page's
outline, and `setHeadingLevel(null)` a paragraph, for an empty state inside a card or a table that isn't a section of
its own. It looks the same whatever its element.
