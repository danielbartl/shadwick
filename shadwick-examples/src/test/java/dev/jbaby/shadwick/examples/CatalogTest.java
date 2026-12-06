package dev.jbaby.shadwick.examples;

import org.apache.wicket.Page;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

class CatalogTest {
    /** A link in the catalog's navigation. */
    private static final Pattern CATALOG_LINK = Pattern.compile("<li data-catalog-search=\"[^\"]*\"><a href=\"([^\"]+)\"");

    private WicketTester tester;

    @BeforeEach
    void start() {
        tester = new WicketTester(new ExamplesApplication());
    }

    @AfterEach
    void stop() {
        tester.destroy();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private List<String> catalogLinks() {
        return CATALOG_LINK.matcher(html()).results().map(link -> link.group(1)).toList();
    }

    static Stream<Class<? extends Page>> examples() {
        return Stream.concat(
                CatalogPages.ALL.stream().filter(example -> !example.group().equals("Layout recipes")).map(CatalogPages.Example::page),
                Stream.of(UserSignInPage.class));
    }

    static Stream<CatalogPages.Example> recipes() {
        return CatalogPages.ALL.stream().filter(example -> example.group().equals("Layout recipes"));
    }

    /**
     * The recipes with a menu: a table of contents links to sections of one page instead, and the sign-in page, before
     * the application, has no menu.
     */
    static Stream<CatalogPages.Example> recipesWithAMenu() {
        return recipes().filter(recipe -> recipe.page() != TableOfContentsPage.class && recipe.page() != SignInPage.class);
    }

    static Stream<String> exampleSources() {
        return examples().flatMap(page -> ExampleSources.files(page).stream()).map(ExampleSources.File::name).distinct();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?view=projects&q=Sunday", "studio?view=projects&q=Sunday"})
    void whenTheRootOrAStudioBookmarkIsRequested_thenTheStudioAnswersDirectly(String path) {
        // when
        tester.executeUrl(path);

        // then
        tester.assertRenderedPage(StudioPage.class);
        assertThat(tester.getLastResponse().getStatus()).isEqualTo(200);
    }

    @ParameterizedTest
    @ValueSource(strings = {"?view=projects&q=Sunday", "studio?view=projects&q=Sunday"})
    void whenAStudioBookmarkWithASearchIsRequested_thenOnlyTheMatchingProjectsShow(String path) {
        // when
        tester.executeUrl(path);

        // then
        assertThat(html()).contains("Sunday Coffee").doesNotContain("Common Ground</strong>");
    }

    @Test
    void whenTheComponentsRouteIsRequested_thenTheOverviewShowsTheGroupedInventoryAndASearch() {
        // when
        tester.executeUrl("components");

        // then
        tester.assertRenderedPage(HomePage.class);
        assertThat(html()).contains("A good place to build.", "Inputs &amp; forms", "Tables &amp; data", "Find a component");
    }

    @Test
    void whenTheCatalogIsListed_thenEveryRouteIsUnique() {
        // when
        var routes = CatalogPages.ALL.stream().map(CatalogPages.Example::route).toList();

        // then
        assertThat(routes).doesNotHaveDuplicates();
    }

    @Test
    void whenTheCatalogIsListed_thenEveryPageIsUnique() {
        // when
        var pages = CatalogPages.ALL.stream().map(CatalogPages.Example::page).toList();

        // then
        assertThat(pages).doesNotHaveDuplicates();
    }

    @Test
    void givenASkinModeAndLanguageInTheAddress_whenAnExampleRenders_thenEveryCatalogLinkCarriesThem() {
        // given
        var parameters = new PageParameters().set("skin", "nova").set("mode", "dark").set("lang", "de");

        // when
        tester.startPage(ButtonPage.class, parameters);

        // then
        assertThat(catalogLinks()).isNotEmpty().allSatisfy(link -> assertThat(link).contains("skin=nova", "mode=dark", "lang=de"));
    }

    @Test
    void givenADemoParameterInTheAddress_whenAnExampleRenders_thenNoCatalogLinkCarriesIt() {
        // given
        var parameters = new PageParameters().set("skin", "nova").set("q", "private-demo-filter");

        // when
        tester.startPage(ButtonPage.class, parameters);

        // then
        assertThat(catalogLinks()).isNotEmpty().noneSatisfy(link -> assertThat(link).contains("q="));
    }

    /** A layout recipe is a whole page frame: its code is printed in its docs page, which the sample page links to. */
    @ParameterizedTest
    @MethodSource("recipes")
    void whenALayoutRecipeIsRequestedOnItsRoute_thenItRendersAndLinksToItsCodeInTheLayoutsGuide(CatalogPages.Example recipe) {
        // when
        tester.executeUrl(recipe.route());

        // then
        tester.assertRenderedPage(recipe.page());
        assertThat(recipe.guide()).startsWith("layouts/");
        assertThat(html()).contains("href=\"https://danielbartl.github.io/shadwick/docs/" + recipe.guide() + "/\"");
    }

    @ParameterizedTest
    @MethodSource("recipes")
    void whenALayoutRecipeRenders_thenItHasNoStyleOrEventHandlerAttributes(CatalogPages.Example recipe) {
        // when
        tester.executeUrl(recipe.route());

        // then
        assertThat(html()).doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @ParameterizedTest
    @MethodSource("recipesWithAMenu")
    void whenALayoutRecipeWithAMenuRenders_thenTheMenuMarksThePageShown(CatalogPages.Example recipe) {
        // when
        tester.executeUrl(recipe.route());

        // then
        assertThat(html()).contains("aria-current=\"page\"");
    }

    @ParameterizedTest
    @MethodSource("recipes")
    void givenARenderedLayoutRecipe_whenItIsSerialized_thenItRoundTrips(CatalogPages.Example recipe) {
        // given
        tester.executeUrl(recipe.route());
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        Page page = tester.getLastRenderedPage();

        // when / then
        assertThatNoException().isThrownBy(() -> serializer.deserialize(serializer.serialize(page)));
    }

    @ParameterizedTest
    @MethodSource("examples")
    void whenAnExamplesSourcesAreListed_thenTheyIncludeItsJavaAndMarkup(Class<? extends Page> page) {
        // when
        var files = ExampleSources.files(page);

        // then
        assertThat(files).extracting(ExampleSources.File::name).contains(page.getSimpleName() + ".java");
        assertThat(files).anyMatch(file -> file.name().endsWith(".html"));
    }

    @ParameterizedTest
    @MethodSource("exampleSources")
    void whenAPackagedSourceIsRead_thenItIsTheProjectFile(String name) throws Exception {
        // when
        String packaged = ExampleSources.read(name);

        // then
        Path source = Path.of("src/main", name.endsWith(".java") ? "java" : "resources", "dev/jbaby/shadwick/examples", name);
        assertThat(packaged).isEqualTo(Files.readString(source).stripTrailing());
    }

    @ParameterizedTest
    @MethodSource("examples")
    void whenAnExampleRenders_thenItShowsItsCodeWithACopyButton(Class<? extends Page> page) {
        // when
        tester.startPage(page);

        // then
        assertThat(html()).contains("Build this example", "Copy code: " + page.getSimpleName() + ".java", "&lt;wicket:extend");
    }

    @Test
    void whenTheSidebarSourcesAreListed_thenTheyIncludeItsPanelMarkup() {
        // when
        var files = ExampleSources.files(SidebarPage.class);

        // then
        assertThat(files).extracting(ExampleSources.File::name).contains("SidebarPage$Brand.html");
    }

    @Test
    void whenTheHeaderLayoutSourcesAreListed_thenTheyIncludeTheInheritedLayout() {
        // when
        var files = ExampleSources.files(HeaderLayoutPage.class);

        // then
        assertThat(files).extracting(ExampleSources.File::name)
                .contains("HeaderLayoutPage.java", "AppLayoutPage.java", "AppLayoutPage.html");
    }

    @Test
    void givenARestoredExample_whenOneOfItsButtonsIsClicked_thenTheRequestIsHandledWithoutARedirect() {
        // given
        tester.startPage(ButtonPage.class);
        var serializer = tester.getApplication().getFrameworkSettings().getSerializer();
        tester.startPage((ButtonPage) serializer.deserialize(serializer.serialize(tester.getLastRenderedPage())));

        // when
        tester.clickLink("small");

        // then
        assertThat(html()).doesNotContain("<redirect>");
    }
}
