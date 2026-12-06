package dev.jbaby.shadwick;

import dev.jbaby.shadwick.behaviors.*;
import dev.jbaby.shadwick.components.SwDialog;
import dev.jbaby.shadwick.components.form.SwCombobox;
import dev.jbaby.shadwick.components.form.SwDateField;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.Model;
import org.apache.wicket.protocol.http.WebApplication;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** The actual Wicket lookup path, including UTF-8, fallback, overrides and Ajax rendering. */
class TranslationsTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final List<String> LANGUAGES = List.of("de", "es", "fr", "it", "ja", "nl", "pt", "hr");

    private WicketTester tester;

    @BeforeEach
    void setup() {
        tester = new WicketTester();
    }

    @AfterEach
    void cleanup() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private String dialogLabel(String part) {
        return tester.getTagByWicketId(part + "Label").getValue();
    }

    private String placeholder() {
        return TagTester.createTagsByAttribute(html(), "data-placeholder", "true", false).get(0).getValue();
    }

    private void submitDate(String value) {
        var form = tester.newFormTester("form");
        form.setValue("day:input", value);
        form.submit();
    }

    /** The library's English bundles: every .properties file next to a class, except the generated icons. */
    private static List<Path> englishBundles() throws IOException {
        try (var files = Files.walk(RESOURCES.resolve("dev/jbaby/shadwick"))) {
            return files.filter(p -> p.getFileName().toString().matches("[A-Za-z][A-Za-z0-9]*\\.properties"))
                    .filter(p -> !p.getParent().endsWith("icons")).sorted().toList();
        }
    }

    /** Every English bundle with every translated language. */
    static Stream<Arguments> translations() throws IOException {
        return englishBundles().stream().flatMap(base -> LANGUAGES.stream()
                .map(language -> Arguments.of(RESOURCES.relativize(base).toString(), language)));
    }

    private static Path translation(String base, String language) {
        return RESOURCES.resolve(base.replace(".properties", "_" + language + ".utf8.properties"));
    }

    @ParameterizedTest
    @CsvSource({"de,Abbrechen,Bestätigen", "es,Cancelar,Confirmar", "fr,Annuler,Confirmer",
            "it,Annulla,Conferma", "ja,キャンセル,確認", "nl,Annuleren,Bevestigen", "pt,Cancelar,Confirmar", "hr,Odustani,Potvrdi"})
    void givenASessionInALanguage_whenADialogRenders_thenItsButtonsAreInThatLanguage(String language, String cancel, String confirm) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(language));

        // when
        tester.startComponentInPage(new SwDialog("dialog", "Edit"));

        // then
        assertThat(dialogLabel("cancel")).isEqualTo(cancel);
        assertThat(dialogLabel("confirm")).isEqualTo(confirm);
    }

    @ParameterizedTest
    @CsvSource({"de-AT,Abbrechen", "fr-CA,Annuler", "pt-BR,Cancelar", "hr-HR,Odustani", "fi,Cancel"})
    void givenARegionalOrUnsupportedLocale_whenADialogRenders_thenItFallsBackToTheLanguageOrEnglish(String tag, String cancel) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(tag));

        // when
        tester.startComponentInPage(new SwDialog("dialog", "Edit"));

        // then
        assertThat(dialogLabel("cancel")).isEqualTo(cancel);
    }

    @Test
    void givenAGermanSessionAndAFrenchDialog_whenTheDialogRenders_thenItIsFrench() {
        // given
        tester.getSession().setLocale(Locale.GERMAN);
        SwDialog dialog = new SwDialog("dialog", "Edit") {
            @Override
            public Locale getLocale() {
                return Locale.FRENCH;
            }
        };

        // when
        tester.startComponentInPage(dialog);

        // then
        assertThat(dialogLabel("cancel")).isEqualTo("Annuler");
    }

    @Test
    void givenPageAndApplicationResources_whenADialogRenders_thenTheyOverrideTheLibrarysTranslations() {
        // given
        tester.destroy();
        tester = new WicketTester(new OverrideApp());
        tester.getSession().setLocale(Locale.GERMAN);

        // when
        tester.startPage(OverridePage.class);

        // then
        assertThat(dialogLabel("cancel")).isEqualTo("Verwerfen (Seite)");
        assertThat(dialogLabel("confirm")).isEqualTo("Speichern (App)");
    }

    @Test
    void givenBehaviorsOnTheApplicationsMarkup_whenItRendersInGerman_thenTheyFindTheirLibraryTexts() {
        // given
        tester.getSession().setLocale(Locale.GERMAN);
        WebMarkupContainer root = new WebMarkupContainer("root");
        root.add(new WebMarkupContainer("spinner").add(new SpinnerBehavior()));
        root.add(new WebMarkupContainer("pagination").add(new PaginationBehavior()));
        root.add(new WebMarkupContainer("calendar").add(new CalendarBehavior()));
        root.add(new WebMarkupContainer("combobox").add(new ComboboxBehavior()));

        // when
        tester.startComponentInPage(root, Markup.of("<div wicket:id='root'><span wicket:id='spinner'></span>"
                + "<nav wicket:id='pagination'></nav><div wicket:id='calendar'></div><div wicket:id='combobox'></div></div>"));

        // then
        assertThat(tester.getTagByWicketId("spinner").getAttribute("aria-label")).isEqualTo("Wird geladen");
        assertThat(tester.getTagByWicketId("pagination").getAttribute("aria-label")).isEqualTo("Seitennavigation");
        assertThat(tester.getTagByWicketId("calendar").getAttribute("data-previous")).isEqualTo("Zum vorherigen Monat");
        assertThat(tester.getTagByWicketId("combobox").getAttribute("data-placeholder")).isEqualTo("Suchen…");
        assertThat(tester.getTagByWicketId("combobox").getAttribute("data-empty")).isEqualTo("Keine Einträge gefunden.");
    }

    @Test
    void givenAGermanSession_whenAComboboxRenders_thenItsPlaceholderIsGerman() {
        // given
        tester.getSession().setLocale(Locale.GERMAN);

        // when
        tester.startPage(new ComboPage());

        // then
        assertThat(placeholder()).isEqualTo("Suchen…");
    }

    @Test
    void givenAComboboxRenderedInGerman_whenAnAjaxUpdateRendersItForAFrenchSession_thenItsTextsAreFrench() {
        // given
        tester.getSession().setLocale(Locale.GERMAN);
        ComboPage page = new ComboPage();
        tester.startPage(page);
        tester.getSession().setLocale(Locale.FRENCH);

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("<component id=\"" + page.choice.getMarkupId() + "\"")
                .contains("Rechercher…", "Aucun élément trouvé.");
    }

    @Test
    void givenAComboboxWithItsOwnPlaceholder_whenAnAjaxUpdateRendersIt_thenItKeepsThePlaceholder() {
        // given
        ComboPage page = new ComboPage();
        page.choice.setPlaceholder("Choose your own wording");
        tester.startPage(page);

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("Choose your own wording");
    }

    @Test
    void givenAComboboxWithoutAPlaceholder_whenAnAjaxUpdateRendersIt_thenThePlaceholderStaysEmpty() {
        // given
        ComboPage page = new ComboPage();
        page.choice.setPlaceholder((String) null);
        tester.startPage(page);

        // when
        tester.clickLink("refresh");

        // then
        assertThat(html()).contains("data-placeholder=\"\"");
    }

    @ParameterizedTest
    @CsvSource({"de,ist kein gültiger Wert", "es,no es un valor válido", "fr,n’est pas une valeur valide",
            "it,non è un valore valido", "ja,有効な値ではありません", "nl,is geen geldige waarde", "pt,não é um valor válido", "hr,nije valjana vrijednost"})
    void givenADateFieldInALanguage_whenSomethingElseIsSubmitted_thenTheErrorIsInThatLanguageWithTheIsoFormat(String language, String expected) {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag(language));
        Form<Void> form = new Form<>("form");
        form.add(new SwDateField("day", "Day", Model.of()));
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><div wicket:id='day'></div></form>"));

        // when
        submitDate("not-a-date");

        // then
        assertThat(html()).contains(expected, "YYYY-MM-DD").doesNotContain("${label}", "${format}");
    }

    @Test
    void givenAJapaneseSession_whenAPageWithFeedbackToastsRenders_thenTheToastControlsAreJapanese() {
        // given
        tester.getSession().setLocale(Locale.JAPANESE);

        // when
        tester.startPage(new ToastPage());

        // then
        assertThat(html()).contains("通知 (Alt+T)", "通知を閉じる");
    }

    @Test
    void givenAToastPageRenderedInJapanese_whenAnAjaxToastIsShownForAGermanSession_thenTheToastControlsAreGerman() {
        // given
        tester.getSession().setLocale(Locale.JAPANESE);
        tester.startPage(new ToastPage());
        tester.getSession().setLocale(Locale.GERMAN);

        // when
        tester.clickLink("notify");

        // then
        assertThat(html()).contains("Benachrichtigungen (Alt+T)", "Benachrichtigung schließen");
    }

    @Test
    void whenTheLibrarysEnglishBundlesAreListed_thenThereAreAtLeast31() throws IOException {
        // when
        List<Path> bundles = englishBundles();

        // then
        assertThat(bundles).hasSizeGreaterThanOrEqualTo(31);
    }

    @ParameterizedTest
    @MethodSource("translations")
    void givenAnEnglishBundleAndALanguage_whenItsTranslationIsRead_thenItHasExactlyTheEnglishKeys(String base, String language)
            throws IOException {
        // given
        Properties english = load(RESOURCES.resolve(base), false);

        // when
        Properties translated = load(translation(base, language), true);

        // then
        assertThat(translated.stringPropertyNames()).isEqualTo(english.stringPropertyNames());
    }

    @ParameterizedTest
    @MethodSource("translations")
    void givenAnEnglishBundleAndALanguage_whenItsTranslationIsRead_thenEveryTextIsReadableUtf8WithTheEnglishPlaceholders(
            String base, String language) throws IOException {
        // given
        Properties english = load(RESOURCES.resolve(base), false);

        // when
        Properties translated = load(translation(base, language), true);

        // then
        for (String key : english.stringPropertyNames()) {
            String text = translated.getProperty(key);
            assertThat(text).as(key).isNotBlank().doesNotContain("\uFFFD");
            assertThat(arguments(text)).as(key + " placeholders").isEqualTo(arguments(english.getProperty(key)));
        }
    }

    @ParameterizedTest
    @MethodSource("translations")
    void givenAnEnglishBundleAndALanguage_whenItsTranslationIsLookedUpOnTheClasspath_thenItIsThere(String base, String language) {
        // given
        String resource = "/" + RESOURCES.relativize(translation(base, language)).toString().replace('\\', '/');

        // when
        URL url = Shadwick.class.getResource(resource);

        // then
        assertThat(url).isNotNull();
    }

    private static Set<String> arguments(String text) {
        Set<String> values = new TreeSet<>();
        var matcher = Pattern.compile("\\$\\{[^}]+}|\\{[0-9]+}").matcher(text);
        while (matcher.find()) values.add(matcher.group());
        return values;
    }
    private static Properties load(Path file, boolean utf8) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = new InputStreamReader(Files.newInputStream(file), utf8 ? StandardCharsets.UTF_8 : StandardCharsets.ISO_8859_1)) {
            properties.load(reader);
        }
        return properties;
    }

    public static class OverrideApp extends WebApplication {
        @Override public Class<OverridePage> getHomePage() { return OverridePage.class; }
        @Override protected void init() {
            super.init();
            // Wicket normally checks component bundles first. An app can explicitly prioritize its bundle.
            getResourceSettings().getStringResourceLoaders().add(0,
                    new org.apache.wicket.resource.loader.ClassStringResourceLoader(OverrideApp.class));
        }
    }
    public static class OverridePage extends WebPage implements IMarkupResourceStreamProvider {
        public OverridePage() { add(new SwDialog("dialog", "Edit")); }
        @Override public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='dialog'></div></body></html>");
        }
    }
    public static class ComboPage extends WebPage implements IMarkupResourceStreamProvider {
        final SwCombobox<String> choice = new SwCombobox<>("choice", "Choice", Model.of(), Model.ofList(List.of("One", "Two")));
        public ComboPage() {
            add(choice); choice.setOutputMarkupId(true);
            add(new AjaxLink<Void>("refresh") { @Override public void onClick(AjaxRequestTarget target) { target.add(choice); } });
        }
        @Override public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='choice'></div><a wicket:id='refresh'>Refresh</a></body></html>");
        }
    }
    public static class ToastPage extends WebPage implements IMarkupResourceStreamProvider {
        public ToastPage() {
            add(new FeedbackToastsBehavior()); info("Welcome");
            add(new AjaxLink<Void>("notify") { @Override public void onClick(AjaxRequestTarget target) { info("Again"); } });
        }
        @Override public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><a wicket:id='notify'>Notify</a></body></html>");
        }
    }
}
