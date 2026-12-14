package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.components.MessageSource;

import java.io.Serializable;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A scripted assistant for the messages example: it answers in the background after a short wait, as a real one
 * would, without any AI service. "ticket" drafts a ticket, "fail" fails once, anything else gets an answer with
 * sources. Conversations live in memory, at most a few hundred, by an id each page keeps.
 */
final class FakeAssistant {
    static final String NAME = "Assistant";
    static final String YOU = "You";
    static final long DELAY_MILLIS = 1200;

    record Turn(long id, String author, String text, Instant at, boolean mine, boolean failed, boolean ticketDraft,
                String question, List<MessageSource> sources) implements Serializable {}

    private static final Map<String, Conversation> CONVERSATIONS = new LinkedHashMap<>(16, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Conversation> eldest) { return size() > 500; }
    };

    private FakeAssistant() {
    }

    static Conversation conversation(String id) {
        synchronized (CONVERSATIONS) {
            return CONVERSATIONS.computeIfAbsent(id, key -> new Conversation());
        }
    }

    static final class Conversation {
        private final List<Turn> turns = new CopyOnWriteArrayList<>();
        private final AtomicBoolean answering = new AtomicBoolean();
        private final AtomicLong ids = new AtomicLong();

        Conversation() {
            turns.add(new Turn(ids.incrementAndGet(), NAME, "Hi! Ask me how to do something in the help desk.\n"
                    + "Mention a ticket and I draft one; say “fail” to see a failed answer.",
                    Instant.parse("2026-11-30T09:00:00Z"), false, false, false, null, List.of()));
        }

        List<Turn> turns() { return List.copyOf(turns); }

        boolean answering() { return answering.get(); }

        void ask(String question) {
            turns.add(new Turn(ids.incrementAndGet(), YOU, question, Instant.now(), true, false, false, null, List.of()));
            answer(question, question.toLowerCase().contains("fail"));
        }

        /** Answers a failed turn's question again, and this time it works. */
        void retry(long failedTurn) {
            turns.stream().filter(turn -> turn.id() == failedTurn && turn.failed()).findFirst().ifPresent(turn -> {
                turns.remove(turn);
                answer(turn.question(), false);
            });
        }

        void note(String text) {
            turns.add(new Turn(ids.incrementAndGet(), NAME, text, Instant.now(), false, false, false, null, List.of()));
        }

        private void answer(String question, boolean fail) {
            if (!answering.compareAndSet(false, true)) return;
            CompletableFuture.runAsync(() -> {
                turns.add(reply(question, fail));
                answering.set(false);
            }, CompletableFuture.delayedExecutor(DELAY_MILLIS, TimeUnit.MILLISECONDS));
        }

        private Turn reply(String question, boolean fail) {
            long id = ids.incrementAndGet();
            Instant now = Instant.now();
            if (fail) {
                return new Turn(id, NAME, "I couldn’t reach the knowledge base. Try again in a moment.", now,
                        false, true, false, question, List.of());
            }
            if (question.toLowerCase().contains("ticket")) {
                return new Turn(id, NAME, "I can open a ticket for this. Check the draft and create it when it looks right.",
                        now, false, false, true, question, List.of());
            }
            return new Turn(id, NAME, "Open the customer’s profile and choose Send reset link.\n"
                    + "The link works for 24 hours; after that, send a new one.", now, false, false, false, question,
                    List.of(MessageSource.of("Resetting passwords", "/items"),
                            MessageSource.of("Customer profiles", "/record-display"),
                            MessageSource.of("Support handbook, section 4.2")));
        }
    }
}
