package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SwButtonTest {

    private WicketTester tester;
    private boolean clicked;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
        clicked = false;
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    private SwButton button(String label) {
        return new SwButton("button", label) {
            @Override
            public void onClick(AjaxRequestTarget target) {
                clicked = true;
            }
        };
    }

    private void render(SwButton button, String markup) {
        tester.startComponentInPage(button, Markup.of(markup));
    }

    /** A required name field and a submit button that records which callback ran. */
    private void requiredNameForm(Model<String> name, List<String> calls) {
        Form<Void> form = new Form<>("form");
        form.add(new TextField<>("name", name).setRequired(true));
        form.add(Sw.Components.submitButton("save", "Save", target -> calls.add("submit"), target -> calls.add("error")));
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><input wicket:id='name'/><button wicket:id='save'></button></form>"));
    }

    private void submitName(String value) {
        FormTester formTester = tester.newFormTester("form");
        formTester.setValue("name", value);
        tester.executeAjaxEvent("form:save", "click");
    }

    /** A form and, outside it in a toolbar, a submit button for it. */
    private WebMarkupContainer formWithOutsideButton(Model<String> name) {
        Form<Void> form = new Form<>("form");
        form.add(new TextField<>("name", name));
        WebMarkupContainer toolbar = new WebMarkupContainer("toolbar");
        toolbar.add(SwSubmitButton.onSubmit("save", "Save", form, target -> clicked = true));
        WebMarkupContainer page = new WebMarkupContainer("page");
        page.add(form, toolbar);
        return page;
    }

    @Test
    void givenALabelWithMarkupCharacters_whenTheButtonRenders_thenItIsTheEscapedBody() {
        // given
        SwButton button = button("Click <Me>");

        // when
        render(button, "<a wicket:id=\"button\"></a>");

        // then
        TagTester tag = tester.getTagByWicketId("button");
        assertThat(tag.getAttribute("class")).isEqualTo("sw-button");
        assertThat(tag.getValue()).isEqualTo("Click &lt;Me&gt;");
    }

    @Test
    void givenAButtonTag_whenTheButtonRenders_thenItNeverSubmitsAForm() {
        // given
        SwButton button = button("Click Me");

        // when
        render(button, "<button wicket:id=\"button\"></button>");

        // then
        assertThat(tester.getTagByWicketId("button").getAttribute("type")).isEqualTo("button");
    }

    @Test
    void givenNoLabel_whenTheButtonRenders_thenItKeepsItsMarkupBodyAndHasItsSizeAndVariant() {
        // given
        SwButton icon = new SwButton("button") {
            @Override
            public void onClick(AjaxRequestTarget target) {
            }
        }.setSize(ButtonBehavior.Size.ICON).setVariant(ButtonBehavior.Variant.DESTRUCTIVE);

        // when
        render(icon, "<button wicket:id=\"button\" aria-label=\"Delete\"><svg></svg></button>");

        // then
        TagTester tag = tester.getTagByWicketId("button");
        assertThat(tag.getValue()).isEqualTo("<svg></svg>");
        assertThat(tag.getAttribute("data-size")).isEqualTo("icon");
        assertThat(tag.getAttribute("data-variant")).isEqualTo("destructive");
    }

    @Test
    void givenARenderedButton_whenItIsClicked_thenOnClickRuns() {
        // given
        render(button("Click Me"), "<a wicket:id=\"button\"></a>");

        // when
        tester.clickLink("button");

        // then
        assertThat(clicked).isTrue();
    }

    @Test
    void givenAModelLabel_whenTheFactorysButtonRenders_thenTheLabelIsTheBody() {
        // given
        SwButton button = Sw.Components.button("button", Model.of("Click Me"), target -> clicked = true);

        // when
        render(button, "<a wicket:id=\"button\"></a>");

        // then
        assertThat(tester.getTagByWicketId("button").getValue()).isEqualTo("Click Me");
    }

    @Test
    void givenTheFactorysButton_whenItIsClicked_thenItsCallbackRuns() {
        // given
        render(Sw.Components.button("button", Model.of("Click Me"), target -> clicked = true), "<a wicket:id=\"button\"></a>");

        // when
        tester.clickLink("button");

        // then
        assertThat(clicked).isTrue();
    }

    @Test
    void givenASubmitButton_whenTheFormRenders_thenItIsAButtonWithItsLabel() {
        // given
        List<String> calls = new ArrayList<>();

        // when
        requiredNameForm(Model.of(""), calls);

        // then
        TagTester save = tester.getTagByWicketId("save");
        assertThat(save.getValue()).isEqualTo("Save");
        assertThat(save.getAttribute("class")).isEqualTo("sw-button");
    }

    @Test
    void givenARequiredFieldLeftEmpty_whenTheSubmitButtonIsClicked_thenOnErrorRuns() {
        // given
        List<String> calls = new ArrayList<>();
        requiredNameForm(Model.of(""), calls);

        // when
        submitName("");

        // then
        assertThat(calls).containsExactly("error");
    }

    @Test
    void givenAFailedSubmit_whenTheFieldIsFilledAndTheButtonClickedAgain_thenOnSubmitRunsAndTheModelIsUpdated() {
        // given
        List<String> calls = new ArrayList<>();
        Model<String> name = Model.of("");
        requiredNameForm(name, calls);
        submitName("");

        // when
        submitName("Ada");

        // then
        assertThat(calls).containsExactly("error", "submit");
        assertThat(name.getObject()).isEqualTo("Ada");
    }

    @Test
    void givenASecondarySubmitButtonOnAnInput_whenTheFormRenders_thenTheLabelIsItsValue() {
        // given
        Form<Void> form = new Form<>("form");
        form.add(new SwSubmitButton("save", "Save").setVariant(ButtonBehavior.Variant.SECONDARY));

        // when
        tester.startComponentInPage(form, Markup.of("<form wicket:id='form'><input type='submit' wicket:id='save'/></form>"));

        // then
        TagTester save = tester.getTagByWicketId("save");
        assertThat(save.getAttribute("value")).isEqualTo("Save");
        assertThat(save.getAttribute("data-variant")).isEqualTo("secondary");
    }

    @Test
    void givenASubmitButtonOutsideItsForm_whenItIsClicked_thenItSubmitsThatForm() {
        // given
        Model<String> name = Model.of("");
        tester.startComponentInPage(formWithOutsideButton(name), Markup.of("<div wicket:id='page'><form wicket:id='form'>"
                + "<input wicket:id='name'/></form><div wicket:id='toolbar'><button wicket:id='save'></button></div></div>"));
        tester.newFormTester("page:form").setValue("name", "Ada");

        // when
        tester.executeAjaxEvent("page:toolbar:save", "click");

        // then
        assertThat(clicked).isTrue();
        assertThat(name.getObject()).isEqualTo("Ada");
    }

    @Test
    void givenASubmitButtonInANestedForm_whenTheFormsRender_thenItIsNoSubmitButtonOfTheOuterForm() {
        // given
        Form<Void> outer = new Form<>("outer");
        Form<Void> inner = new Form<>("inner");
        inner.add(new SwSubmitButton("save", "Save"));
        outer.add(inner);

        // when
        tester.startComponentInPage(outer, Markup.of("<form wicket:id='outer'><form wicket:id='inner'><button wicket:id='save'></button></form></form>"));

        // then
        assertThat(tester.getTagByWicketId("save").getAttribute("type")).isEqualTo("button");
    }
}
