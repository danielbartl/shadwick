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

import static org.assertj.core.api.Assertions.*;

/** Roadmap L4: buttons that render busy for work the server knows is running, and the app-wide toast duration. */
class LoadingButtonTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() { tester = new WicketTester(); }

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

    @Test
    void aLoadingButtonIsDisabledBusyAndStartsWithASpinner() {
        tester.startPage(ExportPage.class);
        TagTester export = tester.getTagByWicketId("export");
        assertThat(export.getAttribute("disabled")).isNotNull();
        assertThat(export.getAttribute("aria-busy")).isEqualTo("true");
        assertThat(export.getAttribute("data-sw-busy")).isEqualTo("true");
        assertThat(export.getValue()).isEqualTo("<span class=\"sw-busy-indicator\"><span class=\"sw-busy-spinner\""
                + " aria-hidden=\"true\"></span><span class=\"sw-busy-label\">Loading</span></span>Export");
    }

    @Test
    void whileLoadingWicketRefusesTheActionAndAfterwardsItRunsAgain() {
        ExportPage page = tester.startPage(ExportPage.class);
        assertThat(page.export.isLoading()).isTrue();
        assertThat(page.export.canCallListener()).isFalse();

        // The work ends: the page refreshes the button over Ajax
        tester.clickLink("finish");
        page = (ExportPage) tester.getLastRenderedPage();
        TagTester export = tester.getTagByWicketId("export");
        assertThat(export.getAttribute("disabled")).isNull();
        assertThat(export.getAttribute("aria-busy")).isNull();
        assertThat(export.getValue()).isEqualTo("Export");
        tester.clickLink("export");
        assertThat(page.exports).isEqualTo(1);
    }

    @Test
    void aDisabledLinkSaysSoAndTheTextIsLocalized() {
        tester.getSession().setLocale(Locale.GERMAN);
        tester.startComponentInPage(new SwButton("export", "Export") {
            @Override public void onClick(AjaxRequestTarget target) { }
        }.setLoading(true), Markup.of("<a wicket:id='export'></a>"));
        TagTester export = tester.getTagByWicketId("export");
        assertThat(export.getAttribute("href")).isNull();
        assertThat(export.getAttribute("aria-disabled")).isEqualTo("true");
        assertThat(export.getAttribute("aria-busy")).isEqualTo("true");
        assertThat(export.getValue()).contains("<span class=\"sw-busy-label\">Wird geladen</span>");
    }

    @Test
    void aSubmitButtonCanLoadToo() {
        Form<Void> form = new Form<>("form");
        form.add(SwSubmitButton.onSubmit("save", "Save", target -> { }).setLoading(true));
        form.add(SwSubmitButton.onSubmit("plain", "Save", target -> { }).setLoading(true));
        tester.startComponentInPage(form, Markup.of(
                "<form wicket:id='form'><button wicket:id='save'></button><input type='submit' wicket:id='plain'/></form>"));
        TagTester save = tester.getTagByWicketId("save");
        assertThat(save.getAttribute("disabled")).isNotNull();
        assertThat(save.getAttribute("aria-busy")).isEqualTo("true");
        assertThat(save.getValue()).startsWith("<span class=\"sw-busy-indicator\">").endsWith("Save");
        // No spinner can go inside an input; it is still busy and disabled
        TagTester plain = tester.getTagByWicketId("plain");
        assertThat(plain.getAttribute("disabled")).isNotNull();
        assertThat(plain.getAttribute("aria-busy")).isEqualTo("true");
        assertThat(tester.getLastResponseAsString()).containsOnlyOnce("sw-busy-indicator");
    }

    @Test
    void withoutLoadingTheMarkupIsUnchanged() {
        tester.startComponentInPage(new SwButton("export", "Export") {
            @Override public void onClick(AjaxRequestTarget target) { }
        }.setLoading(Model.of((Boolean) null)), Markup.of("<button wicket:id='export'></button>"));
        TagTester export = tester.getTagByWicketId("export");
        assertThat(export.getAttribute("disabled")).isNull();
        assertThat(export.getAttribute("aria-busy")).isNull();
        assertThat(export.getAttribute("data-sw-busy")).isNull();
        assertThat(export.getValue()).isEqualTo("Export");
    }

    @Test
    void aPageWithALoadingButtonSurvivesSerialization() {
        tester.startPage(ExportPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        ExportPage restored = (ExportPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage()));
        assertThat(restored.export.isLoading()).isTrue();
    }

    @Test
    void toastsWithoutTheirOwnDurationUseTheApplicationsDefault() {
        assertThat(Shadwick.install(tester.getApplication()).getToastDuration()).isEqualTo(Duration.ofSeconds(5));
        assertThat(ToastBehavior.script("Saved", null, null)).contains("\"duration\":5000");

        Shadwick.install(tester.getApplication()).setToastDuration(Duration.ofSeconds(8));
        assertThat(ToastBehavior.script("Saved", null, null)).contains("\"duration\":8000");
        assertThat(ToastBehavior.script("Saved", null, null, Duration.ofSeconds(2))).contains("\"duration\":2000");

        Shadwick.install(tester.getApplication()).setToastDuration(Duration.ZERO);
        assertThat(ToastBehavior.script("Saved", null, null)).contains("\"duration\":0");
    }

    @Test
    void theApplicationsToastDurationFollowsTheToastRules() {
        var settings = Shadwick.install(tester.getApplication());
        assertThatIllegalArgumentException().isThrownBy(() -> settings.setToastDuration(Duration.ofSeconds(-1)));
        assertThatIllegalArgumentException().isThrownBy(() -> settings.setToastDuration(Duration.ofNanos(1)));
        assertThatIllegalArgumentException().isThrownBy(() -> settings.setToastDuration(Duration.ofDays(30)));
        assertThatNullPointerException().isThrownBy(() -> settings.setToastDuration(null));
        assertThat(settings.getToastDuration()).isEqualTo(Duration.ofSeconds(5));
    }
}
