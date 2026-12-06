package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.Shadwick;
import dev.jbaby.shadwick.components.SwSubmitButton;
import dev.jbaby.shadwick.components.form.SwTextField;
import org.apache.wicket.Component;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.Page;
import org.apache.wicket.core.request.mapper.CryptoMapper;
import org.apache.wicket.core.util.crypt.ApplicationKeyCryptFactory;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Button;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.protocol.http.WebApplication;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.settings.RequestCycleSettings;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.apache.wicket.validation.validator.PatternValidator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** Shadwick forms under Wicket 11's authenticated URL mapping and page serialization. */
class Wicket11IntegrationTest {
    private static final Pattern RECEIPT = Pattern.compile("<p id=\"receipt[0-9a-f]*\">([^<]*)</p>");

    private WicketTester tester;

    @BeforeEach
    void start() {
        tester = new WicketTester(new MigratedApplication());
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private String receipt() {
        Matcher receipt = RECEIPT.matcher(html());
        assertThat(receipt.find()).as("the receipt in the response").isTrue();
        return receipt.group(1);
    }

    private String encryptedUrl() {
        return tester.getRequestCycle().urlFor(MigratedPage.class, new PageParameters().add("reference", "référence-2026"))
                .toString();
    }

    private FormTester code(String code) {
        FormTester form = tester.newFormTester("form");
        form.setValue("code:input", code);
        return form;
    }

    /** The page after a round trip through the application's serializer, rendered again. */
    private void startRestoredPage() {
        tester.startPage(MigratedPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((WebPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));
    }

    @Test
    void whenAUrlWithParametersIsMade_thenThePageAndItsParametersAreEncrypted() {
        // when
        String url = encryptedUrl();

        // then
        assertThat(url).doesNotContain("MigratedPage", "reference=", "r%C3%A9f");
    }

    @Test
    void givenAnEncryptedUrl_whenItIsRequested_thenThePageReadsItsParameter() {
        // given
        String url = encryptedUrl();

        // when
        tester.executeUrl(url);

        // then
        assertThat(html()).contains("<p id=\"reference", ">référence-2026</p>");
    }

    @Test
    void givenAnEncryptedUrl_whenItIsRequested_thenTheContentSecurityPolicyIsStrictWithANonce() {
        // given
        String url = encryptedUrl();

        // when
        tester.executeUrl(url);

        // then
        assertThat(tester.getLastResponse().getHeader("Content-Security-Policy"))
                .contains("'strict-dynamic'", "'nonce-").doesNotContain("'unsafe-inline'", "'unsafe-eval'");
    }

    @Test
    void givenAnEncryptedUrl_whenItIsRequested_thenTheRequiredPatternedInputLeavesValidationToTheServer() {
        // given
        String url = encryptedUrl();

        // when
        tester.executeUrl(url);

        // then
        TagTester input = TagTester.createTagByAttribute(html(), "name", "code:input");
        assertThat(input.getAttribute("required")).isNull();
        assertThat(input.getAttribute("pattern")).isNull();
    }

    @Test
    void givenAnEncryptedPageAndACodeNotMatchingThePattern_whenItIsSubmittedNatively_thenItIsInvalidAndNothingIsSaved() {
        // given
        tester.executeUrl(encryptedUrl());
        FormTester form = code("invalid");

        // when
        form.submit("nativeSave");

        // then
        assertThat(html()).contains("aria-invalid=\"true\"");
        assertThat(receipt()).isEqualTo("Nothing saved.");
    }

    @Test
    void givenAnEncryptedPageAndAValidCode_whenItIsSubmittedNatively_thenItIsSaved() {
        // given
        tester.executeUrl(encryptedUrl());
        FormTester form = code("VALID");

        // when
        form.submit("nativeSave");

        // then
        tester.assertNoErrorMessage();
        assertThat(receipt()).isEqualTo("Saved VALID.");
    }

    @Test
    void givenARestoredPage_whenItIsSavedWithAjaxWithoutACode_thenTheFieldShowsItIsRequiredInPlace() {
        // given
        startRestoredPage();

        // when
        tester.executeAjaxEvent("form:ajaxSave", "click");

        // then
        assertThat(html()).contains("Shadwick.fieldFeedback", "is required");
    }

    @Test
    void givenARestoredPageAndAValidCode_whenItIsSavedWithAjax_thenTheResponseUpdatesTheReceipt() {
        // given
        startRestoredPage();
        code("VALID");

        // when
        tester.executeAjaxEvent("form:ajaxSave", "click");

        // then
        tester.assertNoErrorMessage();
        assertThat(receipt()).isEqualTo("Saved VALID.");
    }

    public static class MigratedApplication extends WebApplication {
        @Override
        public Class<? extends Page> getHomePage() {
            return LandingPage.class;
        }

        @Override
        protected void init() {
            super.init();
            Shadwick.install(this);
            getMarkupSettings().setStripWicketTags(true);
            getRequestCycleSettings().setRenderStrategy(RequestCycleSettings.RenderStrategy.ONE_PASS_RENDER);
            getSecuritySettings().setCryptFactory(new ApplicationKeyCryptFactory(new SecureRandom()));
            setRootRequestMapper(new CryptoMapper(getRootRequestMapper(), this));
        }
    }

    public static class LandingPage extends WebPage {
    }

    /** A reference from the address and a form with a required, patterned code. */
    public static class MigratedPage extends WebPage implements IMarkupResourceStreamProvider {
        private final IModel<String> code = Model.of("");
        private final IModel<String> receipt = Model.of("Nothing saved.");

        public MigratedPage(PageParameters parameters) {
            super(parameters);
        }

        @Override
        protected void onInitialize() {
            super.onInitialize();
            add(new Label("reference", getPageParameters().get("reference").toString("")).setOutputMarkupId(true));
            var status = new Label("receipt", receipt).setOutputMarkupId(true);
            add(status, profileForm(status));
        }

        private Form<Void> profileForm(Component status) {
            var form = new Form<Void>("form") {
                @Override
                protected void onSubmit() {
                    receipt.setObject("Saved " + code.getObject() + ".");
                }
            };
            form.add(new SwTextField<>("code", "Reference", code).setRequired(true).addValidator(new PatternValidator("[A-Z]+")));
            form.add(new Button("nativeSave"));
            form.add(SwSubmitButton.onSubmit("ajaxSave", "Save", target -> target.add(status)));
            return form;
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><p wicket:id='reference'></p><p wicket:id='receipt'></p>"
                    + "<form wicket:id='form'><div wicket:id='code'></div><button wicket:id='nativeSave'>Save</button>"
                    + "<button wicket:id='ajaxSave'>Save with Ajax</button></form></body></html>");
        }
    }
}
