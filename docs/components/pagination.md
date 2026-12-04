# Pagination

`SwPagingNavigator` accepts any `IPageable`, with Previous/Next, first/last page numbers, the current page's siblings
and ellipses. A gap of one page displays that page. `setSiblings(0..10)` controls the bounded window, without allocating
one item per page. Current links have `aria-current="page"`; disabled links lose their href/tab stop and retain a
named link role. Labels/messages are component resources, and `setLabel(String/model)` distinguishes multiple navigators.
`setSize(ButtonBehavior.Size.SMALL)` (or `EXTRA_SMALL`, `LARGE`; new in 0.3.0, not yet released) sizes the links:
Previous and Next take that size, the page numbers the square icon size of the same height. Ordinary page links take
a size through `paginationLink().setSize(...)`.

```java
var query = new TableQuery(parameters);
add(new SwPagingNavigator("pages", pageable).setLabel("Project pages")
        .setPageUrl(page -> urlFor(ProjectPage.class, query.page(page))));
add(new SwPaginationSummary("summary", pageableItems));
add(new SwPaginationSize("size", pageableItems).setSizes(10, 20, 50)
        .setSizeUrl(size -> urlFor(ProjectPage.class, query.size(size))));
```

Without URL factories, the navigator/size menu update the pageable over Ajax with Wicket fallback links. Give a
component pageable an output markup ID; override `onAjaxEvent(target)` when a surrounding region or other controls
also need updating. With URL factories they are native links and work without script. `SwPaginationSummary` accepts
`IPageableItems` and locale-formats the visible range, or `setFormat(Format.PAGE)` for “Page 2 of 28”. The size menu
always includes the current size, even when not listed. Both stay independent of footer placement.

`SwPagination<T>` retains OatPagination's caller-owned `nav`/`menu`/`items` structure and `populateItem`/`of` factory:

```html
<nav wicket:id="pagination"><ul wicket:id="menu"><li wicket:id="items">
    <a wicket:id="link"><span wicket:id="label"></span></a>
</li></ul></nav>
```

Use `Sw.Behaviors.pagination()` for a named nav and `paginationLink().setCurrent(...)` for ordinary page links;
attach link behaviors to raw Wicket links, which already handle native hrefs. `Sw.Components.pagination(...)` is the
factory facade. For a list without a total count, compose Previous/Next yourself with this generic API rather than
inventing a page count for `IPageable`.

The `/tables`, `/data`, `/advanced-tables`, `/invoice` and `/pagination` showcases cover native/nested/grouped tables, compact and pinned
columns, stateful/bookmarkable navigation, row CRUD, selection and independent pagers. The landing studio uses the
actual embedded table/pagination CSS with transient browser-only sample interactions; Wicket owns data operations
in a consuming application.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-pagination` |  |  |
| `sw-pagination-content` |  |  |
| `sw-pagination-ellipsis` |  |  |
| `sw-pagination-ellipsis-label` |  |  |
| `sw-pagination-next` |  |  |
| `sw-pagination-next-text` |  |  |
| `sw-pagination-previous` |  |  |
| `sw-pagination-previous-text` |  |  |
| `sw-pagination-size` |  |  |
| `sw-pagination-size-label` |  |  |
| `sw-pagination-summary` |  |  |
<!-- /styling-hooks -->
