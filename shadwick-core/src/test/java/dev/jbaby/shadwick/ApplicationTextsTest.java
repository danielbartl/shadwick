package dev.jbaby.shadwick;

import dev.jbaby.shadwick.components.SwDialog;
import dev.jbaby.shadwick.components.SwLoginForm;
import dev.jbaby.shadwick.pages.SwNotFoundPage;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.Page;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.StringResourceModel;
import org.apache.wicket.protocol.http.WebApplication;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.example.shadwick.ShadedDialogPage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.ProtectionDomain;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/** Shadwick's texts worded by the application: its own bundle, a page's bundle and the order of other keys. */
class ApplicationTextsTest {

    private WicketTester tester;

    @AfterEach
    void tearDown() {
        if (tester == null) return;
        if (tester.getLastResponse() != null) {
            assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
        }
        tester.destroy();
    }

    private void start(WebApplication application) {
        tester = new WicketTester(application);
        tester.getSession().setLocale(Locale.US);
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private String heading() {
        return TagTester.createTagByName(html(), "h1").getValue();
    }

    @Test
    void givenAnOverrideInTheApplicationsProperties_whenAnErrorPageRenders_thenItShowsTheApplicationsWording() {
        // given
        start(new TextsApp());

        // when
        tester.startPage(SwNotFoundPage.class);

        // then
        assertThat(heading()).isEqualTo("Nothing here");
    }

    @Test
    void givenAnOverrideInTheApplicationsProperties_whenSigningInFails_thenTheFormShowsTheApplicationsWording() {
        // given
        start(new TextsApp());
        tester.startPage(SignInPage.class);
        FormTester form = tester.newFormTester("login:form");
        form.setValue("username:input", "ada");
        form.setValue("password:input", "wrong");

        // when
        tester.executeAjaxEvent("login:form:signIn", "click");

        // then
        assertThat(tester.getTagByWicketId("failed").getValue()).contains("Invalid email or password.");
    }

    @Test
    void givenAnOverrideInTheApplicationsProperties_whenAGermanPageRenders_thenTheBaseFileWordingAppliesInEveryLanguage() {
        // given
        start(new TextsApp());
        tester.getSession().setLocale(Locale.GERMAN);

        // when
        tester.startPage(SwNotFoundPage.class);

        // then
        assertThat(heading()).isEqualTo("Nothing here");
    }

    @Test
    void givenAPageAndTheApplicationBothWordAText_whenThePageRenders_thenThePagesWordingWins() {
        // given
        start(new TextsApp());

        // when
        tester.startPage(DialogPage.class);

        // then
        assertThat(tester.getTagByWicketId("cancelLabel").getValue()).isEqualTo("Discard (page)");
    }

    @Test
    void givenAnApplicationShadedIntoShadwicksJar_whenAPageAndTheApplicationBothWordAText_thenThePagesWordingWins()
            throws ReflectiveOperationException, IOException {
        // given
        start(new TextsApp());
        Class<? extends Page> page = fromShadwicksJar(ShadedDialogPage.class);

        // when
        tester.startPage(page.getDeclaredConstructor().newInstance());

        // then
        assertThat(tester.getTagByWicketId("cancelLabel").getValue()).isEqualTo("Discard (page)");
    }

    @Test
    void givenAKeyThatIsNotShadwicks_whenItsPackageAndTheApplicationBothDefineIt_thenThePackageWinsAsInWicket() {
        // given
        start(new TextsApp());

        // when
        tester.startPage(GreetingPage.class);

        // then
        assertThat(tester.getTagByWicketId("greeting").getValue()).isEqualTo("From the package");
    }

    @Test
    void givenTextsSetToAnotherClass_whenAnErrorPageRenders_thenItShowsThatClasssWording() {
        // given
        start(new TextsApp(OtherTexts.class));

        // when
        tester.startPage(SwNotFoundPage.class);

        // then
        assertThat(heading()).isEqualTo("Lost");
    }

    @Test
    void givenTextsTurnedOff_whenAnErrorPageRenders_thenItShowsShadwicksWording() {
        // given
        start(new TextsApp(null));

        // when
        tester.startPage(SwNotFoundPage.class);

        // then
        assertThat(heading()).isEqualTo("Page not found");
    }

    @Test
    void givenShadwicksEnglishProperties_whenTheirKeysAreChecked_thenTheApplicationCanWordEveryOneButWicketsOwn() throws IOException {
        // given
        List<String> keys = englishKeys();

        // when
        List<String> unanswered = keys.stream()
                .filter(key -> !key.startsWith("IConverter.") && !ApplicationTexts.isShadwicksKey(key)).toList();

        // then
        assertThat(unanswered).isEmpty();
    }

    /** Every key of the library's English properties next to its classes, except the generated icons. */
    private static List<String> englishKeys() throws IOException {
        try (var files = Files.walk(Path.of("src/main/resources/dev/jbaby/shadwick"))) {
            return files.filter(p -> p.getFileName().toString().matches("[A-Za-z][A-Za-z0-9]*\\.properties"))
                    .filter(p -> !p.getParent().endsWith("icons"))
                    .flatMap(p -> load(p).stringPropertyNames().stream()).sorted().toList();
        }
    }

    private static Properties load(Path file) {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.ISO_8859_1)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return properties;
    }

    /** The class loaded again from its bytes, with the code source of Shadwick's own classes, as in a shaded jar. */
    @SuppressWarnings("unchecked")
    private static <T> Class<? extends T> fromShadwicksJar(Class<T> type) throws ReflectiveOperationException, IOException {
        String resource = type.getName().replace('.', '/') + ".class";
        byte[] bytes;
        try (InputStream in = Objects.requireNonNull(type.getClassLoader().getResourceAsStream(resource))) {
            bytes = in.readAllBytes();
        }
        ProtectionDomain domain = new ProtectionDomain(Shadwick.class.getProtectionDomain().getCodeSource(), null);
        ClassLoader loader = new ClassLoader(type.getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (!name.equals(type.getName())) return super.loadClass(name, resolve);
                synchronized (getClassLoadingLock(name)) {
                    Class<?> loaded = findLoadedClass(name);
                    return loaded != null ? loaded : defineClass(name, bytes, 0, bytes.length, domain);
                }
            }
        };
        return (Class<? extends T>) loader.loadClass(type.getName());
    }

    /** An application whose properties word some of Shadwick's texts. */
    public static class TextsApp extends WebApplication {
        private final boolean ownTexts;
        private final Class<?> texts;

        public TextsApp() {
            this.ownTexts = false;
            this.texts = null;
        }

        public TextsApp(Class<?> texts) {
            this.ownTexts = true;
            this.texts = texts;
        }

        @Override
        public Class<DialogPage> getHomePage() {
            return DialogPage.class;
        }

        @Override
        protected void init() {
            super.init();
            ShadwickSettings settings = Shadwick.install(this);
            if (ownTexts) settings.setTexts(texts);
        }
    }

    /** Another bundle of Shadwick's texts, for {@code setTexts}. */
    public static final class OtherTexts {
        private OtherTexts() {}
    }

    /** A sign-in page that refuses everyone. */
    public static class SignInPage extends WebPage implements IMarkupResourceStreamProvider {
        public SignInPage() {
            add(SwLoginForm.signIn("login", (username, password) -> false));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><div wicket:id='login'></div></body></html>");
        }
    }

    /** A page whose own properties word the dialog's cancel button. */
    public static class DialogPage extends WebPage implements IMarkupResourceStreamProvider {
        public DialogPage() {
            add(new SwDialog("dialog", "Edit"));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><div wicket:id='dialog'></div></body></html>");
        }
    }

    /** A page showing an application key that its package's properties define too. */
    public static class GreetingPage extends WebPage implements IMarkupResourceStreamProvider {
        public GreetingPage() {
            add(new Label("greeting", new StringResourceModel("ApplicationTextsTest.greeting", this)));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><p wicket:id='greeting'></p></body></html>");
        }
    }
}
