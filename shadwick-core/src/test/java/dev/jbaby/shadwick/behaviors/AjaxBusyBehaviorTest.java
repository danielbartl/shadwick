package dev.jbaby.shadwick.behaviors;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.components.SwButton;
import dev.jbaby.shadwick.components.SwDialog;
import dev.jbaby.shadwick.components.SwSubmitButton;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxEventBehavior;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class AjaxBusyBehaviorTest {
    WicketTester tester;

    // Every test runs in an application that installs Shadwick twice, which must be harmless
    @BeforeEach
    void setUp() {
        tester = new WicketTester(new MockApplication() {
            @Override
            protected void init() {
                super.init();
                Shadwick.install(this);
                Shadwick.install(this);
            }
        });
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    /** A busy and an ordinary button, a busy submit button in a form and a busy dialog. */
    public static class BusyPage extends WebPage implements IMarkupResourceStreamProvider {
        int clicks;

        public BusyPage() {
            add(SwButton.onClick("busy", "Save", target -> clicks++).setBusyIndicator(true));
            add(SwButton.onClick("ordinary", "Ordinary", target -> clicks++));
            Form<Void> form = new Form<>("form");
            form.add(SwSubmitButton.onSubmit("save", "Save", target -> clicks++).setBusyIndicator(true));
            add(form);
            add(new SwDialog("dialog", "Confirm").setTrigger("Open").setBusyIndicator(true));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><head></head><body><button wicket:id='busy'></button>"
                    + "<button wicket:id='ordinary'></button><form wicket:id='form'><button wicket:id='save'></button></form>"
                    + "<div wicket:id='dialog'></div></body></html>");
        }
    }

    /** One button. */
    public static class ButtonPage extends WebPage implements IMarkupResourceStreamProvider {
        public ButtonPage(SwButton button) {
            add(button);
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><button wicket:id='button'></button></body></html>");
        }
    }

    /** A form holding one submit button. */
    public static class SubmitPage extends WebPage implements IMarkupResourceStreamProvider {
        public SubmitPage(SwSubmitButton button) {
            Form<Void> form = new Form<>("form");
            form.add(button);
            add(form);
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><form wicket:id='form'><button wicket:id='save'></button></form></body></html>");
        }
    }

    /** A dialog. */
    public static class DialogPage extends WebPage implements IMarkupResourceStreamProvider {
        public DialogPage(SwDialog dialog) {
            add(dialog);
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='dialog'></div></body></html>");
        }
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private void render(SwButton button) {
        tester.startPage(new ButtonPage(button));
    }

    @Test
    void whenTheApplicationHasStarted_thenOneOfItsAjaxListenersAddsTheBusyLifecycle() {
        // when
        var listeners = tester.getApplication().getAjaxRequestTargetListeners();

        // then
        assertThat(listeners).filteredOn(AjaxBusyBehavior.Listener.class::isInstance).hasSize(1);
    }

    @Test
    void givenACroatianSession_whenAPageWithABusyButtonRenders_thenItHasTheBusyLifecycleAndATranslatedLabel() {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag("hr"));

        // when
        tester.startPage(BusyPage.class);

        // then
        assertThat(html()).contains("busy.js", "Shadwick.busy.start(attrs)", "Shadwick.busy.done(attrs)",
                "return !attrs.swBusyRejected", "data-sw-busy-label=\"Učitavanje\"");
    }

    @Test
    void whenAPageRenders_thenAButtonWithoutTheIndicatorHasNoBusyLabel() {
        // when
        tester.startPage(BusyPage.class);

        // then
        assertThat(tester.getTagByWicketId("ordinary").getAttribute("data-sw-busy-label")).isNull();
    }

    @Test
    void givenABusyButton_whenItIsClicked_thenItsActionRuns() {
        // given
        BusyPage page = tester.startPage(BusyPage.class);

        // when
        tester.clickLink("busy");

        // then
        assertThat(page.clicks).isEqualTo(1);
    }

    @Test
    void givenTheIndicatorSetTwice_whenAButtonRenders_thenItHasTheBusyLifecycleOnce() {
        // given
        SwButton button = SwButton.onClick("button", "Save", target -> {}).setBusyIndicator(true).setBusyIndicator(true);

        // when
        render(button);

        // then
        assertThat(html()).containsOnlyOnce("Shadwick.busy.start(attrs)").containsOnlyOnce("data-sw-busy-label");
    }

    @Test
    void givenTheIndicatorTurnedOff_whenAButtonRenders_thenItHasNoBusyLifecycle() {
        // given
        SwButton button = SwButton.onClick("button", "Save", target -> {}).setBusyIndicator(true).setBusyIndicator(false);

        // when
        render(button);

        // then
        assertThat(html()).doesNotContain("Shadwick.busy.start(attrs)", "data-sw-busy-label");
    }

    @Test
    void givenTheIndicatorSetTwice_whenASubmitButtonRenders_thenItHasTheBusyLifecycleOnce() {
        // given
        SwSubmitButton button = SwSubmitButton.onSubmit("save", "Save", target -> {}).setBusyIndicator(true).setBusyIndicator(true);

        // when
        tester.startPage(new SubmitPage(button));

        // then
        assertThat(html()).containsOnlyOnce("Shadwick.busy.start(attrs)").containsOnlyOnce("data-sw-busy-label");
    }

    @Test
    void givenTheIndicatorTurnedOff_whenASubmitButtonRenders_thenItHasNoBusyLifecycle() {
        // given
        SwSubmitButton button = SwSubmitButton.onSubmit("save", "Save", target -> {}).setBusyIndicator(true).setBusyIndicator(false);

        // when
        tester.startPage(new SubmitPage(button));

        // then
        assertThat(html()).doesNotContain("Shadwick.busy.start(attrs)", "data-sw-busy-label");
    }

    @Test
    void givenASubmitButtonAsItIs_whenItRenders_thenItIgnoresRepeatedClicksAndShowsNothing() {
        // given
        SwSubmitButton button = SwSubmitButton.onSubmit("save", "Save", target -> {});

        // when
        tester.startPage(new SubmitPage(button));

        // then
        assertThat(html()).contains("busy.js", "return !attrs.swBusyRejected", "Shadwick.busy.before(attrs)", "Shadwick.busy.complete(attrs, jqXHR)")
                .containsOnlyOnce("Shadwick.busy.start(attrs, true)")
                .doesNotContain("data-sw-busy-label");
    }

    @Test
    void givenRepeatedClicksAreMeant_whenASubmitButtonRenders_thenItCountsThemAll() {
        // given
        SwSubmitButton button = SwSubmitButton.onSubmit("save", "Add a row", target -> {}).setIgnoreRepeatedClicks(false);

        // when
        tester.startPage(new SubmitPage(button));

        // then
        assertThat(html()).doesNotContain("Shadwick.busy.start", "busy.js");
    }

    @Test
    void givenIgnoringSetTwice_whenASubmitButtonRenders_thenItIgnoresRepeatedClicksOnce() {
        // given
        SwSubmitButton button = SwSubmitButton.onSubmit("save", "Save", target -> {})
                .setIgnoreRepeatedClicks(false).setIgnoreRepeatedClicks(true).setIgnoreRepeatedClicks(true);

        // when
        tester.startPage(new SubmitPage(button));

        // then
        assertThat(html()).containsOnlyOnce("Shadwick.busy.start(attrs, true)");
    }

    @Test
    void givenAnotherAjaxEventOnASubmitButton_whenItRenders_thenOnlyTheSubmitIgnoresRepeatedClicks() {
        // given
        SwSubmitButton button = SwSubmitButton.onSubmit("save", "Save", target -> {});
        button.add(AjaxEventBehavior.onEvent("mouseenter", target -> {}));

        // when
        tester.startPage(new SubmitPage(button));

        // then
        assertThat(html()).contains("mouseenter").containsOnlyOnce("Shadwick.busy.start(attrs, true)");
    }

    @Test
    void givenAPageWithADialog_whenItRenders_thenItsConfirmButtonIgnoresRepeatedClicks() {
        // given
        SwDialog dialog = new SwDialog("dialog", "Confirm");

        // when
        tester.startPage(new DialogPage(dialog));

        // then
        assertThat(html()).containsOnlyOnce("Shadwick.busy.start(attrs, true)");
    }
}
