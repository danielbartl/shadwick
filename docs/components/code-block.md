# Code block

> **New in 0.3.0, not yet released.** The code block isn't in 0.2.0.

`SwCodeBlock` shows multiline text in a monospace font, with its whitespace and line breaks kept, and a button that
copies it. Use it for a command or a configuration snippet to copy, a stack trace or a log in a details view, or an
API key to paste somewhere else. For a single key or shortcut, use [keyboard keys](keyboard.md).

```java
add(new SwCodeBlock("command", "./mvnw -B verify"));
add(new SwCodeBlock("trace", traceModel).setWrap(true));
```

```html
<div wicket:id="command"></div>
<div wicket:id="trace"></div>
```

The text comes from a `String` or a model and is escaped, so markup in it shows as written. It renders as a
`<pre><code>` inside the block, as in Shadleaf 1.2.0, and every skin sets its background, corners, padding and font
size.

## The copy button

The copy button sits in the block's top end corner. With a mouse it shows while the pointer is over the block; with
the keyboard, when Tab reaches it; on a touch screen it always shows. A click copies the text and shows a check mark
for a moment, and screen readers hear "Copied".

The button needs JavaScript and the browser's Clipboard API, which browsers offer only on HTTPS and on `localhost`.
Without either, the button is not shown, and people select the text themselves. `setCopyable(false)` leaves it out.
The button's name and the announcement are the resources `SwCodeBlock.copy` and `SwCodeBlock.copied`, in all nine
languages.

## Long lines

Long lines scroll horizontally inside the block, so it never widens the page. The text takes the keyboard focus, so
it can be scrolled with the arrow keys too. `setWrap(true)` breaks long lines instead.

To limit the height of a long block, give the text a `max-height` in your own stylesheet; it then scrolls vertically:

```css
.sw-code-block-content {
  max-height: 20rem;
}
```

## Highlighting

Shadwick has no syntax highlighting and no line numbers. `setLanguage("java")` writes `class="language-java"` on the
`<code>` element, which highlighters such as highlight.js and Prism look for. Add the highlighter's script and
stylesheet as Wicket resources in your page's `renderHead`, so they carry the nonce of the strict
Content-Security-Policy, and run it from your own script file, for example `hljs.highlightAll()`. A highlighter theme
that sets its own background replaces the block's muted one.

## Your own markup

`Sw.Behaviors.codeBlock()` styles your own `<pre>` the same way, with `setWrap(true)` for long lines. It makes the
`<pre>` focusable unless your markup sets a `tabindex`. It has no copy button, which needs the markup `SwCodeBlock`
owns:

```java
add(new Label("query", "SELECT id, subject FROM ticket WHERE status = 'OPEN';").add(Sw.Behaviors.codeBlock()));
```

```html
<pre wicket:id="query"></pre>
```

The **Code block** showcase (`/code-block`) shows a command, a snippet with its language, a stack trace, wrapped
lines, a block without a copy button and a `<pre>` with the behavior.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-code-block` | `data-wrap` (`true`) |  |
| `sw-code-block-content` | `data-wrap` (`true`) |  |
| `sw-code-block-copied-icon` |  |  |
| `sw-code-block-copy` |  | `data-sw-copied` |
| `sw-code-block-copy-icon` |  |  |
| `sw-code-block-status` |  |  |
<!-- /styling-hooks -->
