# Messages

> **New in 0.3.0.** Messages aren't in 0.2.0.

A message list shows who wrote what and when: the comments on a ticket, a conversation with a customer, or a chat
with an assistant. A message box under it is where the reader writes the next one. shadcn/ui has no message
component; Shadwick's follow Wicket Oat's `OatMessageList` and `OatMessageInput` and use shadcn's tokens, so they
match every skin and theme.

- `SwMessageList<T>` shows messages from a model, as a comment thread or a chat.
- `SwMessageInput` is the box to write in, with a Send button.
- `Sw.Behaviors.messageList()` and `message()` style your own markup.

For a record's history of events (status changes, assignments), use a [timeline](timeline.md) instead; for rows of
people or notifications with actions, an [item group](item.md).

## Comments on a ticket

```java
SwMessageList<Comment> comments = new SwMessageList<>("comments", commentsModel,
        Comment::author, Comment::text, Comment::writtenAt)
        .setRowKey(Comment::id)
        .setMine(comment -> comment.author().equals(currentUser()));
add(comments);
add(new SwMessageInput("reply", text -> commentService.add(ticket, currentUser(), text))
        .setUpdates(comments));
```

```html
<div wicket:id="comments"></div>
<div wicket:id="reply"></div>
```

The list renders a native `<ol>`, one `<li>` per message, so screen readers announce how many there are. Each message
shows its author's initials in an avatar, the author's name, the time and the text.

- **Rows:** the messages are read once per request and shown in the model's order, oldest first.
- **Text:** the text function may return any value. The text is escaped and keeps its line breaks.
- **Time:** any `java.time` value, shown in the user's locale in a `<time datetime>` element. Instants are shown in
  UTC unless you call `setTimeZone(zone)`; dates and local times are shown as they are. A message whose time is
  `null` shows none.
- **Avatar:** `setAvatar(message -> imageUrl)` shows a picture instead of the initials; `null` keeps them. The
  avatar is decorative, since the name is beside it.

## A chat with an assistant

```java
SwMessageList<Turn> conversation = new SwMessageList<>("conversation", turnsModel,
        Turn::author, Turn::text, Turn::at)
        .setPresentation(MessageListBehavior.Presentation.CHAT)
        .setRowKey(Turn::id)
        .setMine(Turn::fromCurrentUser)
        .setVariant(turn -> turn.failed() ? MessageBehavior.Variant.ERROR : MessageBehavior.Variant.DEFAULT)
        .setSources(Turn::sources)
        .setActions((id, turn) -> new TurnActions(id, turn))
        .setPending(() -> assistant.isAnswering(conversationId))
        .setPendingAuthor("Assistant");
add(conversation);
add(new SwMessageInput("ask", text -> assistant.ask(conversationId, text))
        .setUpdates(conversation)
        .setEnterSends(true));
```

- **Presentation:** a thread (`THREAD`, the default) puts every message at the start without a bubble, which reads
  well for comments. A chat (`CHAT`) puts each text in a bubble: the reader's own messages (`setMine`) at the end in
  the primary colour without an avatar, the others at the start. The author's name stays there for screen readers.
- **Errors:** `setVariant(message -> MessageBehavior.Variant.ERROR)` shows a message in the destructive colours,
  such as an answer that could not be written, and starts it with "Error:" for screen readers.
- **Sources:** `setSources(message -> List.of(MessageSource.of(label, url)))` lists links under a message, such as
  the articles an answer was taken from. A URL starting with `/` is relative to the application's context. Only
  paths and `http`, `https` and `mailto` URLs become links: any other, such as a `javascript:` URL in generated text,
  shows its label as text. `MessageSource.of(label)` is a source without an address, such as a section of a knowledge
  base, shown as text too (**new in 0.4.0, not yet released**). Such a source is a `<span>` in the links' row and
  colour, without their underline.
- **Actions:** `setActions((id, message) -> component)` puts a `Panel` or `Fragment` under a message: a Retry
  button, or a card that turns an answer into a ticket. Return an invisible component for a message without actions.
- **Your own rendering:** `setContent((id, message) -> component)` replaces the escaped text with a `Label`, `Panel`
  or `Fragment`, for example with Markdown that your application renders. Sanitise what you render: the text often comes from users or a model.

## Waiting for an answer

An assistant takes a while to answer. Start the work in the background when the question arrives, and tell the list
while it runs with `setPending(model)`: while the model is true, a last turn shows the pending author's avatar and
skeleton lines, with "Writing a reply…" for screen readers. The list checks the model every second
(`setPendingInterval(duration)`) through Wicket's shared lazy-load timer and, once it is false, shows the messages
again with the answer among them. Shadwick starts no threads: the background work, its executor and its errors
belong to the application. Without JavaScript, a link in the pending turn checks again.

## The message box

`SwMessageInput` is a form with a text box and a Send button. `onSend` gets the text without surrounding blank
space; a blank message isn't sent.

- **Required** (**new in 0.4.0, not yet released**): with `setRequired(true)` a blank message isn't ignored but
  refused, with "Write a message first." under the box (`SwMessageInput.required`, in all nine languages).
- **Refusing a message** (**new in 0.4.0, not yet released**): `onSend` calls `reject(reason)` when the message
  can't be taken, for example when the use case finds it invalid. The box keeps the text as typed and shows the
  reason as its error; nothing is updated and `onSent` doesn't run. Without JavaScript the page shows the text and
  the reason. An error put on `getBox().getInput()` in another way refuses the message too.

```java
reply = new SwMessageInput("ask", this::ask).setRequired(true).setMaxLength(2000).setUpdates(conversation);

private void ask(String question) {
    try {
        assistant.ask(conversationId, question);
    } catch (ConstraintViolationException e) {
        reply.reject(e.getConstraintViolations().iterator().next().getMessage());
    }
}
```

- **With Ajax**, Send shows a spinner while the request runs. Afterwards the box is empty and keeps the focus, the
  `setUpdates` components are shown again, and `onSent(target)` runs: override it for a toast or another update.
- **Without JavaScript**, the form posts natively, `onSend` runs and the page shows the new message.
- **Keyboard:** Ctrl+Enter (Cmd+Enter on a Mac) sends. By default Enter adds a line, as in a comment box;
  `setEnterSends(true)` makes Enter send and Shift+Enter add a line, as in a chat. Enter never sends while an input
  method is composing text, or from a touch keyboard, where Enter is the only way to start a new line.
- **Texts:** the box is named "Message" for screen readers (`setLabel`), with "Write a message…" as its placeholder
  (`setPlaceholder`). Both and the button come in all nine languages.
- **Length:** `setMaxLength(2000)` stops the box at that many characters and refuses longer text on the server,
  with the error under the box.

## New messages

`setUpdates(list)` shows the list again after a message is sent, and the pending turn does the same when an answer
arrives. Elsewhere, call `list.refresh(target)`. It replaces only the messages, not the status beside them:

- **Announcements:** each new message that isn't the reader's own is read out, such as "Assistant: Open the
  customer's profile…". New messages are found by their key: `setRowKey(message -> id)` gives each a stable one,
  and the models the content and actions slots get then find their message by it, even after the list has changed.
  Without it the key is the message's position, which works for a conversation that only grows at the end.
- **Scrolling:** the newest message is scrolled into view if the reader was at the end of the list before the
  request (or just sent a message), so a reader looking at older messages keeps their place. The list scrolls inside
  its nearest scrolling container, such as a box with a maximum height, or the page. The first render scrolls such a
  container to the end.

`target.add(list)` works too, but replaces the status, so the new messages aren't announced.

## Your own markup

```java
WebMarkupContainer releases = new WebMarkupContainer("releases");
releases.add(Sw.Behaviors.messageList());
WebMarkupContainer release = new WebMarkupContainer("release");
release.add(Sw.Behaviors.message());
release.add(new SwAvatar("avatar", "RB"));
releases.add(release);
add(releases);
```

```html
<ol wicket:id="releases">
  <li wicket:id="release">
    <div wicket:id="avatar" class="sw-message-avatar"></div>
    <div class="sw-message-body">
      <div class="sw-message-header">
        <span class="sw-message-author">Release bot</span>
        <time class="sw-message-time" datetime="2026-11-30T10:00Z">10:00</time>
      </div>
      <div class="sw-message-content">Version 4.2 is live for every workspace.</div>
    </div>
  </li>
</ol>
```

- `Sw.Behaviors.messageList().setPresentation(CHAT)` makes it a chat; `Sw.Behaviors.message().setMine(true)` and
  `setVariant(ERROR)` mark a message.
- `sw-message-sources` (with `sw-message-sources-label` and a `<ul class="sw-message-sources-list">` of links) and
  `sw-message-actions` go into the body after the content.
- `sw-message-error-label` is for screen readers only: start an error message's content with it.

<!-- styling-hooks: generated from Shadwick's CSS by StylingHooksTest -->
## Styling hooks

The classes and attributes your own CSS can select to restyle this component, in a [theme](../guides/theming.md#themes)
or your own stylesheet. Props are set by the component's options, states by the browser or Shadwick's scripts. The hooks
are API: a release renames or removes one only as a listed change.

| Part | Props | States |
|---|---|---|
| `sw-message` | `data-mine`, `data-variant` (`error`) |  |
| `sw-message-actions` |  |  |
| `sw-message-author` |  |  |
| `sw-message-avatar` |  |  |
| `sw-message-body` |  |  |
| `sw-message-content` |  |  |
| `sw-message-error-label` |  |  |
| `sw-message-header` |  |  |
| `sw-message-input` |  |  |
| `sw-message-input-actions` |  |  |
| `sw-message-list` | `data-presentation` (`chat`) |  |
| `sw-message-list-status` |  |  |
| `sw-message-pending` |  |  |
| `sw-message-sources` |  |  |
| `sw-message-sources-label` |  |  |
| `sw-message-sources-list` |  |  |
| `sw-message-time` |  |  |
<!-- /styling-hooks -->

## Coming from Wicket Oat

| Wicket Oat | Shadwick |
|---|---|
| `new OatMessageList<>(id, messages, author, text, time)` | `new SwMessageList<>(id, messages, author, text, time)` |
| `setAvatar(message -> url)` | `setAvatar(message -> url)` |
| `new OatMessageInput(id, (target, text) -> { save(text); target.add(list); })` | `new SwMessageInput(id, text -> save(text)).setUpdates(list)` |

The **Messages** showcase (`/messages`) shows a ticket's comments with a comment box, and a chat with a scripted
assistant that waits for its answers, cites sources, fails once on request and drafts a ticket.
