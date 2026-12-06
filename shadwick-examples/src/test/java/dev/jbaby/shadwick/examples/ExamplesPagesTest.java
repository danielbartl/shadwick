package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.Skin;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Every showcase page, rendered by the showcase's own application in development mode, where an accessibility mistake
 * Shadwick detects fails the render.
 */
class ExamplesPagesTest {
    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester(new ExamplesApplication());
        // Keeps wicket:id in the markup, which getTagByWicketId looks for
        tester.getApplication().getMarkupSettings().setStripWicketTags(false);
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester document() {
        return TagTester.createTagByName(html(), "html");
    }

    private String textOf(String wicketId) {
        return tester.getTagByWicketId(wicketId).getValue();
    }

    private String ariaCurrentOf(String wicketId) {
        return tester.getTagByWicketId(wicketId).getAttribute("aria-current");
    }

    @SuppressWarnings("unchecked")
    private static Class<? extends WebPage> page(String name) throws ClassNotFoundException {
        return (Class<? extends WebPage>) Class.forName("dev.jbaby.shadwick.examples." + name);
    }

    static Stream<String> pages() {
        return Stream.of("HomePage", "InternationalizationPage", "StatusControlsPage", "AdvancedTablePage", "ButtonPage",
                "ButtonGroupPage", "FormPage", "FormCompletionPage", "InputPage", "ChoicePage", "SelectPage", "CustomSelectPage",
                "ComboboxPage", "TagInputPage", "CalendarPage", "MonthViewPage", "ChartPage", "DateTimePage", "GroupPage",
                "UploadPage", "DialogPage", "OverlayPage", "PopupPage", "MenuPage", "ToastPage", "ShellPage", "SidebarPage",
                "ModePage", "AppLayoutPage", "HeaderLayoutPage", "DisclosurePage", "StepsPage", "AttachmentPage", "DataTablePage",
                "InvoicePage", "TablePage", "PaginationPage", "UserMenuPage", "UserSignInPage", "DisplayPage", "AvatarGroupPage",
                "RecordDisplayPage", "LazyLoadPage", "FeedbackPage", "LayoutHelpersPage", "StatCardPage", "ThemesPage",
                "CodeBlockPage", "ItemPage", "MessagesPage", "ErrorPagesPage", "SignInPage", "ResetPasswordPage");
    }

    @Test
    void whenTheHealthCheckIsRequested_thenItAnswersOkWithoutCaching() {
        // when
        tester.executeUrl("healthz");

        // then
        assertThat(tester.getLastResponse().getStatus()).isEqualTo(200);
        assertThat(html()).isEqualTo("ok");
        assertThat(tester.getLastResponse().getHeader("Cache-Control")).contains("no-cache");
    }

    @Test
    void whenTheHealthCheckIsRequested_thenNoVisitorSessionIsBound() {
        // when
        tester.executeUrl("healthz");

        // then
        assertThat(tester.getSession().isTemporary()).isTrue();
    }

    @ParameterizedTest
    @MethodSource("pages")
    void whenAPageRenders_thenItUsesTheDefaultSkinTheExampleStylesAndTheLightMode(String name) throws ClassNotFoundException {
        // when
        tester.startPage(page(name));

        // then
        tester.assertRenderedPage(page(name));
        assertThat(html()).containsPattern("css/shadwick-vega[^\"]*\\.css").containsPattern("examples[^\"]*\\.css");
        assertThat(document().getAttribute("class")).isNull();
    }

    @ParameterizedTest
    @MethodSource("pages")
    void whenAPageRenders_thenItHasNoInlineStylesOrHandlers(String name) throws ClassNotFoundException {
        // when
        tester.startPage(page(name));

        // then
        assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @ParameterizedTest
    @EnumSource(value = Skin.class, names = "VEGA", mode = EnumSource.Mode.EXCLUDE)
    void givenASkinInTheAddress_whenAnExampleRenders_thenItLoadsOnlyThatSkinAndTheSwitcherMarksIt(Skin skin) {
        // given
        var parameters = new PageParameters().add("skin", skin.id());

        // when
        tester.startPage(ButtonPage.class, parameters);

        // then
        assertThat(html()).contains("shadwick-" + skin.id()).doesNotContain("shadwick-vega");
        assertThat(ariaCurrentOf(skin.id())).isEqualTo("true");
        assertThat(ariaCurrentOf("vega")).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = Skin.class, names = "VEGA", mode = EnumSource.Mode.EXCLUDE)
    void givenASkinChosenOnOnePage_whenAnotherPageRenders_thenTheSessionKeepsTheSkin(Skin skin) {
        // given
        tester.startPage(ButtonPage.class, new PageParameters().add("skin", skin.id()));

        // when
        tester.startPage(FormPage.class);

        // then
        assertThat(html()).contains("shadwick-" + skin.id()).doesNotContain("shadwick-vega");
    }

    @Test
    void givenAThemeAndASkinInTheAddress_whenAnExampleRenders_thenTheThemeLoadsAfterTheSkinAndTheSwitcherMarksIt() {
        // given
        var parameters = new PageParameters().set("theme", "console").set("skin", "lyra");

        // when
        tester.startPage(ButtonPage.class, parameters);

        // then
        assertThat(html()).containsPattern("css/shadwick-lyra[^\"]*\\.css[\\s\\S]*themes/console[^\"]*\\.css");
        assertThat(ariaCurrentOf("console")).isEqualTo("true");
        assertThat(ariaCurrentOf("themeDefault")).isNull();
    }

    @Test
    void givenAThemeChosenOnOnePage_whenAnotherPageRenders_thenTheSessionKeepsTheTheme() {
        // given
        tester.startPage(ButtonPage.class, new PageParameters().set("theme", "console"));

        // when
        tester.startPage(FormPage.class);

        // then
        assertThat(html()).contains("themes/console").doesNotContain("themes/harbor");
    }

    @Test
    void givenAThemeChosen_whenAnUnknownThemeIsAskedFor_thenTheChosenThemeStays() {
        // given
        tester.startPage(ButtonPage.class, new PageParameters().set("theme", "console"));

        // when
        tester.startPage(ThemesPage.class, new PageParameters().set("theme", "unknown"));

        // then
        assertThat(html()).contains("themes/console");
    }

    @Test
    void givenAThemeChosen_whenTheDefaultIsAskedFor_thenNoThemeLoadsAndTheSwitcherMarksTheDefault() {
        // given
        tester.startPage(ButtonPage.class, new PageParameters().set("theme", "console"));

        // when
        tester.startPage(ThemesPage.class, new PageParameters().set("theme", "default"));

        // then
        assertThat(html()).doesNotContain("themes/");
        assertThat(ariaCurrentOf("themeDefault")).isEqualTo("true");
    }

    @Test
    void givenPaperInDarkMode_whenTheThemesPageRenders_thenPaperIsInUseAndTheOthersCanBeUsed() {
        // given
        var parameters = new PageParameters().set("theme", "paper").set("mode", "dark");

        // when
        tester.startPage(ThemesPage.class, parameters);

        // then
        assertThat(html()).contains("themes/paper");
        assertThat(TagTester.createTagsByAttribute(html(), "wicket:id", "use", false)).extracting(TagTester::getValue)
                .containsExactly("Use Harbor", "In use", "Use Console");
    }

    @Test
    void givenPaperInDarkMode_whenTheThemesPageRenders_thenOneLinkShowsPaperWithSeraKeepingTheMode() {
        // given
        var parameters = new PageParameters().set("theme", "paper").set("mode", "dark");

        // when
        tester.startPage(ThemesPage.class, parameters);

        // then
        assertThat(TagTester.createTagsByAttribute(html(), "wicket:id", "withSera", false)).singleElement()
                .satisfies(link -> assertThat(link.getAttribute("href")).contains("theme=paper", "skin=sera", "mode=dark"));
    }

    @Test
    void givenPaperInDarkMode_whenTheThemesPageRenders_thenItHasNoInlineStylesOrHandlers() {
        // given
        var parameters = new PageParameters().set("theme", "paper").set("mode", "dark");

        // when
        tester.startPage(ThemesPage.class, parameters);

        // then
        assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @Test
    void givenTheThemesPage_whenItsSampleFormIsSavedWithAjax_thenItSaysSo() {
        // given
        tester.startPage(ThemesPage.class);

        // when
        tester.executeAjaxEvent("form:save", "click");

        // then
        assertThat(html()).contains("Saved Spring release.");
    }

    @Test
    void givenDarkModeInTheAddress_whenAPageRenders_thenTheDocumentHasTheDarkClass() {
        // given
        var parameters = new PageParameters().add("mode", "dark");

        // when
        tester.startPage(HomePage.class, parameters);

        // then
        assertThat(document().getAttribute("class")).isEqualTo("dark");
    }

    @Test
    void givenDarkModeChosen_whenAnotherPageRenders_thenItIsDarkToo() {
        // given
        tester.startPage(HomePage.class, new PageParameters().add("mode", "dark"));

        // when
        tester.startPage(DialogPage.class);

        // then
        assertThat(document().getAttribute("class")).isEqualTo("dark");
    }

    @Test
    void givenDarkModeChosen_whenLightModeIsAskedFor_thenTheDocumentHasNoClass() {
        // given
        tester.startPage(HomePage.class, new PageParameters().add("mode", "dark"));

        // when
        tester.startPage(DialogPage.class, new PageParameters().add("mode", "light"));

        // then
        assertThat(document().getAttribute("class")).isNull();
    }

    @ParameterizedTest
    @CsvSource({"en,Language,Apply", "de,Sprache,Anwenden", "es,Idioma,Aplicar", "fr,Langue,Appliquer", "it,Lingua,Applica",
            "ja,言語,適用", "nl,Taal,Toepassen", "pt,Idioma,Aplicar", "hr,Jezik,Primijeni"})
    void givenALanguageInTheAddress_whenAPageRenders_thenTheDocumentAndTheLanguageControlsUseIt(String language, String label,
            String apply) {
        // given
        var parameters = new PageParameters().set("lang", language);

        // when
        tester.startPage(InternationalizationPage.class, parameters);

        // then
        assertThat(document().getAttribute("lang")).isEqualTo(language);
        assertThat(textOf("languageLabel")).isEqualTo(label);
        assertThat(textOf("applyLanguage")).contains(apply);
    }

    @ParameterizedTest
    @CsvSource({"en,Records,Actions", "de,Datensätze,Aktionen", "es,Registros,Acciones", "fr,Enregistrements,Actions",
            "it,Record,Azioni", "ja,データ,操作", "nl,Gegevens,Acties", "pt,Registros,Ações", "hr,Zapisi,Radnje"})
    void givenALanguageInTheAddress_whenATableRenders_thenItsDefaultTextsUseIt(String language, String records, String actions) {
        // given
        var parameters = new PageParameters().set("lang", language);

        // when
        tester.startPage(InternationalizationPage.class, parameters);

        // then
        assertThat(tester.getTagByWicketId("table").getAttribute("aria-label")).isEqualTo(records);
        assertThat(TagTester.createTagsByAttribute(html(), "class", "sw-table-column-label", false))
                .anySatisfy(tag -> assertThat(tag.getValue()).isEqualTo(actions));
    }

    @ParameterizedTest
    @ValueSource(strings = {"en", "de", "es", "fr", "it", "ja", "nl", "pt", "hr"})
    void givenALanguage_whenTheFormIsRefreshedWithAjax_thenItIsReplacedWithoutInlineStylesOrHandlers(String language) {
        // given
        tester.startPage(InternationalizationPage.class, new PageParameters().set("lang", language));

        // when
        tester.clickLink("form:refresh");

        // then
        assertThat(html()).containsPattern("<component id=\"form[0-9a-f]*\"")
                .doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @Test
    void givenASkinModeAndLanguage_whenJapaneseIsAppliedNatively_thenThePageStaysWithItsPreferencesInJapanese() {
        // given
        tester.startPage(InternationalizationPage.class, new PageParameters().set("skin", "sketch").set("mode", "dark").set("lang", "de-AT"));
        FormTester form = tester.newFormTester("languageForm");
        form.select("language", 5); // 日本語, stable language tag values in real HTML

        // when
        form.submit("applyLanguage");

        // then
        tester.assertRenderedPage(InternationalizationPage.class);
        assertThat(html()).contains("shadwick-sketch", "キャンセル");
        assertThat(document().getAttribute("class")).isEqualTo("dark");
    }

    @Test
    void givenJapaneseAppliedNatively_whenAnotherPageRenders_thenItIsInJapanese() {
        // given
        tester.startPage(InternationalizationPage.class, new PageParameters().set("lang", "de-AT"));
        FormTester form = tester.newFormTester("languageForm");
        form.select("language", 5);
        form.submit("applyLanguage");

        // when
        tester.startPage(ButtonPage.class);

        // then
        assertThat(document().getAttribute("lang")).isEqualTo("ja");
        assertThat(textOf("languageLabel")).isEqualTo("言語");
    }

    @Test
    void whenAPageRenders_thenOnlyItsNavigationLinkIsMarkedCurrent() {
        // when
        tester.startPage(FormPage.class);

        // then
        assertThat(TagTester.createTagsByAttribute(html(), "aria-current", "page", false)).singleElement()
                .satisfies(link -> assertThat(link.getAttribute("href")).contains("form"));
    }

    @Test
    void givenTheButtonsPage_whenTheOutlineButtonIsClicked_thenTheAjaxResponseUpdatesTheStatus() {
        // given
        tester.startPage(ButtonPage.class);

        // when
        tester.clickLink("buttons:2:button");

        // then
        assertThat(html()).containsPattern("<component id=\"status[0-9a-f]*\"").contains("Clicked Outline.");
    }

    @Test
    void givenNoNameAndAnInvalidEmail_whenTheFormIsSubmittedNatively_thenBothErrorsShowInline() {
        // given
        tester.startPage(FormPage.class);
        FormTester form = tester.newFormTester("form");
        form.setValue("email:input", "not an email");

        // when
        form.submit("save");

        // then
        assertThat(html()).contains("&#039;Name&#039; is required.", "is not a valid email address.");
    }

    @Test
    void givenANameAndAnEmail_whenTheFormIsSubmittedNatively_thenTheContactIsSaved() {
        // given
        tester.startPage(FormPage.class);
        FormTester form = tester.newFormTester("form");
        form.setValue("name:input", "Grace Hopper");
        form.setValue("email:input", "grace@example.com");

        // when
        form.submit("save");

        // then
        tester.assertNoErrorMessage();
        assertThat(html()).contains("Saved Grace Hopper &lt;grace@example.com&gt;.");
    }

    @Test
    void givenNoName_whenTheAjaxFormIsSaved_thenTheErrorShowsInPlace() {
        // given
        tester.startPage(FormPage.class);
        tester.newFormTester("ajaxForm").setValue("name:input", "");

        // when
        tester.executeAjaxEvent("ajaxForm:save", "click");

        // then
        assertThat(html()).contains("Shadwick.fieldFeedback(", "is required.");
    }

    @Test
    void givenTheDialogsPage_whenTheDeleteDialogIsOpened_thenTheResponseShowsIt() {
        // given
        tester.startPage(DialogPage.class);

        // when
        tester.clickLink("openDelete");

        // then
        assertThat(html()).contains("Shadwick.showDialog(");
    }

    @Test
    void givenTheOpenDeleteDialog_whenItIsConfirmed_thenTheProjectIsDeletedAndTheDialogCloses() {
        // given
        tester.startPage(DialogPage.class);
        tester.clickLink("openDelete");

        // when
        tester.executeAjaxEvent("delete:dialog:form:confirm", "click");

        // then
        assertThat(html()).contains("The project was deleted.", ".close()");
    }

    @Test
    void givenAReservedName_whenTheProfileDialogIsConfirmed_thenItShowsTheErrorAndStaysOpen() {
        // given
        tester.startPage(DialogPage.class);
        tester.newFormTester("edit:dialog:form").setValue("content:name:input", "admin");

        // when
        tester.executeAjaxEvent("edit:dialog:form:confirm", "click");

        // then
        assertThat(html()).contains("That name is reserved.").doesNotContain(".close()");
    }

    @Test
    void givenAValidName_whenTheProfileDialogIsConfirmed_thenItSavesAndCloses() {
        // given
        tester.startPage(DialogPage.class);
        tester.newFormTester("edit:dialog:form").setValue("content:name:input", "Ada King");

        // when
        tester.executeAjaxEvent("edit:dialog:form:confirm", "click");

        // then
        assertThat(html()).contains("Saved Ada King", ".close()");
    }
}
