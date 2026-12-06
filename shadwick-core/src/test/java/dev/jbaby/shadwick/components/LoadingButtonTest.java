package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.behaviors.ToastBehavior;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Roadmap L4: buttons that render busy for work the server knows is running, and the app-wide toast duration. */
class LoadingButtonTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        if (tester.getLastResponse() != null) {
            assertThat(tester.getLastResponseAsString()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    /** A page whose export button is busy while {@link #running} is true. */
    public static class ExportPage extends WebPage implements IMarkupResourceStreamProvider {
        final Model<Boolean> running = Model.of(true);
        int exports;
        final SwButton export = new SwButton("export", "Export") {
            @Override public void onClick(AjaxRequestTarget target) { exports++; }
        };
        public ExportPage() {
            add(export.setLoading(running).setOutputMarkupId(true));
            add(new SwButton("finish", "Finish export") {
                @Override public void onClick(AjaxRequestTarget target) { running.setObject(false); target.add(export); }
            });
        }
        @Override public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><button wicket:id='export'></button><button wicket:id='finish'></button></body></html>");
        }
    }

    private static SwButton exportButton() {
        return new SwButton("export", "Export") {
            @Override
            public void onClick(AjaxRequestTarget target) {
            }
        };
    }

    /** A loading Ajax submit button and a loading plain submit input. */
    private static Form<Void> loadingForm() {
        Form<Void> form = new Form<>("form");
        form.add(SwSubmitButton.onSubmit("save", "Save", target -> { }).setLoading(true));
        form.add(SwSubmitButton.onSubmit("plain", "Save", target -> { }).setLoading(true));
        return form;
    }

    private void renderForm(Form<Void> form) {
        tester.startComponentInPage(form, Markup.of(
                "<form wicket:id='form'><button wicket:id='save'></button><input type='submit' wicket:id='plain'/></form>"));
    }

    private static String toastDuration() {
        return ToastBehavior.script("Saved", null, null);
    }

    @Test
    void givenWorkRunning_whenThePageRenders_thenTheButtonIsDisabledBusyAndStartsWithASpinner() {
        // given
        ExportPage page = new ExportPage();

        // when
        tester.startPage(page);

        // then
        TagTester export = tester.getTagByWicketId("export");
        assertThat(export.getAttribute("disabled")).isNotNull();
        assertThat(export.getAttribute("aria-busy")).isEqualTo("true");
        assertThat(export.getAttribute("data-sw-busy")).isEqualTo("true");
        assertThat(export.getValue()).isEqualTo("<span class=\"sw-busy-indicator\"><span class=\"sw-busy-spinner\""
                + " aria-hidden=\"true\"></span><span class=\"sw-busy-label\">Loading</span></span>Export");
    }

    @Test
    void givenWorkRunning_whenThePageRenders_thenTheButtonIsLoadingAndWicketRefusesItsAction() {
        // given
        ExportPage page = new ExportPage();

        // when
        tester.startPage(page);

        // then
        assertThat(page.export.isLoading()).isTrue();
        assertThat(page.export.canCallListener()).isFalse();
    }

    @Test
    void givenWorkRunning_whenItEndsAndThePageRefreshesTheButton_thenItIsEnabledWithoutSpinner() {
        // given
        tester.startPage(ExportPage.class);

        // when
        tester.clickLink("finish");

        // then
        TagTester export = tester.getTagByWicketId("export");
        assertThat(export.getAttribute("disabled")).isNull();
        assertThat(export.getAttribute("aria-busy")).isNull();
        assertThat(export.getValue()).isEqualTo("Export");
    }

    @Test
    void givenTheWorkEnded_whenTheButtonIsClicked_thenItsActionRuns() {
        // given
        tester.startPage(ExportPage.class);
        tester.clickLink("finish");

        // when
        tester.clickLink("export");

        // then
        assertThat(((ExportPage) tester.getLastRenderedPage()).exports).isEqualTo(1);
    }

    @Test
    void givenAGermanSession_whenALoadingLinkRenders_thenItHasNoAddressSaysItIsDisabledAndBusyInGerman() {
        // given
        tester.getSession().setLocale(Locale.GERMAN);

        // when
        tester.startComponentInPage(exportButton().setLoading(true), Markup.of("<a wicket:id='export'></a>"));

        // then
        TagTester export = tester.getTagByWicketId("export");
        assertThat(export.getAttribute("href")).isNull();
        assertThat(export.getAttribute("aria-disabled")).isEqualTo("true");
        assertThat(export.getAttribute("aria-busy")).isEqualTo("true");
        assertThat(export.getValue()).contains("<span class=\"sw-busy-label\">Wird geladen</span>");
    }

    @Test
    void givenALoadingSubmitButton_whenTheFormRenders_thenItIsDisabledBusyAndStartsWithASpinner() {
        // given
        Form<Void> form = loadingForm();

        // when
        renderForm(form);

        // then
        TagTester save = tester.getTagByWicketId("save");
        assertThat(save.getAttribute("disabled")).isNotNull();
        assertThat(save.getAttribute("aria-busy")).isEqualTo("true");
        assertThat(save.getValue()).startsWith("<span class=\"sw-busy-indicator\">").endsWith("Save");
    }

    @Test
    void givenALoadingSubmitInput_whenTheFormRenders_thenItIsDisabledAndBusyWithoutASpinner() {
        // given
        Form<Void> form = loadingForm();

        // when
        renderForm(form);

        // then
        TagTester plain = tester.getTagByWicketId("plain");
        assertThat(plain.getAttribute("disabled")).isNotNull();
        assertThat(plain.getAttribute("aria-busy")).isEqualTo("true");
        assertThat(tester.getLastResponseAsString()).containsOnlyOnce("sw-busy-indicator");
    }

    @Test
    void givenANullLoadingModel_whenTheButtonRenders_thenItsMarkupIsUnchanged() {
        // given
        SwButton button = exportButton().setLoading(Model.of((Boolean) null));

        // when
        tester.startComponentInPage(button, Markup.of("<button wicket:id='export'></button>"));

        // then
        TagTester export = tester.getTagByWicketId("export");
        assertThat(export.getAttribute("disabled")).isNull();
        assertThat(export.getAttribute("aria-busy")).isNull();
        assertThat(export.getAttribute("data-sw-busy")).isNull();
        assertThat(export.getValue()).isEqualTo("Export");
    }

    @Test
    void givenAPageWithALoadingButton_whenItIsSerializedAndRestored_thenTheButtonIsStillLoading() {
        // given
        tester.startPage(ExportPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();

        // when
        ExportPage restored = (ExportPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage()));

        // then
        assertThat(restored.export.isLoading()).isTrue();
    }

    @Test
    void whenShadwickIsInstalled_thenToastsLastFiveSeconds() {
        // when
        var settings = Shadwick.install(tester.getApplication());

        // then
        assertThat(settings.getToastDuration()).isEqualTo(Duration.ofSeconds(5));
        assertThat(toastDuration()).contains("\"duration\":5000");
    }

    @Test
    void givenAnApplicationToastDuration_whenAToastWithoutItsOwnIsMade_thenItUsesTheApplicationsDuration() {
        // given
        Shadwick.install(tester.getApplication()).setToastDuration(Duration.ofSeconds(8));

        // when
        String script = toastDuration();

        // then
        assertThat(script).contains("\"duration\":8000");
    }

    @Test
    void givenAnApplicationToastDuration_whenAToastWithItsOwnIsMade_thenItUsesItsOwn() {
        // given
        Shadwick.install(tester.getApplication()).setToastDuration(Duration.ofSeconds(8));

        // when
        String script = ToastBehavior.script("Saved", null, null, Duration.ofSeconds(2));

        // then
        assertThat(script).contains("\"duration\":2000");
    }

    @Test
    void givenAZeroApplicationToastDuration_whenAToastIsMade_thenItStaysUntilClosed() {
        // given
        Shadwick.install(tester.getApplication()).setToastDuration(Duration.ZERO);

        // when
        String script = toastDuration();

        // then
        assertThat(script).contains("\"duration\":0");
    }

    @Test
    void givenTheSettings_whenANegativeTooShortTooLongOrNullToastDurationIsSet_thenItIsRefusedAndTheDefaultStays() {
        // given
        var settings = Shadwick.install(tester.getApplication());

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> settings.setToastDuration(Duration.ofSeconds(-1)));
        assertThatIllegalArgumentException().isThrownBy(() -> settings.setToastDuration(Duration.ofNanos(1)));
        assertThatIllegalArgumentException().isThrownBy(() -> settings.setToastDuration(Duration.ofDays(30)));
        assertThatNullPointerException().isThrownBy(() -> settings.setToastDuration(null));
        assertThat(settings.getToastDuration()).isEqualTo(Duration.ofSeconds(5));
    }
}
