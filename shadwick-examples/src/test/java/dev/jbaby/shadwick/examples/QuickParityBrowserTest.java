package dev.jbaby.shadwick.examples;

import com.deque.html.axecore.playwright.AxeBuilder;
import com.microsoft.playwright.*;
import com.microsoft.playwright.options.*;
import com.microsoft.playwright.assertions.LocatorAssertions;
import dev.jbaby.shadwick.Skin;
import org.apache.wicket.protocol.http.WebApplication;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * The Shadleaf parity increment in real browsers: the extra button sizes and touch hit area, the checkbox's mixed
 * state, the small confirmation dialog with an icon, the empty state without outline and explicitly sized icons.
 */
@Tag("browser")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class QuickParityBrowserTest {
    static Playwright playwright;
    static Browser chromium, firefox;
    @LocalServerPort int port;
    @Autowired WebApplication app;

    @BeforeAll static void start() throws Exception {
        Files.createDirectories(Path.of("target/quick-parity-screenshots"));
        playwright = Playwright.create();
        chromium = playwright.chromium().launch();
        firefox = playwright.firefox().launch();
    }
    @AfterAll static void stop() { playwright.close(); }
    @BeforeEach void markup() { app.getMarkupSettings().setStripWicketTags(true); }
    @AfterEach void restore() { app.getMarkupSettings().setStripWicketTags(false); }

    Browser browser(String engine) { return engine.equals("chromium") ? chromium : firefox; }
    String url(String route, String skin, String mode, String lang) {
        return "http://localhost:" + port + "/" + route + "?skin=" + skin + "&mode=" + mode + "&lang=" + lang;
    }
    void idle(Page p) { p.waitForCondition(() -> (Boolean) p.evaluate("Object.keys(Wicket.channelManager.channels).length===0")); }
    List<String> errors(Page p) {
        var result = new ArrayList<String>();
        p.onPageError(result::add);
        p.onConsoleMessage(m -> { if (m.type().equals("error")) result.add(m.text()); });
        return result;
    }
    void audit(Page p) {
        assertThat(p.evaluate("document.documentElement.scrollWidth <= innerWidth + 1")).as("No horizontal overflow").isEqualTo(true);
        assertThat(new AxeBuilder(p).withTags(List.of("wcag2a", "wcag2aa", "wcag21a", "wcag21aa", "wcag22aa")).analyze().getViolations()).isEmpty();
    }
    /** Waits for finite transitions (a dialog's opening fade) to finish, so screenshots and audits see the end state. */
    void settle(Page p) {
        p.waitForCondition(() -> (Boolean) p.evaluate("document.getAnimations().every(a => a.playState !== 'running' || a.effect?.getTiming().iterations === Infinity)"));
    }
    double number(Locator l, String script) { return ((Number) l.evaluate(script)).doubleValue(); }

    static Stream<Arguments> skins() {
        List<String> selected = Arrays.asList(System.getProperty("shadwick.browser.skins", "vega,lyra,nova,maia,mira,luma,rhea,sera,sketch,siva").split(","));
        return Stream.of("chromium", "firefox").flatMap(engine -> Arrays.stream(Skin.values())
                .map(skin -> skin.name().toLowerCase(Locale.ROOT)).filter(selected::contains)
                .flatMap(skin -> Stream.of(Arguments.of(engine, skin, "light", 1440), Arguments.of(engine, skin, "dark", 320))));
    }

    @ParameterizedTest @MethodSource("skins")
    void whenStatCardsRender_thenTheyShowTheFigureItsChangeAndTrend(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("stat-cards", skin, mode, "en-US"));
            String fontSize = "n => parseFloat(getComputedStyle(n).fontSize)";
            Locator revenue = p.locator("article.sw-stat-card").filter(new Locator.FilterOptions().setHasText("Revenue"));
            Locator customers = p.locator("article.sw-stat-card").filter(new Locator.FilterOptions().setHasText("New customers"));
            Locator response = p.locator("article.sw-stat-card").filter(new Locator.FilterOptions().setHasText("First response"));
            Locator value = revenue.locator(".sw-stat-card-value");
            assertThat(value).hasText("€48,250.50");
            assertThat(value).hasCSS("font-variant-numeric", "tabular-nums");
            assertThat(number(value, fontSize)).as("the figure is larger than its label").isGreaterThan(number(revenue.locator(".sw-stat-card-label"), fontSize));

            // The change: sign and icon in every case, the success colour for a good direction, destructive for a bad one
            Locator good = revenue.locator(".sw-stat-card-change");
            assertThat(good).hasText("+12.5%");
            assertThat(good.locator("svg")).isVisible();
            assertThat(good).hasAttribute("data-variant", "success");
            Locator bad = customers.locator(".sw-stat-card-change");
            assertThat(bad).hasText("-20%");
            assertThat(bad).hasAttribute("data-variant", "destructive");
            assertThat(response.locator(".sw-stat-card-change")).hasAttribute("data-variant", "destructive");
            String colours = "n => getComputedStyle(n).color + ' ' + getComputedStyle(n).backgroundColor";
            assertThat(bad.evaluate(colours)).as("a bad change looks different").isNotEqualTo(good.evaluate(colours));
            Locator flat = p.locator("article.sw-stat-card").filter(new Locator.FilterOptions().setHasText("Open tickets")).locator(".sw-stat-card-change");
            assertThat(flat).hasText("0%");
            assertThat(flat.locator("svg")).hasCount(0);
            assertThat(flat).hasAttribute("data-variant", "outline");
            assertThat(java.util.Set.of(good.evaluate(colours), bad.evaluate(colours), flat.evaluate(colours)))
                    .as("good, bad and no change look different").hasSize(3);
            // The badge shares the label's row at the header's end; the figure below it has the header's full width
            assertThat(number(good, "n => n.parentElement.querySelector('.sw-stat-card-value').getBoundingClientRect().top - n.getBoundingClientRect().bottom")).as("the badge is above the figure").isGreaterThanOrEqualTo(-1);
            assertThat(number(good, "n => Math.abs(n.parentElement.querySelector('.sw-stat-card-value').getBoundingClientRect().right - n.getBoundingClientRect().right)")).as("the badge ends with the figure's line").isLessThan(1.0);
            assertThat(number(value, "n => { const s = getComputedStyle(n.parentElement); return Math.abs(n.parentElement.clientWidth - parseFloat(s.paddingLeft) - parseFloat(s.paddingRight) - n.getBoundingClientRect().width); }")).as("the figure spans the header").isLessThan(1.0);
            assertThat(number(value, "n => n.getBoundingClientRect().height / parseFloat(getComputedStyle(n).lineHeight)")).as("the figure on one line").isLessThan(1.5);

            // Trend, hint and the tag's own link; a card with neither hint nor content has no footer
            assertThat(revenue.locator(".sw-sparkline svg").first()).isAttached();
            assertThat(number(revenue.locator(".sw-sparkline"), "n => n.getBoundingClientRect().width")).as("the trend spans the card").isGreaterThan(100);
            assertThat(customers.locator(".sw-sparkline")).hasCount(0);
            assertThat(revenue.locator(".sw-stat-card-footer")).containsText("vs. last month");
            assertThat(revenue.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("View report"))).isVisible();
            Locator openTickets = p.locator("article.sw-stat-card").filter(new Locator.FilterOptions().setHasText("Open tickets"));
            assertThat(openTickets.locator(".sw-stat-card-footer")).isHidden();
            assertThat(p.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Open tickets").setLevel(3))).isVisible();

            // One column on a phone, four on a desktop
            assertThat(number(p.locator("#dashboard-example .sw-grid"), "n => getComputedStyle(n).gridTemplateColumns.split(' ').length")).isEqualTo(width > 1000 ? 4.0 : 1.0);
            audit(p);
            p.locator("#dashboard-example").screenshot(new Locator.ScreenshotOptions().setPath(Path.of("target/stat-card-screenshots", engine + "-" + skin + "-" + width + ".png")));

            // Refreshing the figures over Ajax updates value, change and colour
            p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Refresh")).click();
            assertThat(value).hasText("€49,770.75");
            assertThat(customers.locator(".sw-stat-card-change")).hasText("+20.1%");
            assertThat(customers.locator(".sw-stat-card-change")).hasAttribute("data-variant", "success");
            idle(p);
            audit(p);
            assertThat(errors).isEmpty();
        }
    }

    /** The computed colour of a token, read through a probe element that is removed again before any audit. */
    String tokenColour(Page p, String token) {
        return (String) p.evaluate("t => { const d = document.createElement('div'); d.style.backgroundColor = 'var(' + t + ')';"
                + " document.body.append(d); const c = getComputedStyle(d).backgroundColor; d.remove(); return c; }", token);
    }

    @ParameterizedTest @MethodSource("skins")
    void whenAPanelCollapsibleRenders_thenItIsAMutedPanelWithAFullWidthTrigger(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("disclosure", skin, mode, "en-US"));
            Locator panel = p.getByTestId("panel-collapsible");
            Locator trigger = panel.locator("> summary");
            Locator label = trigger.locator("> span");
            Locator chevron = trigger.locator("> .sw-collapsible-icon");
            assertThat(panel).hasAttribute("data-variant", "panel");
            assertThat(trigger).hasAttribute("data-variant", "ghost");
            assertThat(panel).hasCSS("background-color", "rgba(0, 0, 0, 0)");
            assertThat(number(trigger, "n => Math.abs(n.getBoundingClientRect().width - n.parentElement.getBoundingClientRect().width)")).as("the trigger spans the panel").isLessThan(1.0);
            assertThat(number(trigger, "n => n.getBoundingClientRect().width")).as("a full-width trigger").isGreaterThan(width > 1000 ? 400.0 : 200.0);
            String padding = "n => parseFloat(getComputedStyle(n).paddingInlineEnd) + parseFloat(getComputedStyle(n).borderInlineEndWidth)";
            assertThat(number(chevron, "n => Math.abs(n.parentElement.getBoundingClientRect().right - n.getBoundingClientRect().right)"))
                    .as("the chevron at the end").isCloseTo(number(trigger, padding), org.assertj.core.data.Offset.offset(1.0));
            assertThat(number(label, "n => n.getBoundingClientRect().left - n.parentElement.getBoundingClientRect().left")).as("the label at the start").isLessThan(30.0);
            assertThat(chevron).hasCSS("rotate", "none");
            assertThat(panel.evaluate("n => getComputedStyle(n).borderTopLeftRadius")).as("trigger rounded like the panel")
                    .isEqualTo(trigger.evaluate("n => getComputedStyle(n).borderTopLeftRadius"));
            String muted = tokenColour(p, "--muted");
            audit(p);

            trigger.click();
            assertThat(panel).hasAttribute("open", "");
            assertThat(panel).hasCSS("background-color", muted);
            Locator content = panel.locator("> .sw-collapsible-content");
            assertThat(content).containsText("Shipped to Maya Chen");
            assertThat(number(content, "n => Math.abs(n.firstElementChild.getBoundingClientRect().left - n.parentElement.querySelector('summary > span').getBoundingClientRect().left)"))
                    .as("the content lines up with the label").isLessThan(0.5);
            assertThat(number(content, "n => parseFloat(getComputedStyle(n).paddingBottom)")).as("padded inside the panel").isGreaterThan(0);
            assertThat(number(content, "n => n.getBoundingClientRect().top - n.parentElement.querySelector('summary').getBoundingClientRect().bottom")).as("no gap above").isLessThan(1.0);
            assertThat(chevron).hasCSS("rotate", "180deg");
            settle(p);
            audit(p);
            panel.screenshot(new Locator.ScreenshotOptions().setPath(Path.of("target/quick-parity-screenshots", "panel-" + engine + "-" + skin + "-" + width + ".png")));

            // The default collapsible keeps its gap and no panel
            Locator plain = p.locator("#workspace-more");
            plain.locator("> summary").click();
            assertThat(plain).hasCSS("background-color", "rgba(0, 0, 0, 0)");
            assertThat(number(plain.locator("> .sw-collapsible-content"), "n => parseFloat(getComputedStyle(n).marginTop)")).isGreaterThan(0);
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void whenProgressBarsRender_thenTheyHaveTheSkinsHeightAndAMutedTrack(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("status-controls", skin, mode, "en-US"));
            double height = Map.of("vega", 6.0, "lyra", 4.0, "nova", 4.0, "maia", 12.0, "mira", 4.0, "luma", 12.0, "rhea", 8.0, "sera", 2.0, "sketch", 12.0, "siva", 12.0).get(skin);
            String track = tokenColour(p, skin.equals("sketch") ? "--background" : skin.equals("siva") ? "--card" : "--muted");
            for (Locator bar : List.of(p.getByRole(AriaRole.PROGRESSBAR, new Page.GetByRoleOptions().setName("Project progress")),
                    p.locator("meter").first())) {
                assertThat(number(bar, "n => n.getBoundingClientRect().height")).as(skin + " height").isEqualTo(height);
                assertThat(bar).hasCSS("background-color", track);
                assertThat(bar).hasCSS("box-shadow", "none");
            }
            Locator progress = p.getByRole(AriaRole.PROGRESSBAR, new Page.GetByRoleOptions().setName("Project progress"));
            assertThat(progress).hasCSS("color", tokenColour(p, "--primary"));
            if (List.of("sketch", "siva").contains(skin)) assertThat(progress).hasCSS("border-top-style", "solid");
            assertThat(p.getByRole(AriaRole.PROGRESSBAR, new Page.GetByRoleOptions().setName("Preparing files"))).hasCSS("background-color", track);
            audit(p);
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void whenCodeBlocksRender_thenTheyKeepWhitespaceScrollLongLinesAndCopy(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            if (engine.equals("chromium")) context.grantPermissions(List.of("clipboard-read", "clipboard-write"));
            var errors = errors(p);
            p.navigate(url("code-block", skin, mode, "en-US"));
            String muted = tokenColour(p, "--muted");
            Locator command = p.getByTestId("command");
            Locator commandText = command.locator("> pre.sw-code-block-content");
            assertThat(command).hasCSS("background-color", muted);
            assertThat(commandText).hasCSS("white-space", "pre");
            assertThat(commandText).hasAttribute("tabindex", "0");
            assertThat(commandText.evaluate("n => getComputedStyle(n).fontFamily")).asString().containsIgnoringCase("mono");

            // Whitespace kept; the language for a highlighter
            Locator snippet = p.getByTestId("snippet").locator("pre > code");
            assertThat(snippet).hasClass("language-java");
            assertThat((String) snippet.evaluate("n => n.textContent")).isEqualTo(CodeBlockPage.SNIPPET);

            // A long line scrolls inside the block, also with the keyboard; a wrapped block does not scroll
            Locator trace = p.getByTestId("trace").locator("> pre");
            assertThat(number(trace, "n => n.scrollWidth - n.clientWidth")).as("the trace scrolls").isGreaterThan(0);
            trace.focus();
            p.keyboard().press("ArrowRight");
            p.waitForCondition(() -> number(trace, "n => Math.abs(n.scrollLeft)") > 0);
            Locator log = p.getByTestId("log");
            assertThat(log).hasAttribute("data-wrap", "true");
            assertThat(number(log.locator("> pre"), "n => n.scrollWidth - n.clientWidth")).as("the log wraps").isLessThanOrEqualTo(0);

            // The copy button: shown by the script, in the top end corner, visible on hover and keyboard focus
            Locator copy = command.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Copy"));
            assertThat(copy).isVisible();
            assertThat(copy).hasCSS("opacity", "0");
            assertThat(number(copy, "n => n.parentElement.getBoundingClientRect().right - n.getBoundingClientRect().right")).as("at the end").isBetween(4.0, 12.0);
            assertThat(number(copy, "n => n.getBoundingClientRect().top - n.parentElement.getBoundingClientRect().top")).as("at the top").isBetween(4.0, 12.0);
            command.hover();
            assertThat(copy).hasCSS("opacity", "1");
            p.mouse().move(0, 0);
            commandText.focus();
            p.keyboard().press("Tab");
            assertThat(copy).isFocused();
            assertThat(copy).hasCSS("opacity", "1");
            assertThat(p.getByTestId("key").getByRole(AriaRole.BUTTON)).hasCount(0);
            // The keyboard focus opens the button's label tooltip from a timer: wait for it before the fade can settle
            assertThat(command.locator("> .sw-tooltip-content")).isVisible();
            settle(p);
            audit(p);

            // Copying: a check mark and an announcement for a moment, then back to the copy icon
            copy.click();
            assertThat(copy).hasAttribute("data-sw-copied", "true");
            assertThat(command.getByRole(AriaRole.STATUS)).hasText("Copied");
            assertThat(copy.locator(".sw-code-block-copied-icon")).isVisible();
            assertThat(copy.locator(".sw-code-block-copy-icon")).isHidden();
            if (engine.equals("chromium")) assertThat(p.evaluate("navigator.clipboard.readText()")).isEqualTo(CodeBlockPage.COMMAND);
            settle(p);
            audit(p);
            p.waitForCondition(() -> copy.getAttribute("data-sw-copied") == null);
            assertThat(command.getByRole(AriaRole.STATUS)).hasText("");
            assertThat(copy.locator(".sw-code-block-copy-icon")).isVisible();

            command.hover();
            p.locator("main").screenshot(new Locator.ScreenshotOptions().setPath(Path.of("target/quick-parity-screenshots", "code-block-" + engine + "-" + skin + "-" + width + ".png")));

            // Your own <pre>: the same look, no button
            Locator own = p.getByTestId("own");
            assertThat(own).hasClass("sw-code-block sw-code-block-content");
            assertThat(own).hasCSS("background-color", muted);
            assertThat(own).hasAttribute("tabindex", "0");

            // Right to left: the button moves to the other corner
            p.locator("main").evaluate("n => n.dir = 'rtl'");
            assertThat(number(copy, "n => n.getBoundingClientRect().left - n.parentElement.getBoundingClientRect().left")).as("at the end in RTL").isBetween(4.0, 12.0);
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @ValueSource(strings = {"chromium", "firefox"})
    void givenNoScriptOrClipboard_whenCodeBlocksRender_thenTheyShowNoCopyButton(String engine) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 900).setJavaScriptEnabled(false));
             var p = context.newPage()) {
            p.navigate(url("code-block", "vega", "light", "en-US"));
            assertThat(p.getByTestId("command").locator(".sw-code-block-copy")).isHidden();
            assertThat(p.getByTestId("command").locator("pre")).hasText(CodeBlockPage.COMMAND);
        }
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 900));
             var p = context.newPage()) {
            var errors = errors(p);
            p.addInitScript("Object.defineProperty(Navigator.prototype, 'clipboard', {get: () => undefined, configurable: true});");
            p.navigate(url("code-block", "vega", "light", "en-US"));
            assertThat((Boolean) p.evaluate("navigator.clipboard === undefined")).isTrue();
            assertThat(p.getByTestId("command").locator(".sw-code-block-copy")).hasAttribute("hidden", "");
            assertThat(p.getByTestId("command").locator(".sw-code-block-copy")).isHidden();
            audit(p);
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void whenItemsRender_thenTheyLayOutMediaContentAndActions(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("items", skin, mode, "en-US"));
            String muted = tokenColour(p, "--muted");
            String transparent = "rgba(0, 0, 0, 0)";

            // Variants: no border, a border, a muted background
            assertThat(p.getByTestId("variant-default")).hasCSS("border-top-color", transparent);
            assertThat(p.getByTestId("variant-default")).hasCSS("background-color", transparent);
            assertThat(p.getByTestId("variant-outline").evaluate("n => getComputedStyle(n).borderTopColor")).isNotEqualTo(transparent);
            assertThat(p.getByTestId("variant-muted").evaluate("n => getComputedStyle(n).backgroundColor")).isNotEqualTo(transparent);

            // Sizes: less padding from default to small to extra small
            String padding = "n => parseFloat(getComputedStyle(n).paddingTop)";
            double standard = number(p.getByTestId("size-default"), padding), small = number(p.getByTestId("size-sm"), padding),
                    extraSmall = number(p.getByTestId("size-xs"), padding);
            assertThat(small).as("small padding").isLessThanOrEqualTo(standard);
            assertThat(extraSmall).as("extra small padding").isLessThanOrEqualTo(small).isLessThan(standard);

            // A setting: the icon beside the title (there is a description), the action at the end
            Locator setting = p.getByTestId("two-factor");
            Locator media = setting.locator("> .sw-item-media"), title = setting.locator(".sw-item-title"), actions = setting.locator("> .sw-item-actions");
            assertThat(media).hasAttribute("data-variant", "icon");
            assertThat(media).hasCSS("align-self", "flex-start");
            assertThat(number(media, "n => Math.abs(n.getBoundingClientRect().top - n.parentElement.querySelector('.sw-item-title').getBoundingClientRect().top)")).as("icon at the title").isLessThan(6.0);
            assertThat(number(actions, "n => { const i = n.parentElement, s = getComputedStyle(i); return i.getBoundingClientRect().right - parseFloat(s.paddingRight) - parseFloat(s.borderRightWidth) - n.getBoundingClientRect().right; }")).as("actions at the end").isBetween(-0.5, 0.5);
            assertThat(number(title, "n => parseFloat(getComputedStyle(n).fontWeight) - parseFloat(getComputedStyle(n.parentElement.querySelector('.sw-item-description')).fontWeight)")).as("title heavier than the description").isGreaterThan(0);

            // A long description stops after two lines
            Locator clamped = p.getByTestId("notifications").locator(".sw-item-description").nth(1);
            assertThat(number(clamped, "n => n.scrollHeight - n.clientHeight")).as("clamped").isGreaterThan(0);
            assertThat(number(clamped, "n => n.getBoundingClientRect().height / parseFloat(getComputedStyle(n).lineHeight)")).as("two lines").isLessThanOrEqualTo(2.05);
            assertThat(p.getByTestId("notifications").locator("li[aria-hidden='true'] > .sw-item-separator")).hasCount(2);
            assertThat(p.getByTestId("notifications").getByRole(AriaRole.LISTITEM)).hasCount(3);

            // The grid: several columns on a desktop, one on a phone; the picture fills the header
            Locator grid = p.getByTestId("gallery").locator("> .sw-item-group");
            double columns = number(grid, "n => getComputedStyle(n).gridTemplateColumns.split(' ').length");
            if (width > 1000) assertThat(columns).as("columns").isGreaterThan(1);
            else assertThat(columns).as("columns").isEqualTo(1);
            Locator cover = p.getByTestId("gallery").locator(".sw-item-header > img").first();
            assertThat(number(cover, "n => Math.abs(n.getBoundingClientRect().width - n.parentElement.getBoundingClientRect().width)")).as("picture width").isLessThan(1.0);

            // Your own markup
            Locator own = p.getByTestId("own").locator("> li");
            assertThat(own).hasClass("sw-item");
            assertThat(own.evaluate("n => getComputedStyle(n).backgroundColor")).isNotEqualTo(transparent);
            assertThat(p.getByTestId("own")).hasAttribute("role", "list");

            // A link item: the keyboard focus rings the item, the pointer tints it
            Locator team = p.getByTestId("team");
            Locator ada = team.locator("> ul > li.sw-item").first();
            assertThat(ada).hasCSS("background-color", skin.equals("siva") ? tokenColour(p, "--card") : transparent);
            setting.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Enable")).focus();
            p.keyboard().press("Tab");
            assertThat(team.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Ada Lovelace"))).isFocused();
            assertThat(ada.evaluate("n => getComputedStyle(n).boxShadow")).asString().isNotEqualTo("none");
            settle(p);
            audit(p);
            p.keyboard().press("Tab");
            assertThat(team.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Message")).first()).isFocused();
            assertThat(ada).hasCSS("box-shadow", "none");
            ada.hover();
            assertThat(ada).hasCSS("background-color", muted);
            p.locator("main").screenshot(new Locator.ScreenshotOptions().setPath(Path.of("target/quick-parity-screenshots", "items-" + engine + "-" + skin + "-" + width + ".png")));

            // Actions run on their own; the setting's action updates the status
            team.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Message")).nth(1).click();
            assertThat(p.locator(".sw-toast").filter(new Locator.FilterOptions().setHasText("Message to Grace Hopper"))).isVisible();
            assertThat(p).not().hasURL(Pattern.compile("person="));
            setting.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Enable")).click();
            assertThat(p.getByTestId("setting-status")).hasText("Two-factor authentication is on.");
            idle(p);

            // An Ajax link item: a click anywhere on the row opens it
            Locator invoice = p.getByTestId("notifications").locator("> ul > li.sw-item").nth(1);
            invoice.evaluate("n => n.scrollIntoView({block: 'center'})");
            var box = invoice.locator(".sw-item-description").boundingBox();
            p.mouse().click(box.x + 8, box.y + box.height / 2);
            assertThat(p.locator(".sw-toast").filter(new Locator.FilterOptions().setHasText("Opened: Invoice paid"))).isVisible();
            idle(p);

            // Right to left: actions at the start
            p.locator("main").evaluate("n => n.dir = 'rtl'");
            assertThat(number(actions, "n => { const i = n.parentElement, s = getComputedStyle(i); return n.getBoundingClientRect().left - i.getBoundingClientRect().left - parseFloat(s.paddingLeft) - parseFloat(s.borderLeftWidth); }")).as("actions at the end in RTL").isBetween(-0.5, 0.5);
            p.locator("main").evaluate("n => n.dir = ''");

            // Forced colours: the focused link item gets an outline instead of the ring
            if (engine.equals("chromium")) {
                p.emulateMedia(new Page.EmulateMediaOptions().setForcedColors(ForcedColors.ACTIVE));
                setting.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Enable")).focus();
                p.keyboard().press("Tab");
                assertThat(ada).hasCSS("outline-style", "solid");
                p.emulateMedia(new Page.EmulateMediaOptions().setForcedColors(ForcedColors.NONE));
            }

            // A click on the row, not on its title, follows the page link
            ada.evaluate("n => n.scrollIntoView({block: 'center'})");
            var row = ada.locator(".sw-item-description").boundingBox();
            p.mouse().click(row.x + 8, row.y + row.height / 2);
            assertThat(p).hasURL(Pattern.compile("person=ada"));
            assertThat(p.getByTestId("selected")).hasText("Showing Ada Lovelace");
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @ValueSource(strings = {"chromium", "firefox"})
    void givenNoScript_whenAnItemLinkIsFollowed_thenItNavigates(String engine) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 900).setJavaScriptEnabled(false));
             var p = context.newPage()) {
            p.navigate(url("items", "vega", "light", "en-US"));
            assertThat(p.getByTestId("empty")).containsText("No one yet");
            p.getByTestId("team").getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Grace Hopper")).click();
            assertThat(p).hasURL(Pattern.compile("person=grace"));
            assertThat(p.getByTestId("selected")).hasText("Showing Grace Hopper");
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void whenMessagesAreSentInAThreadAndAChat_thenTurnsPendingRepliesAndTheComposerWork(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("messages", skin, mode, "en-US"));
            String transparent = "rgba(0, 0, 0, 0)";
            String end = "n => { const l = n.closest('.sw-message-list').getBoundingClientRect(), b = n.getBoundingClientRect(); return l.right - b.right; }";
            String start = "n => { const l = n.closest('.sw-message-list').getBoundingClientRect(), b = n.getBoundingClientRect(); return b.left - l.left; }";

            // A thread: every message at the start, an avatar beside it, the text without a bubble
            Locator comments = p.getByTestId("comments");
            assertThat(comments.locator("ol.sw-message-list > li.sw-message")).hasCount(3);
            Locator mine = comments.locator("li.sw-message[data-mine]");
            assertThat(mine.locator("> .sw-message-avatar")).isVisible();
            assertThat(mine.locator(".sw-message-content")).hasCSS("background-color", transparent);
            assertThat(number(mine.locator(".sw-message-content"), start)).as("my comment at the start").isGreaterThan(0).isLessThan(60);
            assertThat(comments.locator(".sw-message-time").first()).hasAttribute("datetime", "2026-11-30T08:12Z");
            assertThat(number(comments.locator(".sw-message-content").nth(1), "n => n.getClientRects().length > 0 ? n.innerText.split('\\n').length : 0")).as("line break kept").isEqualTo(2);

            // A chat: the assistant's bubble at the start in the muted colour
            Locator chat = p.getByTestId("conversation");
            Locator greeting = chat.locator("li.sw-message").first().locator(".sw-message-content");
            assertThat(greeting).hasCSS("background-color", tokenColour(p, "--muted"));
            assertThat(number(greeting, start)).as("assistant at the start").isGreaterThan(0).isLessThan(60);

            // The comment box: Enter adds a line, Ctrl+Enter sends; the box empties and keeps the focus, my own comment isn't announced
            Locator reply = p.getByTestId("reply").locator("textarea");
            assertThat(reply).hasAccessibleName("Message");
            reply.click();
            reply.pressSequentially("Line one");
            p.keyboard().press("Enter");
            reply.pressSequentially("line two");
            assertThat(reply).hasValue("Line one\nline two");
            p.keyboard().press("Control+Enter");
            assertThat(comments.locator("li.sw-message")).hasCount(4);
            assertThat(comments.locator("li.sw-message").last().locator(".sw-message-content")).hasText("Line one\nline two");
            assertThat(p.getByTestId("reply").locator("textarea")).hasValue("");
            assertThat(p.getByTestId("reply").locator("textarea")).isFocused();
            idle(p);
            assertThat(comments.locator(".sw-message-list-status")).hasText("");

            // A blank comment is refused with a reason; so is one with a password, which the box keeps as typed
            reply = p.getByTestId("reply").locator("textarea");
            p.keyboard().press("Control+Enter");
            assertThat(p.getByTestId("reply").locator(".sw-field-error")).hasText("Write a message first.");
            assertThat(reply).hasAttribute("aria-invalid", "true");
            assertThat(reply).isFocused();
            idle(p);
            reply.pressSequentially("The new password: hunter22");
            p.keyboard().press("Control+Enter");
            assertThat(p.getByTestId("reply").locator(".sw-field-error")).hasText("Don’t post passwords in comments. Send them through the password manager.");
            assertThat(reply).hasAccessibleDescription(Pattern.compile("Don’t post passwords in comments"));
            assertThat(reply).hasValue("The new password: hunter22");
            assertThat(reply).isFocused();
            assertThat(comments.locator("li.sw-message")).hasCount(4);
            idle(p);
            settle(p);
            audit(p);
            p.getByTestId("reply").screenshot(new Locator.ScreenshotOptions().setPath(Path.of("target/quick-parity-screenshots", "message-refused-" + engine + "-" + skin + "-" + width + ".png")));
            reply.fill("I sent them the new password through the password manager.");
            p.keyboard().press("Control+Enter");
            assertThat(comments.locator("li.sw-message")).hasCount(5);
            assertThat(p.getByTestId("reply").locator("textarea")).not().hasAttribute("aria-invalid", "true");
            assertThat(p.getByTestId("reply").locator(".sw-field-error")).isHidden();
            idle(p);

            // Ask the assistant: Enter sends, my bubble at the end in the primary colour, a pending turn, then the answer
            Locator ask = p.getByTestId("ask").locator("textarea");
            assertThat(ask).hasAccessibleName("Ask the assistant");
            ask.click();
            ask.pressSequentially("How do I reset a password?");
            p.keyboard().press("Enter");
            Locator question = chat.locator("li.sw-message[data-mine]").last();
            assertThat(question.locator(".sw-message-content")).hasText("How do I reset a password?");
            assertThat(question.locator(".sw-message-content")).hasCSS("background-color", tokenColour(p, "--primary"));
            assertThat(question.locator("> .sw-message-avatar")).isHidden();
            assertThat(number(question.locator(".sw-message-content"), end)).as("my message at the end").isBetween(-0.5, 0.5);
            assertThat(chat.locator("li[data-sw-pending]")).isVisible();
            assertThat(chat.locator("li[data-sw-pending] .sw-lazy-load-status")).hasText("Writing a reply…");
            Locator answer = chat.locator("li.sw-message").filter(new Locator.FilterOptions().setHasText("Send reset link"));
            assertThat(answer).isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(10_000));
            assertThat(chat.locator("li[data-sw-pending]")).hasCount(0);
            assertThat(chat.locator(".sw-message-list-status")).hasText(Pattern.compile("^Assistant: Open the customer.s profile"));
            assertThat(chat.locator(".sw-message-list-status")).not().containsText("How do I reset");
            assertThat(answer.locator(".sw-message-sources").getByRole(AriaRole.LINK)).hasCount(2);
            // A source without a link is text, in the links' colour, its text in line with theirs
            Locator handbook = answer.locator(".sw-message-sources-list li").nth(2);
            Locator profiles = answer.locator(".sw-message-sources-list li").nth(1).getByRole(AriaRole.LINK);
            assertThat(handbook).hasText("Support handbook, section 4.2");
            assertThat(handbook.locator("a")).hasCount(0);
            assertThat(handbook.locator("span")).hasCSS("color", (String) profiles.evaluate("n => getComputedStyle(n).color"));
            assertThat(handbook.locator("span")).hasCSS("text-decoration-line", "none");
            String middle = "n => { const r = n.getBoundingClientRect(); return (r.top + r.bottom) / 2; }";
            if (Math.abs(number(handbook, "n => n.getBoundingClientRect().top") - number(profiles, "n => n.getBoundingClientRect().top")) < 2)
                assertThat(number(handbook.locator("span"), middle)).as("in line with the links").isCloseTo(number(profiles, middle), within(0.5));
            assertThat(number(answer, "n => { const b = n.closest('.ex-chat').getBoundingClientRect(), r = n.getBoundingClientRect(); return r.top >= b.top - 1 && r.bottom <= b.bottom + 1 ? 1 : 0; }")).as("answer scrolled into view").isEqualTo(1);
            assertThat(p.getByTestId("ask").locator("textarea")).isFocused();
            idle(p);
            settle(p);
            audit(p);
            p.locator("main").screenshot(new Locator.ScreenshotOptions().setPath(Path.of("target/quick-parity-screenshots", "messages-" + engine + "-" + skin + "-" + width + ".png")));

            // A failed answer: the error colours and a retry that works
            ask = p.getByTestId("ask").locator("textarea");
            ask.fill("Please fail");
            ask.press("Enter");
            Locator failed = chat.locator("li.sw-message[data-variant='error']");
            assertThat(failed).isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(10_000));
            assertThat(failed.locator(".sw-message-content")).hasCSS("background-color", tokenColour(p, "--error-bg"));
            assertThat(chat.locator(".sw-message-list-status")).hasText(Pattern.compile("^Assistant: Error: I couldn.t reach"));
            idle(p);
            failed.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Try again")).click();
            assertThat(chat.locator("li.sw-message[data-variant='error']")).hasCount(0, new LocatorAssertions.HasCountOptions().setTimeout(10_000));
            assertThat(chat.locator("li.sw-message").filter(new Locator.FilterOptions().setHasText("Send reset link"))).hasCount(2, new LocatorAssertions.HasCountOptions().setTimeout(10_000));
            idle(p);

            // Right to left: my bubble at the left end
            p.locator("main").evaluate("n => n.dir = 'rtl'");
            assertThat(number(question.locator(".sw-message-content"), start)).as("my message at the end in RTL").isBetween(-0.5, 0.5);
            p.locator("main").evaluate("n => n.dir = ''");

            // Forced colours: bubbles keep an outline
            if (engine.equals("chromium")) {
                p.emulateMedia(new Page.EmulateMediaOptions().setForcedColors(ForcedColors.ACTIVE));
                assertThat(greeting).hasCSS("border-top-style", "solid");
                p.emulateMedia(new Page.EmulateMediaOptions().setForcedColors(ForcedColors.NONE));
            }
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @ValueSource(strings = {"chromium", "firefox"})
    void givenNoScript_whenACommentIsPosted_thenItShowsAfterTheReload(String engine) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 900).setJavaScriptEnabled(false));
             var p = context.newPage()) {
            p.navigate(url("messages", "vega", "light", "en-US"));
            p.getByTestId("reply").locator("textarea").fill("Sent without script");
            p.getByTestId("reply").getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Send")).click();
            assertThat(p.getByTestId("comments").locator("li.sw-message").last().locator(".sw-message-content")).hasText("Sent without script");
            assertThat(p.getByTestId("reply").locator("textarea")).hasValue("");
        }
    }

    @ParameterizedTest @ValueSource(strings = {"chromium", "firefox"})
    void givenNoScript_whenACommentIsRefused_thenThePageShowsItsTextAndTheReason(String engine) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 900).setJavaScriptEnabled(false));
             var p = context.newPage()) {
            p.navigate(url("messages", "vega", "light", "en-US"));
            p.getByTestId("reply").locator("textarea").fill("Password: hunter22");
            p.getByTestId("reply").getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Send")).click();
            assertThat(p.getByTestId("reply").locator(".sw-field-error")).hasText("Don’t post passwords in comments. Send them through the password manager.");
            assertThat(p.getByTestId("reply").locator("textarea")).hasValue("Password: hunter22");
            assertThat(p.getByTestId("comments").locator("li.sw-message")).hasCount(3);
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void whenFiltersAreChosen_thenChipsShowCountsAndALinkFilterPutsTheChoiceInTheAddress(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("workflow", skin, mode, "en-US"));
            String muted = tokenColour(p, "--muted-foreground");

            // The radio filter's counts are part of each chip's name; quieter than the text, except on the chosen chip
            Locator inbox = p.getByRole(AriaRole.RADIOGROUP, new Page.GetByRoleOptions().setName("Ticket status"));
            assertThat(inbox.getByRole(AriaRole.RADIO, new Locator.GetByRoleOptions().setName("All 4").setExact(true))).isChecked();
            assertThat(inbox.getByRole(AriaRole.RADIO, new Locator.GetByRoleOptions().setName("Open 2").setExact(true))).not().isChecked();
            Locator radioAll = inbox.locator("label.sw-toggle").first();
            Locator radioOpen = inbox.locator("label.sw-toggle").nth(1);
            assertThat(radioOpen.locator(".sw-filter-count")).hasCSS("color", muted);
            assertThat(radioAll.locator(".sw-filter-count")).hasCSS("color", (String) radioAll.evaluate("n => getComputedStyle(n).color"));

            // The link filter: a named navigation of links, the chosen one current and drawn as the chosen radio chip;
            // with no choice in the address it shows its default, Open, and its link leaves the parameter out
            Locator queue = p.getByRole(AriaRole.NAVIGATION, new Page.GetByRoleOptions().setName("Queue"));
            Locator all = queue.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("All 4").setExact(true));
            Locator open = queue.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Open 2").setExact(true));
            Locator closed = queue.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Closed 1").setExact(true));
            assertThat(queue.getByRole(AriaRole.LINK)).hasCount(4);
            assertThat(open).hasAttribute("aria-current", "page");
            assertThat(all).not().hasAttribute("aria-current", "page");
            assertThat(open).not().hasAttribute("href", Pattern.compile("[?&]queue"));
            assertThat(all).hasAttribute("href", Pattern.compile("[?&]queue(&|$)"));
            for (String property : List.of("background-color", "color", "border-top-color", "border-radius", "height", "text-decoration-line")) {
                assertThat(open).hasCSS(property, (String) radioAll.evaluate("(n, p) => getComputedStyle(n).getPropertyValue(p)", property));
                assertThat(all).hasCSS(property, (String) radioOpen.evaluate("(n, p) => getComputedStyle(n).getPropertyValue(p)", property));
            }
            assertThat(all.locator(".sw-filter-count")).hasCSS("color", muted);
            assertThat(p.getByTestId("queue").locator("li")).hasCount(2);
            assertThat(p.locator("[style]")).hasCount(0);
            settle(p);
            audit(p);

            // The keyboard focus rings a link chip as it rings a radio chip
            inbox.getByRole(AriaRole.RADIO).first().focus();
            // The arrow keys choose (over Ajax): away and back to "All"
            p.keyboard().press("ArrowRight");
            idle(p);
            p.keyboard().press("ArrowLeft");
            idle(p);
            assertThat(inbox.getByRole(AriaRole.RADIO).first()).isFocused();
            String ring = (String) radioAll.evaluate("n => getComputedStyle(n).boxShadow + '|' + getComputedStyle(n).outlineStyle");
            p.getByTestId("queue-filter").evaluate("n => n.previousElementSibling.tabIndex = -1");
            p.getByTestId("queue-filter").evaluate("n => n.previousElementSibling.focus()");
            p.keyboard().press("Tab");
            assertThat(all).isFocused();
            p.keyboard().press("Tab");
            assertThat(open).isFocused();
            assertThat(open.evaluate("n => getComputedStyle(n).boxShadow + '|' + getComputedStyle(n).outlineStyle")).isEqualTo(ring);
            assertThat(ring).isNotEqualTo("none|none");
            p.getByTestId("queue-filter").evaluate("n => n.previousElementSibling.removeAttribute('tabindex')");

            // Following a link puts the choice in the address, keeping the page's other parameters
            closed.click();
            assertThat(p).hasURL(Pattern.compile("[?&]queue=CLOSED(&|$)"));
            assertThat(p).hasURL(Pattern.compile("[?&]skin=" + skin + "(&|$)"));
            assertThat(closed).hasAttribute("aria-current", "page");
            assertThat(open).not().hasAttribute("aria-current", "page");
            assertThat(p.getByTestId("queue").locator("li")).hasCount(1);
            assertThat(closed.locator(".sw-filter-count")).hasCSS("color", (String) closed.evaluate("n => getComputedStyle(n).color"));
            settle(p);
            audit(p);
            p.getByTestId("queue-filter").screenshot(new Locator.ScreenshotOptions().setPath(Path.of("target/quick-parity-screenshots", "link-filter-" + engine + "-" + skin + "-" + width + ".png")));

            // Back returns to the list before
            p.goBack();
            assertThat(open).hasAttribute("aria-current", "page");
            assertThat(p.getByTestId("queue").locator("li")).hasCount(2);

            // "All" puts an empty choice in the address; the default's link takes it out again
            all.click();
            assertThat(p).hasURL(Pattern.compile("[?&]queue(&|$)"));
            assertThat(all).hasAttribute("aria-current", "page");
            assertThat(p.getByTestId("queue").locator("li")).hasCount(4);
            open.click();
            assertThat(p).not().hasURL(Pattern.compile("[?&]queue"));
            assertThat(p).hasURL(Pattern.compile("[?&]skin=" + skin + "(&|$)"));
            assertThat(open).hasAttribute("aria-current", "page");
            assertThat(p.getByTestId("queue").locator("li")).hasCount(2);

            // Right to left: the chips start at the right
            p.locator("main").evaluate("n => n.dir = 'rtl'");
            assertThat(number(all, "n => n.getBoundingClientRect().left")).isGreaterThan(number(open, "n => n.getBoundingClientRect().left"));
            p.locator("main").evaluate("n => n.dir = ''");

            // Forced colours: the current link takes the highlight colours, as the chosen radio chip does
            if (engine.equals("chromium")) {
                p.emulateMedia(new Page.EmulateMediaOptions().setForcedColors(ForcedColors.ACTIVE));
                assertThat(open).hasCSS("background-color", (String) radioAll.evaluate("n => getComputedStyle(n).backgroundColor"));
                assertThat(open).not().hasCSS("background-color", (String) all.evaluate("n => getComputedStyle(n).backgroundColor"));
                p.emulateMedia(new Page.EmulateMediaOptions().setForcedColors(ForcedColors.NONE));
            }
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @ValueSource(strings = {"chromium", "firefox"})
    void givenNoScript_whenALinkFilterIsChosen_thenItFilters(String engine) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 900).setJavaScriptEnabled(false));
             var p = context.newPage()) {
            p.navigate(url("workflow", "vega", "light", "en-US"));
            Locator queue = p.getByRole(AriaRole.NAVIGATION, new Page.GetByRoleOptions().setName("Queue"));
            queue.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Closed 1").setExact(true)).click();
            assertThat(p).hasURL(Pattern.compile("[?&]queue=CLOSED(&|$)"));
            assertThat(queue.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Closed 1").setExact(true)))
                    .hasAttribute("aria-current", "page");
            assertThat(p.getByTestId("queue").locator("li")).hasCount(1);
            assertThat(p.getByTestId("queue")).containsText("Login page in German");
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void whenTheSignInPageIsUsed_thenItSignsInShowsAFailureAndOffersItsOptions(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 900).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            // A public page outside the showcase: the skin comes from the session, the mode as SwModeToggle stores it
            p.addInitScript("localStorage.setItem('shadwick-mode', '" + mode + "')");
            var errors = errors(p);
            p.navigate(url("components", skin, mode, "en-US"));
            p.navigate("http://localhost:" + port + "/recipes/sign-in");
            assertThat(p.locator("link[rel=stylesheet]").first()).hasAttribute("href", Pattern.compile("/css/shadwick-" + skin + "[-.]"));
            assertThat((Boolean) p.evaluate("document.documentElement.classList.contains('dark')")).isEqualTo(mode.equals("dark"));

            Locator form = p.locator("form.sw-login-form");
            Locator email = p.getByLabel("Email");
            Locator password = p.getByLabel("Password", new Page.GetByLabelOptions().setExact(true));
            Locator signIn = p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign in"));
            Locator forgot = p.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Forgot your password?"));
            assertThat(p.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setLevel(1))).hasText("Sign in to Lantern");
            assertThat(email).hasAttribute("autocomplete", "username");
            assertThat(password).hasAttribute("autocomplete", "current-password");
            assertThat(p.getByRole(AriaRole.CHECKBOX, new Page.GetByRoleOptions().setName("Remember me"))).not().isChecked();
            assertThat(forgot).hasAttribute("data-variant", "link");
            // The button spans the form; the link sits at the end of the options row
            assertThat(number(signIn, "n => n.getBoundingClientRect().width")).isCloseTo(number(form, "n => n.getBoundingClientRect().width"), org.assertj.core.data.Offset.offset(1.0));
            assertThat(number(forgot, "n => n.getBoundingClientRect().right")).isCloseTo(number(form, "n => n.getBoundingClientRect().right"), org.assertj.core.data.Offset.offset(1.0));
            assertThat(p.locator("[style]")).hasCount(0);
            settle(p);
            audit(p);

            // Empty fields aren't tried: each shows its own error
            signIn.click();
            idle(p);
            assertThat(email).hasAttribute("aria-invalid", "true");
            assertThat(password).hasAttribute("aria-invalid", "true");
            assertThat(p.getByRole(AriaRole.ALERT)).hasCount(0);

            // A wrong password: an alert that doesn't say which field was wrong, the password emptied and focused
            email.fill("ada@example.com");
            password.fill("wrong");
            password.press("Enter");
            idle(p);
            Locator alert = form.getByRole(AriaRole.ALERT);
            assertThat(alert).hasText("Wrong username or password.");
            assertThat(alert).hasAttribute("data-variant", "destructive");
            assertThat(password).hasValue("");
            assertThat(password).isFocused();
            assertThat(email).hasValue("ada@example.com");
            assertThat(p.locator("[style]")).hasCount(0);
            settle(p);
            audit(p);
            p.locator("main").screenshot(new Locator.ScreenshotOptions().setPath(Path.of("target/quick-parity-screenshots", "sign-in-" + engine + "-" + skin + "-" + width + ".png")));

            // Right to left: the link at the other end
            p.locator("main").evaluate("n => n.dir = 'rtl'");
            assertThat(number(forgot, "n => n.getBoundingClientRect().left")).isCloseTo(number(form, "n => n.getBoundingClientRect().left"), org.assertj.core.data.Offset.offset(1.0));
            p.locator("main").evaluate("n => n.dir = ''");

            // The link leads to the reset page and back
            forgot.click();
            assertThat(p).hasURL(Pattern.compile("/recipes/sign-in/reset-password"));
            audit(p);
            p.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Back to sign in")).click();
            assertThat(p).hasURL(Pattern.compile("/recipes/sign-in"));

            // The right password signs in and goes on, here to the home page
            p.getByLabel("Email").fill("ada@example.com");
            p.getByLabel("Password", new Page.GetByLabelOptions().setExact(true)).fill("lantern");
            p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign in")).click();
            assertThat(p).not().hasURL(Pattern.compile("/recipes/sign-in"));
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @ValueSource(strings = {"chromium", "firefox"})
    void givenNoScript_whenTheSignInFormIsSubmitted_thenItSignsIn(String engine) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 900).setJavaScriptEnabled(false));
             var p = context.newPage()) {
            p.navigate("http://localhost:" + port + "/recipes/sign-in");
            p.getByLabel("Email").fill("ada@example.com");
            p.getByLabel("Password", new Page.GetByLabelOptions().setExact(true)).fill("wrong");
            p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign in")).click();
            assertThat(p.getByRole(AriaRole.ALERT)).hasText("Wrong username or password.");
            assertThat(p.getByLabel("Password", new Page.GetByLabelOptions().setExact(true))).hasValue("");

            p.getByLabel("Password", new Page.GetByLabelOptions().setExact(true)).fill("lantern");
            p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign in")).click();
            assertThat(p).not().hasURL(Pattern.compile("/recipes/sign-in"));
        }
    }

    /** Opens an error page by a navigation and returns its HTTP status. */
    int errorPage(Page p, Runnable navigation) {
        return p.waitForResponse(r -> r.request().isNavigationRequest() && r.status() >= 400, navigation).status();
    }

    void assertErrorPage(Page p, String title, String home) {
        assertThat(p).hasTitle(title);
        assertThat(p.locator("main.sw-error-page")).hasCSS("display", "grid");
        assertThat(p.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setLevel(1))).hasText(title);
        assertThat(p.locator("main .sw-empty-media svg")).isVisible();
        assertThat(p.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName(home))).hasClass("sw-button");
    }

    @ParameterizedTest @MethodSource("skins")
    void whenErrorPagesAreRequested_thenTheyAnswerWithTheirStatusInTheSkinModeAndLanguage(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 900));
             var p = context.newPage()) {
            // The error pages follow the visitor's mode as SwModeToggle stores it in the browser (the showcase keeps
            // its own in the session); Firefox ignores an emulated colour scheme, so store it as the toggle would
            p.addInitScript("localStorage.setItem('shadwick-mode', '" + mode + "')");
            var errors = errors(p);
            p.navigate(url("error-pages", skin, mode, "en-US"));

            // An action the visitor may not take: 403, the page in the visitor's skin and mode
            assertThat(errorPage(p, () -> p.getByTestId("denied").click())).isEqualTo(403);
            assertErrorPage(p, "Access denied", "Go to the home page");
            assertThat(p.locator("html")).hasAttribute("lang", "en-US");
            assertThat((Boolean) p.evaluate("document.documentElement.classList.contains('dark')")).isEqualTo(mode.equals("dark"));
            assertThat(p.locator("link[rel=stylesheet]").first()).hasAttribute("href", java.util.regex.Pattern.compile("/css/shadwick-" + skin + "[-.]"));
            assertThat(p.locator("[style]")).hasCount(0);
            settle(p);
            audit(p);
            p.locator("body").screenshot(new Locator.ScreenshotOptions().setPath(Path.of("target/quick-parity-screenshots", "error-page-" + engine + "-" + skin + "-" + width + ".png")));

            // An expired page: 410
            p.navigate(url("error-pages", skin, mode, "en-US"));
            assertThat(errorPage(p, () -> p.getByTestId("expired").click())).isEqualTo(410);
            assertErrorPage(p, "Page expired", "Go to the home page");

            // An address nothing answers: the servlet container's 404, mapped to Shadwick's page with its stylesheet
            p.navigate(url("error-pages", skin, mode, "en-US"));
            assertThat(errorPage(p, () -> p.getByTestId("missing").click())).isEqualTo(404);
            assertErrorPage(p, "Page not found", "Go to the home page");
            settle(p);
            audit(p);

            // The internal error page (a preview: development mode shows Wicket's exception page instead): 500
            p.navigate(url("error-pages", skin, mode, "en-US"));
            assertThat(errorPage(p, () -> p.getByTestId("internal").click())).isEqualTo(500);
            assertErrorPage(p, "Something went wrong", "Go to the home page");

            // In the visitor's language
            p.navigate(url("error-pages", skin, mode, "de"));
            assertThat(errorPage(p, () -> p.getByTestId("missing").click())).isEqualTo(404);
            assertErrorPage(p, "Seite nicht gefunden", "Zur Startseite");
            assertThat(p.locator("html")).hasAttribute("lang", "de");

            // The link home leads out of the error
            var home = p.waitForResponse(r -> r.request().isNavigationRequest() && r.status() == 200,
                    () -> p.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Zur Startseite")).click());
            assertThat(home.status()).isEqualTo(200);
            assertThat(errors).as("console errors (the 4xx/5xx documents themselves are expected)")
                    .allMatch(error -> error.contains("status of 4") || error.contains("status of 5"));
        }
    }

    @ParameterizedTest @ValueSource(strings = {"chromium", "firefox"})
    void givenNoScript_whenErrorPagesAreRequested_thenTheyWork(String engine) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 900).setJavaScriptEnabled(false));
             var p = context.newPage()) {
            p.navigate(url("error-pages", "vega", "light", "en-US"));
            assertThat(errorPage(p, () -> p.getByTestId("denied").click())).isEqualTo(403);
            assertErrorPage(p, "Access denied", "Go to the home page");
            p.navigate(url("error-pages", "vega", "light", "en-US"));
            assertThat(errorPage(p, () -> p.getByTestId("missing").click())).isEqualTo(404);
            assertErrorPage(p, "Page not found", "Go to the home page");
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void whenLayoutHelpersRender_thenTheyStackWrapAndFitTheGrid(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("layout-helpers", skin, mode, "en-US"));
            String gap = "n => parseFloat(getComputedStyle(n).rowGap)";
            String columns = "n => getComputedStyle(n).gridTemplateColumns.split(' ').length";
            Locator small = p.getByTestId("gap-sm"), standard = p.getByTestId("gap-default"), large = p.getByTestId("gap-lg");
            // A column with the skin's three gaps
            assertThat(small.evaluate("n => { const [a, b] = n.children; return b.getBoundingClientRect().top >= a.getBoundingClientRect().bottom; }")).isEqualTo(true);
            assertThat(number(small, gap)).as("small gap").isGreaterThan(0).isLessThan(number(standard, gap));
            assertThat(number(standard, gap)).as("default gap").isLessThan(number(large, gap));

            // The toolbar: title at the start, actions at the end of the same row on a desktop
            Locator toolbar = p.locator("#toolbar-example > .sw-hstack");
            Locator actions = toolbar.locator("> .sw-hstack");
            if (width > 1000) {
                assertThat(number(toolbar, "n => Math.abs(n.getBoundingClientRect().right - n.lastElementChild.getBoundingClientRect().right)")).as("actions at the end").isLessThan(1.0);
                assertThat(number(toolbar, "n => Math.abs(n.firstElementChild.getBoundingClientRect().top - n.lastElementChild.getBoundingClientRect().top)")).as("one row").isLessThan(16.0);
            }
            assertThat(number(actions, "n => parseFloat(getComputedStyle(n).columnGap)")).as("small gap between actions").isEqualTo(number(small, gap));

            // Auto-fit grids: several tiles on a desktop, one column on a phone
            Locator kpis = p.getByTestId("kpis"), panels = p.getByTestId("panels");
            if (width > 1000) {
                assertThat(number(kpis, columns)).as("tiles per row").isEqualTo(4.0);
                assertThat(number(panels, columns)).as("panels per row").isEqualTo(2.0);
            } else {
                assertThat(number(kpis, columns)).isEqualTo(1.0);
                assertThat(number(panels, columns)).isEqualTo(1.0);
            }

            // Muted text matches the skin's card description; figures are tabular
            Locator muted = kpis.locator(".sw-muted").first();
            Locator description = panels.locator(".sw-card-description").first();
            assertThat(muted.evaluate("n => getComputedStyle(n).color")).isEqualTo(description.evaluate("n => getComputedStyle(n).color"));
            assertThat(muted.evaluate("n => getComputedStyle(n).fontSize")).isEqualTo(description.evaluate("n => getComputedStyle(n).fontSize"));
            assertThat(kpis.locator(".sw-numeric").first()).hasCSS("font-variant-numeric", "tabular-nums");

            // Row actions share a line on a desktop (on a phone the squeezed cell wraps them, as any hstack wraps)
            if (width > 1000) {
                Locator rowActions = p.locator("#table-example tbody tr").first().locator(".sw-hstack");
                assertThat(number(rowActions, "n => Math.abs(n.firstElementChild.getBoundingClientRect().top - n.lastElementChild.getBoundingClientRect().top)")).isLessThan(1.0);
            }

            // The same from Java: the behaviors write the classes, and the actions still work
            Locator java = p.locator("#java-example");
            assertThat(java.locator(".sw-vstack[data-gap=sm] > .sw-numeric")).hasText("€ 12,480.00");
            Locator javaActions = java.locator(".sw-hstack[data-justify=end]");
            assertThat(number(javaActions, "n => Math.abs(n.getBoundingClientRect().right - n.lastElementChild.getBoundingClientRect().right)")).isLessThan(1.0);
            javaActions.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Refresh")).click();
            assertThat(java.getByRole(AriaRole.STATUS)).hasText("Refreshed the summary.");
            idle(p);
            audit(p);
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @ValueSource(strings = {"chromium", "firefox"})
    void givenTheEmbeddedBundle_whenLayoutHelpersRenderRightToLeft_thenTheyFollowTheWritingDirection(String engine) {
        dev.jbaby.shadwick.ShadwickSettings.get(app).setBundle(dev.jbaby.shadwick.Bundle.EMBEDDED);
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1440, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("layout-helpers", "lyra", "light", "en-US"));
            p.locator("html").evaluate("n => n.dir = 'rtl'");
            Locator toolbar = p.locator("#toolbar-example > .sw-hstack");
            // The title starts at the right and the actions end at the left
            assertThat(number(toolbar, "n => Math.abs(n.getBoundingClientRect().right - n.firstElementChild.getBoundingClientRect().right)")).isLessThan(1.0);
            assertThat(number(toolbar, "n => Math.abs(n.getBoundingClientRect().left - n.lastElementChild.getBoundingClientRect().left)")).isLessThan(1.0);
            Locator javaActions = p.locator("#java-example .sw-hstack[data-justify=end]");
            assertThat(number(javaActions, "n => Math.abs(n.getBoundingClientRect().left - n.lastElementChild.getBoundingClientRect().left)")).isLessThan(1.0);
            // Gaps and grids still apply without the standalone bundle's reset
            assertThat(number(p.getByTestId("gap-lg"), "n => parseFloat(getComputedStyle(n).rowGap)")).isGreaterThan(0);
            assertThat(number(p.getByTestId("kpis"), "n => getComputedStyle(n).gridTemplateColumns.split(' ').length")).isEqualTo(4.0);
            audit(p);
            assertThat(errors).isEmpty();
        } finally {
            dev.jbaby.shadwick.ShadwickSettings.get(app).setBundle(dev.jbaby.shadwick.Bundle.STANDALONE);
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void whenStatusVariantsRender_thenTheirColoursTellBadgesAlertsAndToastsApart(String engine, String skin, String mode, int width) {
        String colours = "n => getComputedStyle(n).color + ' ' + getComputedStyle(n).backgroundColor";
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("display", skin, mode, "en-US"));
            java.util.Set<String> badges = new java.util.HashSet<>(), alerts = new java.util.HashSet<>();
            for (String variant : new String[] {"outline", "destructive", "success", "info", "warning"}) {
                badges.add(p.locator(".sw-badge[data-variant='" + variant + "']").first().evaluate(colours).toString());
            }
            for (String variant : new String[] {"destructive", "success", "info", "warning"}) {
                alerts.add(p.locator(".sw-alert[data-variant='" + variant + "']").first().evaluate(colours).toString());
            }
            alerts.add(p.locator(".sw-alert:not([data-variant])").first().evaluate(colours).toString());
            assertThat(badges).as("every badge variant has its own colours").hasSize(5);
            assertThat(alerts).as("every alert variant has its own colours").hasSize(5);
            // axe checks that the status text keeps 4.5:1 on its tint and on the card
            audit(p);

            // A toast's icon takes its variant's colour; the toast itself stays the popover's
            p.navigate(url("toasts", skin, mode, "en-US"));
            String[] variants = {"success", "info", "warning", "error"};
            for (String variant : variants) {
                p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Show " + variant + " toast")).click();
                assertThat(p.locator(".sw-toast[data-variant='" + variant + "']")).hasCount(1);
            }
            assertThat(p.locator("#sw-toaster").evaluate("n => n.hasAttribute('data-rich-colors')")).isEqualTo(false);
            java.util.Set<String> icons = new java.util.HashSet<>(), plain = new java.util.HashSet<>();
            for (String variant : variants) {
                Locator toast = p.locator(".sw-toast[data-variant='" + variant + "']");
                icons.add(toast.locator(":scope > svg").evaluate("n => getComputedStyle(n).color").toString());
                plain.add(toast.evaluate("n => getComputedStyle(n).backgroundColor").toString());
            }
            assertThat(icons).as("each variant's icon has its own colour").hasSize(4);
            assertThat(plain).as("without rich colours every toast has the popover's background").hasSize(1);
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void givenRichColours_whenAToastShows_thenTheWholeToastIsColoured(String engine, String skin, String mode, int width) {
        dev.jbaby.shadwick.ShadwickSettings.get(app).setToastRichColors(true);
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("toasts", skin, mode, "en-US"));
            java.util.Set<String> looks = new java.util.HashSet<>();
            for (String variant : new String[] {"default", "success", "info", "warning", "error"}) {
                p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Show " + variant + " toast")).click();
            }
            assertThat(p.locator(".sw-toast")).hasCount(5);
            assertThat(p.locator("#sw-toaster").evaluate("n => n.hasAttribute('data-rich-colors')")).isEqualTo(true);
            for (Locator toast : p.locator(".sw-toast").all()) {
                looks.add(toast.evaluate("n => [getComputedStyle(n).backgroundColor, getComputedStyle(n).borderTopColor,"
                        + " getComputedStyle(n).color].join(' ')").toString());
            }
            assertThat(looks).as("each variant has its own background, border and text, the default its plain look").hasSize(5);
            Locator front = p.locator(".sw-toast").last();
            assertThat(front).hasAttribute("data-variant", "error");
            assertThat(front.locator(".sw-toast-close").evaluate("n => getComputedStyle(n).color"))
                    .isEqualTo(front.evaluate("n => getComputedStyle(n).color"));
            // axe checks the rich text and close button against the tinted background
            settle(p);
            audit(p);
            assertThat(errors).isEmpty();
        } finally {
            dev.jbaby.shadwick.ShadwickSettings.get(app).setToastRichColors(false);
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void givenWorkTheServerKnowsIsRunning_whenTheButtonRenders_thenItIsBusy(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("status-controls", skin, mode, "en-US"));
            Locator export = p.locator("#loading-export");
            assertThat(export).isDisabled();
            assertThat(export).hasAttribute("aria-busy", "true");
            assertThat(export.locator(".sw-busy-spinner")).isVisible();
            assertThat(export).hasAccessibleName("Loading Export report");
            audit(p);

            // The export ends: the page refreshes the button, which works again
            p.locator("#loading-toggle").click();
            assertThat(export).isEnabled();
            assertThat(export).not().hasAttribute("aria-busy", "true");
            assertThat(export.locator(".sw-busy-indicator")).hasCount(0);
            assertThat(export).hasAccessibleName("Export report");
            p.locator("#loading-toggle").click();
            assertThat(export).isDisabled();
            assertThat(export.locator(".sw-busy-spinner")).isVisible();
            audit(p);
            assertThat(errors).isEmpty();
        }
        // Without JavaScript the button is busy and disabled from the first render all the same
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 900).setJavaScriptEnabled(false));
             var p = context.newPage()) {
            assertThat(p.navigate(url("status-controls", skin, mode, "en-US")).status()).isEqualTo(200);
            Locator export = p.locator("#loading-export");
            assertThat(export).isDisabled();
            assertThat(export).hasAttribute("aria-busy", "true");
            assertThat(export.locator(".sw-busy-spinner")).isVisible();
            assertThat(export).hasAccessibleName("Loading Export report");
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void whenEmptyStatesAndPagersRender_thenMediaShowsAsItIsAndPagersTakeTheirSize(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            String height = "n => n.getBoundingClientRect().height";
            p.navigate(url("display", skin, mode, "en-US"));
            Locator media = p.locator(".sw-empty").filter(new Locator.FilterOptions().setHasText("No messages from Ada yet")).locator(".sw-empty-media");
            assertThat(media).not().hasAttribute("data-variant", Pattern.compile(".*"));
            assertThat(media.locator(".sw-avatar")).isVisible();
            // No muted square behind the avatar, unlike the icon variant
            assertThat(media.evaluate("n => getComputedStyle(n).backgroundColor")).isIn("rgba(0, 0, 0, 0)", "transparent");
            Locator icon = p.locator(".sw-empty").filter(new Locator.FilterOptions().setHasText("No projects yet")).locator(".sw-empty-media");
            assertThat(icon).hasAttribute("data-variant", "icon");
            audit(p);

            p.navigate(url("pagination", skin, mode, "en-US"));
            Locator archive = p.getByRole(AriaRole.NAVIGATION, new Page.GetByRoleOptions().setName("Archive pages"));
            Locator projects = p.getByRole(AriaRole.NAVIGATION, new Page.GetByRoleOptions().setName("Project pages"));
            Locator smallNext = archive.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Go to next page"));
            Locator smallPage = archive.locator("[aria-current=page]");
            assertThat(smallNext).hasAttribute("data-size", "sm");
            assertThat(smallPage).hasAttribute("data-size", "icon-sm");
            assertThat(Math.abs(number(smallNext, height) - number(smallPage, height))).as("one height for all small links").isLessThan(1.0);
            assertThat(number(smallPage, height)).as("small below default").isLessThan(number(projects.locator("[aria-current=page]"), height));
            assertThat(number(smallPage, "n => Math.abs(n.getBoundingClientRect().width - n.getBoundingClientRect().height)")).as("page numbers stay square").isLessThan(1.0);
            audit(p);
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void givenBorderedCardParts_whenCardsRender_thenHeadersAndFootersDrawADividingLine(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("display", skin, mode, "en-US"));
            Locator bordered = p.locator("article.sw-card").filter(new Locator.FilterOptions().setHas(p.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Billing"))));
            Locator plain = p.locator("article.sw-card").filter(new Locator.FilterOptions().setHas(p.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Your workspace"))));
            Locator header = bordered.locator(".sw-card-header");
            assertThat(number(header, "n => parseFloat(getComputedStyle(n).borderBottomWidth)")).as("header line").isGreaterThanOrEqualTo(1);
            assertThat(number(header, "n => parseFloat(getComputedStyle(n).paddingBottom)")).as("space above the header line").isGreaterThan(8);
            assertThat(number(plain.locator(".sw-card-header"), "n => parseFloat(getComputedStyle(n).borderBottomWidth)")).as("no line by default").isZero();
            assertThat(number(plain.locator(".sw-card-header"), "n => parseFloat(getComputedStyle(n).paddingBottom)")).as("no extra space by default").isZero();
            Locator footer = bordered.locator(".sw-card-footer");
            assertThat(number(footer, "n => parseFloat(getComputedStyle(n).borderTopWidth)")).as("footer line").isGreaterThanOrEqualTo(1);
            assertThat(number(footer, "n => parseFloat(getComputedStyle(n).paddingTop)")).as("space below the footer line").isGreaterThan(8);
            if (!List.of("lyra", "nova").contains(skin)) {
                // lyra and nova draw a line above every footer
                assertThat(number(plain.locator(".sw-card-footer"), "n => parseFloat(getComputedStyle(n).borderTopWidth)")).as("no footer line by default").isZero();
            }
            audit(p);
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void whenSidebarEntriesRender_thenTheyTakeASizeALookAndCanBeDisabledOrGrouped(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("sidebar", skin, mode, "en-US"));
            Locator nav = p.locator("nav.sw-sidebar");
            if (width < 1000) {
                // On a phone the same entries are in the panel, the icon-hidden group too
                p.locator(".sw-sidebar-trigger").click();
                assertThat(nav).isVisible();
                settle(p);
            }
            String height = "n => n.getBoundingClientRect().height";
            Locator small = nav.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Website relaunch"));
            Locator usual = nav.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Overview"));
            Locator large = nav.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Upgrade plan"));
            assertThat(number(small, height)).as("sm below default").isLessThan(number(usual, height));
            assertThat(number(large, height)).as("lg above default").isGreaterThan(number(usual, height));
            assertThat(large).hasAttribute("data-variant", "outline");

            Locator archive = nav.locator("a[aria-disabled=true]");
            assertThat(archive).hasText("Archive");
            assertThat(archive).not().hasAttribute("href", Pattern.compile(".*"));
            assertThat(archive.evaluate("n => n.tabIndex")).isEqualTo(-1);

            Locator inbox = nav.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Inbox"));
            assertThat(inbox).hasAccessibleDescription(Pattern.compile("^\\d+ unread messages$"));

            Locator projects = nav.locator(".sw-sidebar-group[data-icon-hidden]");
            assertThat(projects.locator("details, summary")).hasCount(0);
            assertThat(projects.locator("div.sw-sidebar-group-label")).hasText("Projects");
            assertThat(small).isVisible();
            audit(p);

            if (width >= 1000) {
                // Collapsed to icons: the Projects group is left out, the other groups stay
                p.locator(".sw-sidebar-trigger").click();
                assertThat(p.locator(".sw-sidebar-provider")).hasAttribute("data-state", "collapsed");
                p.waitForFunction("() => document.querySelector('nav.sw-sidebar').getBoundingClientRect().width < 80");
                assertThat(projects).isHidden();
                assertThat(nav.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Settings"))).isVisible();
                p.locator(".sw-sidebar-trigger").click();
                assertThat(projects).isVisible();
            }
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @ValueSource(strings = {"chromium", "firefox"})
    void givenAnEntryForAnAddress_whenItsPageIsOpen_thenTheEntryIsCurrentAlsoAfterAnAjaxUpdate(String engine) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 900));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("sidebar", "vega", "light", "en-US"));
            Locator nav = p.locator("nav.sw-sidebar");
            // In the Manage group, closed while none of its pages is open
            Locator help = nav.locator("a").filter(new Locator.FilterOptions().setHasText("Help & resources"));
            assertThat(help).hasAttribute("href", "/sidebar/help");
            assertThat(help).not().hasAttribute("aria-current", "page");

            nav.locator("summary").filter(new Locator.FilterOptions().setHasText("Manage")).click();
            help.click();
            assertThat(p).hasURL(Pattern.compile("/sidebar/help(\\?|$)"));
            assertThat(p.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Help & resources").setLevel(1))).isVisible();
            assertThat(help).hasAttribute("aria-current", "page");
            assertThat(nav.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Overview"))).not().hasAttribute("aria-current", "page");
            audit(p);

            // The whole sidebar again, over Ajax: the entry is still current
            p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Refresh sidebar")).click();
            assertThat(p.getByRole(AriaRole.STATUS).filter(new Locator.FilterOptions().setHasText("Sidebar replaced"))).isVisible();
            idle(p);
            assertThat(help).hasAttribute("aria-current", "page");

            // A page entry leaves the address's path again
            nav.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Overview")).click();
            assertThat(p).hasURL(Pattern.compile("/sidebar\\?"));
            assertThat(help).not().hasAttribute("aria-current", "page");
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @ValueSource(strings = {"chromium", "firefox"})
    void givenALinkToAnAddress_whenTheUserMenuOpens_thenItIsAMenuItemBeforeSignOut(String engine) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 900));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("user-menu", "vega", "light", "en-US"));
            Locator header = p.locator("#header-user");
            header.locator(".sw-user-menu-trigger").click();
            Locator items = header.locator("[role=menu]").getByRole(AriaRole.MENUITEM);
            Locator documentation = items.filter(new Locator.FilterOptions().setHasText("Documentation"));
            assertThat(documentation).hasAttribute("href", "https://shadwick.dev/");
            assertThat(documentation.locator("svg")).hasCount(1);
            assertThat(items.last()).hasAccessibleName("Sign out");
            assertThat(items.nth((int) items.count() - 2)).hasAccessibleName("Documentation");
            audit(p);
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @ValueSource(strings = {"chromium", "firefox"})
    void givenRulesTheUseCaseChecks_whenTheFormIsSubmitted_thenEveryErrorShowsAtOnceOnItsField(String engine) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 900));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("inputs", "vega", "light", "en-US"));
            Locator form = p.getByRole(AriaRole.FORM, new Page.GetByRoleOptions().setName("New account"));
            Locator name = form.getByLabel("Name", new Locator.GetByLabelOptions().setExact(true));
            Locator email = form.getByLabel("Email", new Locator.GetByLabelOptions().setExact(true));
            Locator password = form.getByLabel("Password", new Locator.GetByLabelOptions().setExact(true));
            Locator create = form.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Create account"));
            assertThat(email).hasAttribute("type", "email");
            assertThat(email).not().hasAttribute("required", Pattern.compile(".*"));
            assertThat(password).not().hasAttribute("required", Pattern.compile(".*"));

            // Every rule broken at once: each field says what's wrong after one submit
            email.fill("not-an-email");
            password.fill("short");
            create.click();
            assertThat(name).hasAccessibleDescription("Enter a name.");
            assertThat(email).hasAccessibleDescription("Enter a valid email address.");
            assertThat(password).hasAccessibleDescription(Pattern.compile("Use at least 12 characters\\."));
            for (Locator field : List.of(name, email, password)) assertThat(field).hasAttribute("aria-invalid", "true");
            idle(p);
            audit(p);

            // The use case's own rule goes to the form's summary, and the fields are valid again
            name.fill("Ada Lovelace");
            email.fill("taken@example.com");
            password.fill("correct horse battery");
            create.click();
            assertThat(form.locator(".sw-form-errors")).containsText("An account with this email address exists already.");
            for (Locator field : List.of(name, email, password)) assertThat(field).not().hasAttribute("aria-invalid", "true");
            idle(p);
            audit(p);

            email.fill("ada@example.com");
            create.click();
            assertThat(form.getByRole(AriaRole.STATUS).last()).hasText("Created an account for ada@example.com.");
            assertThat(form.getByText("An account with this email address exists already.")).hasCount(0);
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void givenAnAlignment_whenATooltipOpens_thenItLinesUpWithItsTriggersStartOrEnd(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("popups", skin, mode, "en-US"));
            for (boolean rtl : List.of(false, true)) {
                if (rtl) p.evaluate("document.documentElement.dir = 'rtl'");
                for (String[] c : new String[][] {{"Archive finished projects", "Lined up with the start", "start"},
                        {"Export the whole workspace", "Lined up with the end", "end"}}) {
                    Locator button = p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(c[0]));
                    button.focus();
                    Locator tip = p.locator(".sw-tooltip-content:popover-open", new Page.LocatorOptions().setHasText(c[1]));
                    assertThat(tip).isVisible();
                    assertThat(tip).hasAttribute("data-align", c[2]);
                    settle(p);
                    String box = "n => { const r = n.getBoundingClientRect(); return [r.left, r.right, r.top, r.bottom]; }";
                    @SuppressWarnings("unchecked") var b = (List<Number>) button.evaluate(box);
                    @SuppressWarnings("unchecked") var t = (List<Number>) tip.evaluate(box);
                    // Start is the left edge in a left-to-right page and the right edge in a right-to-left one
                    boolean left = c[2].equals("start") != rtl;
                    double edge = left ? t.get(0).doubleValue() - b.get(0).doubleValue() : t.get(1).doubleValue() - b.get(1).doubleValue();
                    assertThat(Math.abs(edge)).as(c[2] + " edge" + (rtl ? " (rtl)" : "")).isLessThan(1.5);
                    assertThat(t.get(2).doubleValue()).as("below the trigger").isGreaterThanOrEqualTo(b.get(3).doubleValue());
                    if (!rtl) audit(p);
                    p.keyboard().press("Escape");
                    assertThat(tip).isHidden();
                }
            }
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void givenHeadingLevels_whenTitlesRender_thenTheyTakeTheirLevelOrArePlainText(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("display", skin, mode, "en-US"));
            Locator heading = p.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("No projects yet").setLevel(3));
            assertThat(heading).isVisible();
            Locator plain = p.locator("p.sw-empty-title", new Page.LocatorOptions().setHasText("Nothing scheduled"));
            assertThat(plain).isVisible();
            assertThat(p.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Nothing scheduled"))).hasCount(0);
            String look = "n => { const s = getComputedStyle(n); return s.fontSize + ' ' + s.fontWeight + ' ' + s.lineHeight; }";
            assertThat(plain.evaluate(look)).as("a paragraph title looks like a heading one").isEqualTo(heading.evaluate(look));
            audit(p);

            p.navigate(url("uploads", skin, mode, "en-US"));
            assertThat(p.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Drop photos of the site here").setLevel(3))).isVisible();

            p.navigate(url("popups", skin, mode, "en-US"));
            p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Quick edit")).click();
            p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Visibility details")).click();
            Locator nested = p.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Workspace visibility"));
            assertThat(nested).isVisible();
            assertThat(nested.getByRole(AriaRole.HEADING)).hasCount(0);
            settle(p);
            audit(p);
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void whenFormDetailsAreSet_thenALegendLooksLikeALabelADropzoneHasItsTextsAndAComboboxDropsItsChevron(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("form-completion", skin, mode, "en-US"));
            Locator form = p.getByRole(AriaRole.FORM, new Page.GetByRoleOptions().setName("Normal quote"));
            Locator legend = form.locator("legend.sw-field-legend[data-variant='label']",
                    new Locator.LocatorOptions().setHasText("Send the quote by"));
            assertThat(legend).hasCount(1);
            String font = "n => { const s = getComputedStyle(n); return s.fontSize + ' ' + s.fontWeight; }";
            assertThat(legend.evaluate(font)).as("a label legend looks like a field label")
                    .isEqualTo(form.locator("label.sw-field-label").first().evaluate(font));
            assertThat(form.getByRole(AriaRole.GROUP, new Locator.GetByRoleOptions().setName("Send the quote by"))).isVisible();
            audit(p);

            p.navigate(url("uploads", skin, mode, "en-US"));
            assertThat(p.locator(".sw-file-upload .sw-empty-title", new Page.LocatorOptions().setHasText("Drop photos of the site here"))).isVisible();
            assertThat(p.locator("label.sw-file-upload-browse", new Page.LocatorOptions().setHasText("Choose photos"))).isVisible();

            p.navigate(url("combobox", skin, mode, "en-US"));
            Locator quick = p.getByRole(AriaRole.COMBOBOX, new Page.GetByRoleOptions().setName("Quick city"));
            Locator root = p.locator(".sw-combobox[data-show-trigger='false']");
            assertThat(root).hasCount(1);
            assertThat(root.locator(".sw-combobox-trigger")).hasCount(0);
            quick.click();
            Locator list = root.getByRole(AriaRole.LISTBOX);
            assertThat(list).isVisible();
            p.keyboard().press("Escape");
            assertThat(list).isHidden();
            quick.press("ArrowDown");
            assertThat(list).isVisible();
            settle(p);
            audit(p);
            p.keyboard().press("Escape");
            assertThat(number(quick, "n => n.scrollWidth - n.clientWidth")).as("input not clipped").isLessThanOrEqualTo(0);
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void givenSizesAndInsetLabels_whenTriggersDialogsAndMenusRender_thenTheyTakeThem(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            String height = "n => n.getBoundingClientRect().height";

            p.navigate(url("mode", skin, mode, "en-US"));
            Locator small = p.locator("#mode-secondary .sw-button[data-size='icon-sm']");
            assertThat(small).hasCount(1);
            assertThat(number(small, height)).as("icon-sm theme toggle below icon").isLessThan(number(p.locator("#mode-primary .sw-button[data-size='icon']"), height));

            p.navigate(url("menus", skin, mode, "en-US"));
            Locator format = p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Export as"));
            assertThat(format).hasAttribute("data-size", "sm");
            assertThat(number(format, height)).as("small dropdown trigger below default")
                    .isLessThan(number(p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("No available actions")), height));
            p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Navigate examples")).click();
            Locator label = p.locator(".sw-dropdown-menu-label[data-inset]");
            assertThat(label).hasText("Examples");
            settle(p);
            // The inset label and inset items start their text where Home's does, after its icon
            String textStart = "n => { const t = [...n.childNodes].find(c => c.nodeType === 3 && c.textContent.trim()); const r = document.createRange();"
                    + " r.selectNodeContents(t); const b = r.getBoundingClientRect(); return getComputedStyle(n).direction === 'rtl' ? -b.right : b.left; }";
            double home = number(p.getByRole(AriaRole.MENUITEM, new Page.GetByRoleOptions().setName("Home").setExact(true)), textStart);
            assertThat(Math.abs(number(label, textStart) - home)).as("inset label lines up with Home's text").isLessThan(1.5);
            assertThat(Math.abs(number(p.locator(".sw-dropdown-menu-item[data-inset]").first(), textStart) - home))
                    .as("inset item lines up with Home's text").isLessThan(1.5);
            audit(p);
            p.keyboard().press("Escape");

            p.navigate(url("overlays", skin, mode, "en-US"));
            Locator remove = p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Remove member"));
            double defaultHeight = number(remove, height);
            remove.click();
            Locator dialog = p.getByRole(AriaRole.ALERTDIALOG);
            assertThat(dialog).isVisible();
            settle(p);
            for (String name : List.of("Cancel", "Remove")) {
                Locator button = dialog.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
                assertThat(button).hasAttribute("data-size", "sm");
                assertThat(number(button, height)).as(name + " is small").isLessThan(defaultHeight);
            }
            audit(p);
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void givenASmallNativeSelect_whenItRendersAndIsUsed_thenItIsShorterThanTheDefaultAndWorks(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("selections", skin, mode, "en-US"));
            Locator normal = p.getByLabel("Sort by", new Page.GetByLabelOptions().setExact(true));
            Locator small = p.getByLabel("Sort by (small)");
            Locator section = p.locator("section", new Page.LocatorOptions().setHas(small));
            assertThat(section.locator(".sw-native-select-wrapper[data-size='sm'] > select")).hasCount(1);
            assertThat(section.locator(".sw-native-select-wrapper:not([data-size]) > select")).hasCount(1);
            String height = "n => n.getBoundingClientRect().height";
            assertThat(number(small, height)).as("small below default").isLessThan(number(normal, height));
            small.selectOption("Name");
            assertThat(small.locator("option:checked")).hasText("Name");
            section.scrollIntoViewIfNeeded();
            audit(p);
            section.screenshot(new Locator.ScreenshotOptions().setPath(Path.of("target/quick-parity-screenshots", "native-select-" + engine + "-" + skin + "-" + mode + ".png")));
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void whenEveryButtonSizeRenders_thenTheSizesKeepTheirOrderAndIconButtonsStaySquare(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("buttons", skin, mode, "en-US"));
            String height = "n => n.getBoundingClientRect().height";
            Locator sizes = p.locator("section[aria-labelledby=sizes-heading]");
            double xs = number(sizes.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Extra small")), height);
            double sm = number(sizes.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Small").setExact(true)), height);
            double md = number(sizes.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Default").setExact(true)), height);
            assertThat(xs).as("xs below sm").isLessThan(sm);
            assertThat(sm).as("sm below default").isLessThanOrEqualTo(md);

            double previous = 0;
            for (String size : List.of("icon-xs", "icon-sm", "icon", "icon-lg")) {
                Locator icon = p.locator(".sw-button[data-size='" + size + "'][aria-label='Add']");
                assertThat(icon).hasCount(1);
                double w = number(icon, "n => n.getBoundingClientRect().width");
                double h = number(icon, height);
                assertThat(Math.abs(w - h)).as(size + " is square").isLessThan(1);
                assertThat(w).as(size + " grows").isGreaterThanOrEqualTo(previous);
                previous = w;
            }
            // icon-sm is as tall as sm, icon-lg as tall as lg
            assertThat(Math.abs(number(p.locator(".sw-button[data-size='icon-sm']"), height) - sm)).isLessThan(1);
            assertThat(Math.abs(number(p.locator(".sw-button[data-size='icon-lg']"), height)
                    - number(sizes.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Large").setExact(true)), height))).isLessThan(1);

            p.locator(".sw-button[data-size='icon-sm']").click();
            assertThat(p.getByText("Clicked Add (icon-sm).")).isVisible();
            settle(p);
            p.screenshot(new Page.ScreenshotOptions().setPath(Path.of("target/quick-parity-screenshots", "buttons-" + engine + "-" + skin + "-" + mode + ".png")));
            audit(p);
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void givenExtraSmallButtons_whenTheyAreGrouped_thenTheyJoin(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000)); var p = context.newPage()) {
            p.navigate(url("button-groups", skin, mode, "en-US"));
            var records = p.getByRole(AriaRole.GROUP, new Page.GetByRoleOptions().setName("Browse records").setExact(true));
            for (String size : List.of("xs", "icon-xs")) {
                records.evaluate("(n, size) => n.querySelectorAll('.sw-button').forEach(b => b.dataset.size = size)", size);
                assertThat(records.evaluate("n=>{let b=n.querySelectorAll('.sw-button');let r0=b[0].getBoundingClientRect(),r1=b[1].getBoundingClientRect();"
                        + "return Math.abs(r1.left-r0.right+parseFloat(getComputedStyle(b[1]).borderLeftWidth))<1"
                        + "&&getComputedStyle(b[0]).borderStartEndRadius==='0px'&&getComputedStyle(b[1]).borderStartStartRadius==='0px';}"))
                        .as(size + " buttons join with square inner corners").isEqualTo(true);
            }
        }
    }

    @Test
    void givenATouchScreen_whenSmallIconButtonsRender_thenTheyAreEasierToTapThanTheyLook() {
        // Chromium reports pointer: coarse for a mobile touch context; Firefox has no such emulation
        for (boolean touch : List.of(true, false)) {
            var options = new Browser.NewContextOptions().setViewportSize(390, 900);
            if (touch) options.setHasTouch(true).setIsMobile(true);
            try (var context = chromium.newContext(options); var p = context.newPage()) {
                p.navigate(url("buttons", "vega", "light", "en-US"));
                assertThat(p.evaluate("matchMedia('(pointer: coarse)').matches")).isEqualTo(touch);
                for (String size : List.of("icon-xs", "icon-sm", "icon")) {
                    Locator button = p.locator(".sw-button[data-size='" + size + "'][aria-label='Add']");
                    button.scrollIntoViewIfNeeded();
                    // 3px below the visible edge: inside the 44px area of all three sizes (icon is 36px in vega, so 4px each side)
                    Object hit = button.evaluate("b => { const r = b.getBoundingClientRect(); const target = document.elementFromPoint(r.left + r.width / 2, r.bottom + 3); return target === b || b.contains(target); }");
                    assertThat(hit).as(size + " tapped 3px below " + (touch ? "on a touch screen" : "with a mouse")).isEqualTo(touch);
                }
                Locator large = p.locator(".sw-button[data-size='icon-lg'][aria-label='Add']");
                assertThat(large.evaluate("b => getComputedStyle(b, '::after').content")).isIn("none", "normal");

                p.navigate(url("groups", "vega", "light", "en-US"));
                Object inGroup = p.evaluate("() => { const g = document.querySelector('.sw-input-group'); const b = document.createElement('button');"
                        + " b.className = 'sw-button'; b.dataset.size = 'icon-sm'; b.setAttribute('aria-label', 'Probe'); g.append(b);"
                        + " const c = getComputedStyle(b, '::after').content; b.remove(); return c; }");
                assertThat(inGroup).as("no enlargement inside an input group").isIn("none", "normal");
            }
        }
    }

    @ParameterizedTest @ValueSource(strings = {"chromium", "firefox"})
    void givenASheetOpenedOnTheServer_whenThePageLoads_thenTheSheetIsAlreadyOpen(String engine) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 900)); var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("overlays", "vega", "light", "en-US"));
            Locator sheet = p.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Project settings"));
            assertThat(sheet).isHidden();
            p.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Reload with sheet open")).click();
            assertThat(p).hasURL(Pattern.compile("open=sheet"));
            assertThat(sheet).isVisible();
            assertThat(sheet.evaluate("n => n.matches(':modal')")).as("opened as a modal").isEqualTo(true);
            p.waitForCondition(() -> (Boolean) sheet.evaluate("n => n.contains(document.activeElement)"));
            settle(p);
            audit(p);
            p.keyboard().press("Escape");
            assertThat(sheet).isHidden();
            assertThat(errors).isEmpty();
        }
        // Without JavaScript nothing opens it: the page loads as before, with the sheet closed
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 900).setJavaScriptEnabled(false));
             var p = context.newPage()) {
            assertThat(p.navigate(url("overlays", "vega", "light", "en-US") + "&open=sheet").status()).isEqualTo(200);
            assertThat(p.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Project settings"))).isHidden();
        }
    }

    @ParameterizedTest @ValueSource(strings = {"chromium", "firefox"})
    void givenASignOutUrl_whenTheUserSignsOut_thenTheMenuPostsToItWithItsToken(String engine) {
        for (boolean script : List.of(true, false)) {
            try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 1000).setJavaScriptEnabled(script));
                 var p = context.newPage()) {
                var errors = errors(p);
                var posts = new ArrayList<String>();
                p.onRequest(r -> { if (r.url().contains("/demo-sign-out")) posts.add(r.method() + " " + r.postData()); });
                p.navigate(url("user-menu", "vega", "light", "en-US"));
                Locator menu = p.locator("#elsewhere-user");
                Locator form = menu.locator("form[action$='/demo-sign-out']");
                assertThat(form).hasAttribute("method", "post");
                assertThat(form.locator("input[type=hidden][name=token]")).hasCount(1);
                assertThat(menu.locator("form:not([action$='/demo-sign-out'])")).hasCount(0);
                menu.locator(".sw-user-menu-trigger").click();
                Locator signOut = menu.getByRole(AriaRole.MENUITEM, new Locator.GetByRoleOptions().setName("Sign out"));
                assertThat(signOut).isVisible();
                if (script) { settle(p); audit(p); }
                signOut.click();
                assertThat(p).hasURL(Pattern.compile("signedOut=elsewhere"));
                assertThat(p.locator("#account-content p[role=status]")).hasText("Signed out at /demo-sign-out, the application's own sign-out URL.");
                assertThat(posts).singleElement().satisfies(post -> assertThat(post).startsWith("POST ").contains("token="));
                // Every menu follows the same demo identity: all are signed out now
                assertThat(p.locator("#elsewhere-user .sw-user-menu-trigger")).hasCount(0);
                assertThat(errors).isEmpty();
            }
        }
    }

    @ParameterizedTest @ValueSource(strings = {"chromium", "firefox"})
    void givenSomeRowsSelected_whenTheTableRenders_thenTheSelectAllCheckboxIsMixed(String engine) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 1000)); var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("choices", "vega", "light", "en-US"));
            Locator all = p.getByRole(AriaRole.CHECKBOX, new Page.GetByRoleOptions().setName("All projects"));
            Locator forma = p.getByRole(AriaRole.CHECKBOX, new Page.GetByRoleOptions().setName("Forma Architects"));
            String indeterminate = "n => n.indeterminate";
            String minusShown = "n => getComputedStyle(n.parentElement.querySelector('.sw-checkbox-indeterminate-indicator')).display !== 'none'";
            // Two of three projects start selected
            assertThat(all.evaluate(indeterminate)).isEqualTo(true);
            assertThat(all.evaluate(minusShown)).isEqualTo(true);
            assertThat(p.getByText("2 of 3 projects selected.")).isVisible();
            audit(p);

            forma.check(); idle(p);
            all = p.getByRole(AriaRole.CHECKBOX, new Page.GetByRoleOptions().setName("All projects"));
            assertThat(all).isChecked();
            assertThat(all.evaluate(indeterminate)).isEqualTo(false);
            assertThat(p.getByText("3 of 3 projects selected.")).isVisible();

            all.uncheck(); idle(p);
            for (String name : List.of("Fern & Field", "Forma Architects", "Sunday Coffee"))
                assertThat(p.getByRole(AriaRole.CHECKBOX, new Page.GetByRoleOptions().setName(name))).not().isChecked();
            all = p.getByRole(AriaRole.CHECKBOX, new Page.GetByRoleOptions().setName("All projects"));
            assertThat(all.evaluate(indeterminate)).isEqualTo(false);

            p.getByRole(AriaRole.CHECKBOX, new Page.GetByRoleOptions().setName("Sunday Coffee")).check(); idle(p);
            all = p.getByRole(AriaRole.CHECKBOX, new Page.GetByRoleOptions().setName("All projects"));
            assertThat(all.evaluate(indeterminate)).as("mixed again after an Ajax re-render").isEqualTo(true);
            assertThat(all).not().isChecked();

            // A click on a mixed box clears the minus, checks it, and the server checks every project
            all.click(); idle(p);
            assertThat(p.getByRole(AriaRole.CHECKBOX, new Page.GetByRoleOptions().setName("All projects")).evaluate(indeterminate)).isEqualTo(false);
            assertThat(p.getByText("3 of 3 projects selected.")).isVisible();
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void givenASmallConfirmation_whenItOpens_thenItIsNarrowerWithEqualButtonsAndAnIconAboveItsTitle(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 900).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("overlays", skin, mode, "en-US"));
            p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Delete draft")).click();
            Locator regular = p.getByRole(AriaRole.ALERTDIALOG, new Page.GetByRoleOptions().setName("Delete this draft?"));
            assertThat(regular).isVisible();
            double regularWidth = number(regular, "n => n.getBoundingClientRect().width");
            p.keyboard().press("Escape");
            assertThat(regular).isHidden();

            p.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Remove member")).click();
            Locator small = p.getByRole(AriaRole.ALERTDIALOG, new Page.GetByRoleOptions().setName("Remove Jordan?"));
            assertThat(small).isVisible();
            assertThat(small).hasAttribute("data-size", "sm");
            double smallWidth = number(small, "n => n.getBoundingClientRect().width");
            if (width > 640) assertThat(smallWidth).as("narrower than a default dialog").isLessThan(regularWidth - 40);
            assertThat(smallWidth).as("keeps a margin on a phone").isLessThanOrEqualTo(width - 32 + 0.5);

            Locator media = small.locator(".sw-alert-dialog-media");
            Locator title = small.locator(".sw-alert-dialog-title");
            assertThat(media).isVisible();
            assertThat(number(media, "n => n.getBoundingClientRect().bottom")).as("icon above the title")
                    .isLessThanOrEqualTo(number(title, "n => n.getBoundingClientRect().top") + 0.5);
            assertThat(media).hasAttribute("data-variant", "destructive");
            assertThat(media.evaluate("n => getComputedStyle(n).backgroundColor !== getComputedStyle(n.closest('dialog')).backgroundColor")).isEqualTo(true);

            Locator cancel = small.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Cancel"));
            Locator remove = small.locator("button[type=submit]");
            assertThat(remove).hasAccessibleName("Remove");
            assertThat(cancel).isFocused();
            assertThat(Math.abs(number(cancel, "n => n.getBoundingClientRect().width") - number(remove, "n => n.getBoundingClientRect().width")))
                    .as("equal halves").isLessThan(1);
            assertThat(Math.abs(number(cancel, "n => n.getBoundingClientRect().top") - number(remove, "n => n.getBoundingClientRect().top")))
                    .as("side by side").isLessThan(1);
            settle(p);
            p.screenshot(new Page.ScreenshotOptions().setPath(Path.of("target/quick-parity-screenshots", "confirm-" + engine + "-" + skin + "-" + mode + ".png")));
            audit(p);

            // A label too long for its half (but not for the dialog) stacks the buttons, the action on top, without
            // overflowing. Button labels never wrap, as in Shadleaf, so one wider than the whole dialog would.
            // Skins differ in type size, so take the first German label wider than half the footer but narrower than it
            assertThat(remove.evaluate("n => { const footer = n.parentElement.clientWidth;"
                    + " for (const label of ['Endgültig entfernen', 'Mitglied endgültig entfernen', 'Mitglied jetzt endgültig entfernen']) {"
                    + "   n.textContent = label; if (n.scrollWidth > footer / 2 && n.scrollWidth < footer) return true; }"
                    + " return false; }")).as("a label wider than half and narrower than the footer").isEqualTo(true);
            assertThat(number(remove, "n => n.getBoundingClientRect().bottom")).as("action on top")
                    .isLessThanOrEqualTo(number(cancel, "n => n.getBoundingClientRect().top") + 0.5);
            assertThat(small.evaluate("n => n.scrollWidth <= n.clientWidth + 1")).isEqualTo(true);
            // Tab still goes from Cancel to the action
            cancel.focus(); p.keyboard().press("Tab");
            assertThat(remove).isFocused();

            p.evaluate("document.documentElement.dir = 'rtl'");
            assertThat(small.evaluate("n => n.scrollWidth <= n.clientWidth + 1")).isEqualTo(true);
            p.keyboard().press("Escape");
            assertThat(small).isHidden();
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @ValueSource(strings = {"chromium", "firefox"})
    void givenNoOutlineAndExplicitIconSizes_whenEmptyStatesAndIconsRender_thenTheyFollowThem(String engine) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(1280, 1000)); var p = context.newPage()) {
            var errors = errors(p);
            p.navigate(url("display", "vega", "light", "en-US"));
            Locator outlined = p.locator(".sw-empty").filter(new Locator.FilterOptions().setHasText("No projects yet"));
            Locator plain = p.locator(".sw-empty").filter(new Locator.FilterOptions().setHasText("Nothing scheduled"));
            // The skins keep a dashed style and draw it only with data-border, so the width says whether it shows
            assertThat(outlined.evaluate("n => getComputedStyle(n).borderTopStyle")).isEqualTo("dashed");
            assertThat(outlined.evaluate("n => getComputedStyle(n).borderTopWidth")).isNotEqualTo("0px");
            assertThat(plain.evaluate("n => getComputedStyle(n).borderTopWidth")).isEqualTo("0px");

            Locator star = p.getByRole(AriaRole.IMG, new Page.GetByRoleOptions().setName("Favourite"));
            assertThat(number(star, "n => n.getBoundingClientRect().width")).isEqualTo(32.0);
            assertThat(star).hasAttribute("stroke-width", "1.25");
            Locator check = p.getByRole(AriaRole.IMG, new Page.GetByRoleOptions().setName("Done"));
            assertThat(number(check, "n => n.getBoundingClientRect().height")).isEqualTo(24.0);
            // An unsized icon still follows the text
            Locator search = p.getByRole(AriaRole.IMG, new Page.GetByRoleOptions().setName("Search"));
            assertThat(number(search, "n => n.getBoundingClientRect().width"))
                    .isEqualTo(number(search, "n => parseFloat(getComputedStyle(n).fontSize)"));
            audit(p);

            // Inside a button, the skin's 16px icon size leaves an explicit size alone
            p.navigate(url("buttons", "vega", "light", "en-US"));
            Locator svg = p.locator(".sw-button[data-size='icon'][aria-label='Add'] svg");
            assertThat(number(svg, "n => n.getBoundingClientRect().width")).isEqualTo(16.0);
            svg.evaluate("n => { n.setAttribute('width', '20'); n.setAttribute('height', '20'); n.setAttribute('data-icon-size', '20'); }");
            assertThat(number(svg, "n => n.getBoundingClientRect().width")).isEqualTo(20.0);
            assertThat(errors).isEmpty();
        }
    }

    @ParameterizedTest @MethodSource("skins")
    void givenAnExampleTheme_whenTheComponentsRender_thenTheyAreRestyledAndPassAxe(String engine, String skin, String mode, int width) {
        try (var context = browser(engine).newContext(new Browser.NewContextOptions().setViewportSize(width, 1000).setReducedMotion(ReducedMotion.REDUCE));
             var p = context.newPage()) {
            var errors = errors(p);
            Locator primary = p.locator("[data-testid=buttons] > .sw-button").first();
            String background = "n => getComputedStyle(n).backgroundColor";
            p.navigate(url("themes", skin, mode, "en-US") + "&theme=default");
            assertThat(p.locator("link[href*='themes/']")).hasCount(0);
            String plain = (String) primary.evaluate(background);
            for (String theme : List.of("harbor", "paper", "console")) {
                p.navigate(url("themes", skin, mode, "en-US") + "&theme=" + theme);
                assertThat(p.locator("link[href*='themes/" + theme + "']")).hasCount(1);
                assertThat(p.evaluate("t => { const links = [...document.querySelectorAll('link[rel=stylesheet]')].map(l => l.href);"
                        + " return links.findIndex(h => h.includes('css/shadwick-')) < links.findIndex(h => h.includes('themes/' + t)); }", theme))
                        .as("the theme loads after the skin").isEqualTo(true);
                assertThat(primary.evaluate(background)).as(theme + " colours the primary button").isNotEqualTo(plain);
                assertThat(p.locator("a[aria-current=true]").filter(new Locator.FilterOptions().setHasText("In use"))).hasCount(1);
                String font = (String) p.evaluate("getComputedStyle(document.body).fontFamily");
                if (skin.equals("sketch")) {
                    assertThat(font).as("sketch keeps its own font").contains("Balsamiq");
                } else if (!theme.equals("harbor")) {
                    assertThat(font).contains(theme.equals("paper") ? "serif" : "monospace");
                }
                if (theme.equals("console")) {
                    Locator badge = p.locator("[data-testid=badges] > .sw-badge").first();
                    assertThat(primary).hasCSS("text-transform", "uppercase");
                    assertThat(badge).hasCSS("border-top-left-radius", "0px");
                    assertThat(p.locator(".sw-alert").first()).hasCSS("border-inline-start-width", "4px");
                    assertThat(p.locator("#theme-choice .sw-card").first()).hasCSS("box-shadow", java.util.regex.Pattern.compile(".*2px.*"));
                }
                audit(p);
                p.screenshot(new Page.ScreenshotOptions().setFullPage(true)
                        .setPath(Path.of("target/theme-screenshots", engine + "-" + skin + "-" + theme + "-" + mode + ".png")));
            }
            assertThat(errors).isEmpty();
        }
    }
}
