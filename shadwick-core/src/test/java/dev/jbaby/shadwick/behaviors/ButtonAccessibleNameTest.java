package dev.jbaby.shadwick.behaviors;

import dev.jbaby.shadwick.AccessibilityChecks;
import dev.jbaby.shadwick.ShadwickSettings;
import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.components.SwButton;
import dev.jbaby.shadwick.components.SwSubmitButton;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.RuntimeConfigurationType;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class ButtonAccessibleNameTest {

    private WicketTester tester;
    private WicketTester deployment;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
        if (deployment != null) deployment.destroy();
    }

    // Not a constant: Markup.of needs the tester's application
    private static Markup iconButton() {
        return Markup.of("<button wicket:id=\"button\"><svg></svg></button>");
    }

    private static Markup emptyLink() {
        return Markup.of("<a wicket:id=\"button\"></a>");
    }

    private static SwButton button(IModel<String> label) {
        return new SwButton("button", label) {
            @Override
            public void onClick(AjaxRequestTarget target) {
                target.add(this);
            }
        };
    }

    private void setChecks(AccessibilityChecks checks) {
        ShadwickSettings.get(tester.getApplication()).setAccessibilityChecks(checks);
    }

    private static WicketTester deploymentTester() {
        return new WicketTester(new MockApplication() {
            @Override
            public RuntimeConfigurationType getConfigurationType() {
                return RuntimeConfigurationType.DEPLOYMENT;
            }
        });
    }

    @Test
    void givenAnIconOnlyButtonWithoutAName_whenItRenders_thenItFailsSayingHowToNameItOrTurnTheChecksOff() {
        // given
        SwButton button = button(null).setSize(ButtonBehavior.Size.ICON);

        // when / then
        assertThatIllegalStateException()
                .isThrownBy(() -> tester.startComponentInPage(button, iconButton()))
                .withMessageContaining("The button \"button\" (SwButton on ")
                .withMessageContaining("has no accessible name")
                .withMessageContaining("aria-label")
                .withMessageContaining("ShadwickSettings.setAccessibilityChecks(AccessibilityChecks.OFF)");
    }

    @ParameterizedTest
    @EnumSource(value = ButtonBehavior.Size.class, names = {"ICON_EXTRA_SMALL", "ICON_SMALL", "ICON_LARGE"})
    void givenAnyIconSizeWithoutAName_whenTheButtonRenders_thenItFails(ButtonBehavior.Size size) {
        // given
        SwButton button = button(null).setSize(size);

        // when / then
        assertThatIllegalStateException()
                .isThrownBy(() -> tester.startComponentInPage(button, iconButton()))
                .withMessageContaining("has no accessible name");
    }

    @Test
    void givenAnAriaLabelAddedAfterTheButton_whenItRenders_thenTheLabelNamesIt() {
        // given
        SwButton button = button(null).setSize(ButtonBehavior.Size.ICON);
        button.add(AttributeModifier.replace("aria-label", "Delete"));

        // when
        tester.startComponentInPage(button, iconButton());

        // then
        assertThat(tester.getTagByWicketId("button").getAttribute("aria-label")).isEqualTo("Delete");
    }

    @Test
    void givenChecksThatOnlyWarn_whenAnUnnamedButtonRenders_thenItStillRenders() {
        // given
        setChecks(AccessibilityChecks.WARN);

        // when
        tester.startComponentInPage(button(null), emptyLink());

        // then
        assertThat(tester.getTagByWicketId("button")).isNotNull();
    }

    @Test
    void givenChecksThatOnlyWarn_whenAListOfUnnamedButtonsRenders_thenItsRowsAreCheckedAsOneButton() {
        // given
        setChecks(AccessibilityChecks.WARN);
        WebMarkupContainer list = new WebMarkupContainer("list");
        list.add(new ListView<>("rows", List.of("a", "b", "c")) {
            @Override
            protected void populateItem(ListItem<String> item) {
                item.add(button(null));
            }
        });

        // when
        tester.startComponentInPage(list, Markup.of("<div wicket:id=\"list\"><div wicket:id=\"rows\"><a wicket:id=\"button\"></a></div></div>"));

        // then
        String key = ButtonBehavior.checkKey(tester.getComponentFromLastRenderedPage("list:rows:0:button"));
        assertThat(key).endsWith("|list:rows:*:button");
        assertThat(ButtonBehavior.CHECKED).contains(key);
        assertThat(ButtonBehavior.checkKey(tester.getComponentFromLastRenderedPage("list:rows:2:button"))).isEqualTo(key);
    }

    @Test
    void givenANamedButton_whenItIsChecked_thenItIsRenderedOnceAndUnchanged() {
        // given
        SwButton button = button(Model.of("Save"));

        // when
        tester.startComponentInPage(button, emptyLink());

        // then
        assertThat(tester.getLastResponseAsString()).containsOnlyOnce("wicket:id=\"button\"");
        assertThat(tester.getTagByWicketId("button").getValue()).isEqualTo("Save");
    }

    @Test
    void givenANamedButton_whenAnAjaxUpdateRendersIt_thenItIsInTheResponseOnce() {
        // given
        SwButton button = button(Model.of("Save"));
        button.setOutputMarkupId(true);
        tester.startComponentInPage(button, emptyLink());

        // when
        tester.clickLink("button");

        // then
        assertThat(tester.getLastResponseAsString()).containsOnlyOnce("Save</a>");
    }

    @Test
    void givenAButtonWhoseLabelBecameEmpty_whenAnAjaxUpdateRendersIt_thenTheUpdateIsCheckedAndFails() {
        // given
        IModel<String> label = Model.of("Save");
        SwButton button = button(label);
        button.setOutputMarkupId(true);
        tester.startComponentInPage(button, emptyLink());
        label.setObject("");

        // when / then
        assertThatIllegalStateException().isThrownBy(() -> tester.clickLink("button"))
                .withMessageContaining("has no accessible name");
    }

    @Test
    void givenAnyComponentStyledAsAButton_whenItRendersWithoutAName_thenItFails() {
        // given
        WebMarkupContainer link = new WebMarkupContainer("link");
        link.add(Sw.Behaviors.button());

        // when / then
        assertThatIllegalStateException()
                .isThrownBy(() -> tester.startComponentInPage(link, Markup.of("<a wicket:id=\"link\" href=\"#\"><svg></svg></a>")))
                .withMessageContaining("The button \"link\" (WebMarkupContainer on ");
    }

    @Test
    void givenASubmitInputWithoutAValue_whenItRenders_thenItPassesAsTheBrowserNamesIt() {
        // given
        Form<Void> form = new Form<>("form");
        form.add(new SwSubmitButton("save"));

        // when
        tester.startComponentInPage(form, Markup.of("<form wicket:id=\"form\"><input type=\"submit\" wicket:id=\"save\"></form>"));

        // then
        assertThat(tester.getTagByWicketId("save").getAttribute("type")).isEqualTo("submit");
    }

    @Test
    void givenTheChecksTurnedOff_whenAnUnnamedButtonRenders_thenItRenders() {
        // given
        setChecks(AccessibilityChecks.OFF);

        // when
        tester.startComponentInPage(button(null), emptyLink());

        // then
        assertThat(tester.getTagByWicketId("button")).isNotNull();
    }

    @Test
    void whenAnApplicationRunsInDevelopment_thenTheChecksFail() {
        // when
        AccessibilityChecks checks = ShadwickSettings.get(tester.getApplication()).getAccessibilityChecks();

        // then
        assertThat(checks).isEqualTo(AccessibilityChecks.FAIL);
    }

    @Test
    void whenAnApplicationRunsInDeployment_thenTheChecksOnlyWarn() {
        // when
        deployment = deploymentTester();

        // then
        assertThat(ShadwickSettings.get(deployment.getApplication()).getAccessibilityChecks()).isEqualTo(AccessibilityChecks.WARN);
    }

    @Test
    void givenAnApplicationInDeployment_whenAnUnnamedButtonRenders_thenItRendersAndTheProblemIsOnlyLogged() {
        // given
        deployment = deploymentTester();

        // when
        deployment.startComponentInPage(button(null), emptyLink());

        // then
        // Deployment markup has no wicket:id attributes
        assertThat(TagTester.createTagByAttribute(deployment.getLastResponseAsString(), "class", "sw-button")).isNotNull();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            <button>Save</button>                                                    | true
            <button><wicket:message key="save">Save</wicket:message></button>        | true
            <button aria-label="Delete"><svg></svg></button>                         | true
            <button aria-labelledby="delete-label"><svg></svg></button>              | true
            <button title="Delete"><svg></svg></button>                              | true
            <button><svg role="img" aria-label="Delete"></svg></button>              | true
            <button><span class="sr-only">Delete</span><svg></svg></button>          | true
            <button><img src="trash.png" alt="Delete"></button>                      | true
            <button><img src="trash.png" aria-hidden="true"> Delete</button>         | true
            <button><span aria-hidden="true"><span>×</span></span>Delete</button>    | true
            <input type="submit" wicket:id="save">                                   | true
            ''                                                                       | true
            <button></button>                                                        | false
            <button/>                                                                | false
            <button aria-label=" "><svg></svg></button>                              | false
            <button>&nbsp;</button>                                                  | false
            <button> <svg aria-hidden="true"></svg> </button>                        | false
            <button><svg aria-hidden="true"></svg></button>                          | false
            <button><svg aria-hidden="true"><title>Delete</title></svg></button>     | false
            <button><span aria-hidden="true">×</span></button>                       | false
            <button><span hidden>Delete</span></button>                              | false
            <button><img src="trash.png" alt=""></button>                            | false
            <a href="#"><span aria-hidden="true"><b>Delete</b></span></a> Next       | false
            """)
    void givenButtonMarkup_whenItsAccessibleNameIsLookedFor_thenOneIsFoundWhereABrowserWouldFindOne(String html, boolean named) {
        // given
        String markup = html == null ? "" : html;

        // when
        boolean hasName = AccessibleNames.hasName(markup);

        // then
        assertThat(hasName).isEqualTo(named);
    }
}
