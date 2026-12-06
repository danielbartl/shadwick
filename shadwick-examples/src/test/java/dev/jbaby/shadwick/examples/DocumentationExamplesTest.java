package dev.jbaby.shadwick.examples;

import org.apache.wicket.protocol.http.WebApplication;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.ToolProvider;
import java.io.StringWriter;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** Compile the exact Java printed in the docs, then validate the matching HTML and form behavior. */
class DocumentationExamplesTest {
    private static final Pattern STATUS = Pattern.compile("<p[^>]* id=\"status[0-9a-f]*\"[^>]*>([^<]*)</p>");

    @TempDir
    static Path classes;
    private static URLClassLoader loader;

    private WicketTester tester;
    private ClassLoader previousLoader;

    @BeforeAll
    static void compileExamples() throws Exception {
        Path sources = Files.isDirectory(Path.of("docs/examples")) ? Path.of("docs/examples") : Path.of("../docs/examples");
        var compiler = ToolProvider.getSystemJavaCompiler();
        assertThat(compiler).as("Documentation examples require the build JDK").isNotNull();
        var errors = new StringWriter();
        try (var manager = compiler.getStandardFileManager(null, null, null); var files = Files.list(sources)) {
            var javaFiles = files.filter(path -> path.toString().endsWith(".java")).map(Path::toFile).toList();
            var units = manager.getJavaFileObjectsFromFiles(javaFiles);
            var classPath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
            var options = List.of("--release", "21", "-proc:none", "-classpath", classPath, "-d", classes.toString());
            assertThat(compiler.getTask(errors, manager, null, options, null, units).call()).as(errors.toString()).isTrue();
        }
        Files.copy(sources.resolve("QuickStartPage.html"), classes.resolve("dev/example/QuickStartPage.html"));
        loader = new URLClassLoader(new URL[] {classes.toUri().toURL()}, DocumentationExamplesTest.class.getClassLoader());
    }

    @AfterAll
    static void closeLoader() throws Exception {
        if (loader != null) loader.close();
    }

    @BeforeEach
    void start() throws Exception {
        previousLoader = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(loader);
        var application = loader.loadClass("dev.example.QuickStartApplication").getConstructor().newInstance();
        tester = new WicketTester((WebApplication) application);
        tester.startPage(tester.getApplication().getHomePage());
    }

    @AfterEach
    void stop() {
        if (tester != null) tester.destroy();
        Thread.currentThread().setContextClassLoader(previousLoader);
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    /** The text of the page's status paragraph, in a page or an Ajax response. */
    private String status() {
        Matcher status = STATUS.matcher(html());
        assertThat(status.find()).as("the status paragraph in the response").isTrue();
        return status.group(1);
    }

    private FormTester named(String name) {
        FormTester form = tester.newFormTester("form");
        form.setValue("name:input", name);
        return form;
    }

    @Test
    void givenNoName_whenTheFormIsSubmittedNatively_thenTheNameIsInvalidAndNothingIsSaved() {
        // given
        FormTester form = tester.newFormTester("form");

        // when
        form.submit("saveNative");

        // then
        assertThat(html()).contains("aria-invalid=\"true\"");
        assertThat(status()).isEqualTo("No changes saved yet.");
    }

    @Test
    void givenAName_whenTheFormIsSubmittedNatively_thenTheStatusSaysTheProfileWasSaved() {
        // given
        FormTester form = named("Ada");

        // when
        form.submit("saveNative");

        // then
        assertThat(status()).isEqualTo("Saved profile for Ada.");
    }

    @Test
    void whenTheFormIsSavedWithAjaxWithoutAName_thenTheErrorStaysInlineAndNothingIsSaved() {
        // when
        tester.executeAjaxEvent("form:save", "click");

        // then
        assertThat(html()).contains("Shadwick.fieldFeedback", "is required");
        assertThat(status()).isEqualTo("No changes saved yet.");
    }

    @Test
    void givenAName_whenTheFormIsSavedWithAjax_thenTheResponseUpdatesTheStatus() {
        // given
        named("Luka");

        // when
        tester.executeAjaxEvent("form:save", "click");

        // then
        assertThat(status()).isEqualTo("Saved profile for Luka.");
    }
}
