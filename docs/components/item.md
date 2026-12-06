# Item

> **New in 0.3.0, not yet released.** Items aren't in 0.2.0.

An item is a row with media at the start (an icon, an avatar or a picture), a title with a line or two under it, and
actions at the end, as shadcn's Item. Use items for settings, people, notifications, files or integrations. For a
self-contained block with its own header and footer, use a [card](cards.md); for values to compare across columns, a
[table](table.md); for a file with an upload state, an [attachment](attachments.md).

Shadwick has items in three layers:

- `SwItemGroup<T>` lists rows from a model, one item per row, as Wicket Oat's `OatList`.
- `SwItem` is one item that you build in Java.
- `Sw.Behaviors.item()`, `itemGroup()`, `itemMedia()` and `itemTitle()` style your own markup.

## A list from a model

```java
add(new SwItemGroup<>("team", teamModel, Person::name)
        .setDescription(Person::role)
        .setRowKey(Person::id)
        .setMedia((id, person) -> new SwAvatar(id, SwAvatar.initialsOf(person.getObject().name())))
        .addAction("Message", (target, person) -> openMessage(target, person))
        .setLink(PersonPage.class, person -> new PageParameters().set("id", person.id()))
        .setVariant(ItemBehavior.Variant.OUTLINE)
        .setEmptyState(id -> new SwEmptyState(id, "No one yet", "Invite your team to share the inbox.")));
```

```html
<div wicket:id="team"></div>
```

The group renders a native list (`<ul>`, each item an `<li>`), so screen readers announce how many items there are.
The rows are read once per request and shown in the model's order. The title and description functions may return
any value; a blank description is not shown.

- **Media:** `setIcon(row -> "mail")` for a bundled or [registered icon](icons.md), `setImage(row -> url)` for a
  picture cropped to a square, or `setMedia((id, row) -> component)` for anything else, such as an avatar. Its text
  alternative is empty: the title names the item. A row whose icon or picture is `null`, or whose media hides
  itself, has no media.
- **Actions:** `addAction(label, (target, row) -> …)` adds an outline button that runs over Ajax; call it again for
  more buttons. `setActions((id, row) -> component)` takes a panel or fragment of your own, such as a dropdown menu.
- **Header and footer:** `setHeader` and `setFooter` take a line of their own above and below the rest, such as a
  picture in a grid.
- **Look:** `setVariant` (`DEFAULT`, `OUTLINE`, `MUTED`), `setSize` (`DEFAULT`, `SMALL`, `EXTRA_SMALL`),
  `setSeparators(true)` for lines between rows without a border, `setLayout(ItemGroupBehavior.Layout.GRID)` for as
  many columns as fit, and `setHeadingLevel(3)` to make every title a heading that screen reader users can jump to.
- **No rows:** `setEmptyState(id -> component)` shows a component, such as an [empty state](empty-state.md), instead
  of the list.
- **Row keys:** `setRowKey(row -> id)` gives each row a stable, unique and serializable key. An action, a click and
  the models the slots get then find the row they were shown for, even when the list has changed since, such as rows
  other people add or remove; when that row is gone, an action or click does nothing and the group shows the current
  rows. Without a key a row is found by its position, as in a Wicket `ListView`, which suits a list that doesn't
  change while it's on screen.

The group has a markup id, so `target.add(group)` shows changed rows after an Ajax request.

## One item

```java
add(new SwItem("twoFactor", "Two-factor authentication")
        .setDescription("Ask for a code from an authenticator app at every sign-in.")
        .setIcon("shield-check")
        .addAction("Enable", target -> enableTwoFactor(target))
        .setVariant(ItemBehavior.Variant.OUTLINE));
```

```html
<div wicket:id="twoFactor"></div>
```

`SwItem` has the same options for a single item: `setDescription`, `setIcon`, `setImage`, `setMedia`,
`setMediaVariant`, `addAction`, `setActions`, `setHeader`, `setFooter`, `setHeadingLevel`, `setVariant` and
`setSize`. Each slot's factory gets the id to use and returns a `Panel` or `Fragment`. Inside your own `<ul>` with
`Sw.Behaviors.itemGroup()`, bind it to an `<li>`.

## Links

An item can be a link: to a URL (`setLink("/settings/billing")`; a path starting with `/` is relative to the
application's context), to a bookmarkable page (`setLink(Page.class, parameters)`), or over Ajax
(`setOnClick(target -> …)`). `SwItemGroup` takes the same with a function of the row. The latest call wins.

The title becomes the link, and the link covers the whole item, so a click anywhere on it follows the link. The
item tints while the pointer is over it, and shows a focus ring while its link has the keyboard focus. Actions and
any other control in the item stay above the link and keep working on their own, so an item can be a link and have a
button. Page and URL links work without JavaScript.

Shadleaf renders a link item as an `<a>` around the whole item instead. A link can't hold buttons, so Shadwick puts
the link on the title.

## Your own markup

The behaviors give your own markup the item's look. The other parts are classes:

```java
WebMarkupContainer inboxes = new WebMarkupContainer("inboxes");
inboxes.add(Sw.Behaviors.itemGroup());
WebMarkupContainer inbox = new WebMarkupContainer("inbox");
inbox.add(Sw.Behaviors.item().setVariant(ItemBehavior.Variant.MUTED));
inbox.add(new WebMarkupContainer("media").add(Sw.Behaviors.itemMedia().setVariant(ItemMediaBehavior.Variant.ICON))
        .add(new SwIcon("icon", "inbox")));
inbox.add(new WebMarkupContainer("title").add(Sw.Behaviors.itemTitle().setHeadingLevel(3)));
inboxes.add(inbox);
add(inboxes);
```

```html
<ul wicket:id="inboxes">
  <li wicket:id="inbox">
    <div wicket:id="media"><svg wicket:id="icon"></svg></div>
    <div class="sw-item-content">
      <div wicket:id="title"><a class="sw-item-link" href="/inboxes/support">Shared inbox</a></div>
      <p class="sw-item-description">support@clover.example, 12 open tickets</p>
    </div>
    <div class="sw-item-actions"><a class="sw-button" data-variant="outline" data-size="sm" href="/inboxes/support/settings">Settings</a></div>
  </li>
</ul>
```

- `sw-item-content` holds the title and the description; a second content block after the first (a date, a price)
  stays as wide as its text.
- `sw-item-description` is clamped to two lines.
- `sw-item-actions`, `sw-item-header` and `sw-item-footer` are the other parts; the header and footer take the full
  width.
- `<a class="sw-item-link">` in the title makes the item a link.
- `Sw.Behaviors.itemGroup()` adds `role="list"`, which keeps the list semantics without list markers. For a line
  between items, put `<li aria-hidden="true"><div class="sw-separator sw-item-separator"></div></li>` between them.
- On a `<div>` group, give each item `role="listitem"`.

Slot content and header pictures are selected as direct children of their part, so in development, where Wicket
keeps its `<wicket:panel>` tags, a header picture inside a panel or fragment isn't cropped until the tags are
stripped (`getMarkupSettings().setStripWicketTags(true)`, the default in deployment).


## Coming from Wicket Oat

`OatList` becomes `SwItemGroup`, with shadcn's names for its parts:

| Wicket Oat | Shadwick |
|---|---|
| `new OatList<>(id, rows, title)` | `new SwItemGroup<>(id, rows, title)` |
| `setSubtitle(fn)` | `setDescription(fn)` |
| `setLeading((id, row) -> …)` | `setMedia((id, row) -> …)`, or `setIcon` / `setImage` |
| `setTrailing((id, row) -> …)` | `setActions((id, row) -> …)`, or `addAction` |
| `setOnClick((target, row) -> …)` | `setOnClick((target, row) -> …)`, or `setLink` |
| `setEmptyState(id -> …)` | `setEmptyState(id -> …)` |

The **Item** showcase (`/items`) shows the variants and sizes, a setting with an action, a team that links to each
person, notifications with separators, a grid with pictures, your own markup and an empty group.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-item` | `data-size` (`sm`, `xs`), `data-variant` (`muted`, `outline`) |  |
| `sw-item-actions` |  |  |
| `sw-item-content` |  |  |
| `sw-item-description` |  |  |
| `sw-item-footer` |  |  |
| `sw-item-group` | `data-layout` (`grid`) |  |
| `sw-item-header` |  |  |
| `sw-item-link` |  |  |
| `sw-item-media` | `data-variant` (`icon`, `image`) |  |
| `sw-item-separator` |  |  |
| `sw-item-title` |  |  |
<!-- /styling-hooks -->
