package dev.jbaby.shadwick.examples;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Route;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/** A submit button clicked again while its request runs, and while the page it leads to is on its way. */
@Tag("browser")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RepeatedClicksBrowserTest {

    private static Playwright playwright;

    @LocalServerPort
    private int port;

    @BeforeAll
    static void start() {
        playwright = Playwright.create();
    }

    @AfterAll
    static void stop() {
        playwright.close();
    }

    @ParameterizedTest
    @ValueSource(strings = {"chromium", "firefox"})
    void givenARequestThatIsRunning_whenTheButtonIsClickedAgain_thenItSavesOnce(String engine) {
        try (Browser browser = launch(engine); Page page = open(browser)) {
            // given
            AtomicReference<Route> saving = hold(page, true);
            page.locator("#save-once").click();
            page.waitForCondition(() -> saving.get() != null);

            // when
            page.locator("#save-once").click();
            saving.get().resume();

            // then
            assertThat(page.locator("#saved-status")).hasText("Times saved: 1");
            savesAgain(page, 2);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"chromium", "firefox"})
    void givenTheNextPageIsOnItsWay_whenTheButtonIsClickedAgain_thenItSavesOnce(String engine) {
        try (Browser browser = launch(engine); Page page = open(browser)) {
            // given
            AtomicReference<Route> nextPage = hold(page, false);
            clickAgainAfterTheResponse(page);

            // when
            page.locator("#save-once").click();
            page.waitForCondition(() -> nextPage.get() != null);
            page.waitForTimeout(500);
            nextPage.get().resume();

            // then
            assertThat(page.locator("#saved-status")).hasText("Times saved: 1");
            savesAgain(page, 2);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"chromium", "firefox"})
    void givenAChannelThatIgnoredAClick_whenTheButtonIsClickedLater_thenItSaves(String engine) {
        try (Browser browser = launch(engine); Page page = open(browser)) {
            // given
            page.evaluate("""
                    Wicket.channelManager.schedule('busy|a', () => true);
                    Wicket.Event.subscribe('/ajax/call/init', (event, attrs) => { attrs.ch = 'busy|a'; });
                    """);
            page.locator("#save-once").click();
            page.waitForTimeout(100);

            // when
            page.evaluate("Wicket.channelManager.done('busy|a')");
            page.locator("#save-once").click();

            // then
            assertThat(page.locator("#saved-status")).hasText("Times saved: 1");
        }
    }

    // Planned in the page: the browser runs no script for the test while it waits for the next page
    private static void clickAgainAfterTheResponse(Page page) {
        page.evaluate("""
                let planned = false;
                Wicket.Event.subscribe('/ajax/call/done', () => {
                    if (planned) return;
                    planned = true;
                    for (const wait of [0, 20, 200]) {
                        setTimeout(() => document.getElementById('save-once').click(), wait);
                    }
                });
                """);
    }

    /** The page shown in the end is usable: another click is another save. */
    private static void savesAgain(Page page, int times) {
        page.unroute("**/*");
        page.locator("#save-once").click();
        assertThat(page.locator("#saved-status")).hasText("Times saved: " + times);
    }

    /** Holds back the first Ajax request, or the first page loaded after it, until the test lets it go. */
    private static AtomicReference<Route> hold(Page page, boolean ajax) {
        AtomicReference<Route> held = new AtomicReference<>();
        page.route("**/*", route -> {
            boolean matches = ajax
                    ? "true".equalsIgnoreCase(route.request().headers().get("wicket-ajax"))
                    : route.request().isNavigationRequest();
            if (!matches || !held.compareAndSet(null, route)) {
                route.resume();
            }
        });
        return held;
    }

    private static Browser launch(String engine) {
        if (!engine.equals("chromium")) {
            return playwright.firefox().launch();
        }
        BrowserType.LaunchOptions options = new BrowserType.LaunchOptions();
        String executable = System.getenv("BROWSER_EXECUTABLE");
        if (executable != null) {
            options.setExecutablePath(Path.of(executable));
        }
        return playwright.chromium().launch(options);
    }

    private Page open(Browser browser) {
        Page page = browser.newPage();
        page.navigate("http://localhost:" + port + "/status-controls");
        assertThat(page.locator("#saved-status")).hasText("Times saved: 0");
        return page;
    }
}
