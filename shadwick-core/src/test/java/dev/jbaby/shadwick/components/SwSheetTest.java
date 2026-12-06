package dev.jbaby.shadwick.components;

import dev.jbaby.shadwick.components.form.SwTextField;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.panel.Fragment;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.TagTester;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class SwSheetTest {
    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    /** A page with an "Edit profile" sheet whose required name field saves to a model, and buttons to open and refresh it. */
    public static class SheetPage extends WebPage implements IMarkupResourceStreamProvider {
        final Model<String> name = Model.of("Ada");
        int saved;
        int closed;
        final SwSheet sheet = new SwSheet("sheet", "Edit profile") {
            @Override
            protected void onConfirm(AjaxRequestTarget target) {
                saved++;
            }

            @Override
            protected void onClose(AjaxRequestTarget target) {
                closed++;
            }
        };

        public SheetPage() {
            var fields = new Fragment(SwSheet.CONTENT_ID, "fields", this);
            fields.add(new SwTextField<String>("name", "Name", name).setRequired(true));
            sheet.setDescription("Update your profile.").setContent(fields).setConfirmLabel("Save").setTrigger("Edit");
            add(sheet);
            add(SwButton.onClick("open", "Open", sheet::open));
            add(SwButton.onClick("refresh", "Refresh", target -> target.add(sheet)));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> containerClass) {
            return new StringResourceStream("<html><body><div wicket:id='sheet'></div><button wicket:id='open'></button>"
                    + "<button wicket:id='refresh'></button><wicket:fragment wicket:id='fields'>"
                    + "<div wicket:id='name'></div></wicket:fragment></body></html>");
        }
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    private TagTester dialog() {
        return TagTester.createTagByName(html(), "dialog");
    }

    private void confirmWithName(String name) {
        tester.newFormTester("sheet:dialog:form").setValue("content:name:input", name);
        tester.executeAjaxEvent("sheet:dialog:form:confirm", "click");
    }

    private void closeInTheBrowser() {
        tester.executeAjaxEvent("sheet:dialog", "close");
    }

    @Test
    void givenASheet_whenItsPageRenders_thenItIsANamedAndDescribedNativeDialogAtTheLogicalEnd() {
        // given
        Class<SheetPage> page = SheetPage.class;

        // when
        tester.startPage(page);

        // then
        assertThat(dialog().getAttribute("class")).isEqualTo("sw-sheet");
        assertThat(dialog().getAttribute("data-side")).isEqualTo("end");
        assertThat(dialog().getAttribute("closedby")).isEqualTo("any");
        assertThat(dialog().getAttribute("aria-labelledby")).isEqualTo(tester.getTagByWicketId("title").getAttribute("id"));
        assertThat(dialog().getAttribute("aria-describedby")).isEqualTo(tester.getTagByWicketId("description").getAttribute("id"));
        assertThat(html()).contains("sw-sheet-body-content", "\"d\":250").doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @Test
    void givenASheet_whenItsPageRenders_thenItHasANamedCloseButtonForTheDialog() {
        // given
        Class<SheetPage> page = SheetPage.class;

        // when
        tester.startPage(page);

        // then
        TagTester close = tester.getTagByWicketId("close");
        assertThat(close.getAttribute("class")).contains("sw-sheet-close", "sw-button");
        assertThat(close.getAttribute("aria-label")).isEqualTo("Close");
        assertThat(close.getAttribute("commandfor")).isEqualTo(dialog().getAttribute("id"));
    }

    @ParameterizedTest
    @EnumSource(SwSheet.Side.class)
    void givenASide_whenTheSheetRenders_thenItIsTheDataSide(SwSheet.Side side) {
        // given
        SheetPage page = new SheetPage();
        page.sheet.setSide(side);

        // when
        tester.startPage(page);

        // then
        assertThat(dialog().getAttribute("data-side")).isEqualTo(side.name().toLowerCase(Locale.ROOT));
    }

    @Test
    void givenASheet_whenItsSideIsSetToNull_thenItIsRefused() {
        // given
        SheetPage page = new SheetPage();

        // when / then
        assertThatNullPointerException().isThrownBy(() -> page.sheet.setSide(null));
    }

    @Test
    void givenAnOpenSheet_whenItIsConfirmedWithAnInvalidField_thenItStaysOpenShowingTheErrorAndSavesNothing() {
        // given
        SheetPage page = tester.startPage(SheetPage.class);
        tester.clickLink("open");

        // when
        confirmWithName("");

        // then
        assertThat(page.sheet.isOpen()).isTrue();
        assertThat(page.saved).isZero();
        assertThat(html()).contains("Shadwick.fieldFeedback(", "is required.").doesNotContain(".close()");
    }

    @Test
    void givenAnOpenSheet_whenItIsConfirmedWithValidFields_thenTheModelIsUpdatedAndTheSheetSavesAndCloses() {
        // given
        SheetPage page = tester.startPage(SheetPage.class);
        tester.clickLink("open");
        confirmWithName("");

        // when
        confirmWithName("Grace");

        // then
        assertThat(page.name.getObject()).isEqualTo("Grace");
        assertThat(page.saved).isEqualTo(1);
        assertThat(page.closed).isEqualTo(1);
        assertThat(page.sheet.isOpen()).isFalse();
    }

    @Test
    void givenAnOpenSheetWithUnconfirmedInput_whenTheBrowserClosesIt_thenItIsClosedAndTheModelKeepsItsValue() {
        // given
        SheetPage page = tester.startPage(SheetPage.class);
        tester.clickLink("open");
        confirmWithName("");

        // when
        closeInTheBrowser();

        // then
        assertThat(page.closed).isEqualTo(1);
        assertThat(page.sheet.isOpen()).isFalse();
        assertThat(page.name.getObject()).isEqualTo("Ada");
    }

    @Test
    void givenASheetClosedWithUnconfirmedInput_whenItIsOpenedAgain_thenItShowsTheModelsValue() {
        // given
        tester.startPage(SheetPage.class);
        tester.clickLink("open");
        confirmWithName("");
        closeInTheBrowser();

        // when
        tester.clickLink("open");

        // then
        assertThat(html()).contains("value=\"Ada\"", "Shadwick.showDialog(");
    }

    @Test
    void givenAnOpenSheet_whenAnAjaxUpdateReplacesIt_thenItIsShownAgainAtOnceAsAModal() {
        // given
        tester.startPage(SheetPage.class);
        tester.clickLink("open");

        // when
        tester.clickLink("refresh");

        // then
        assertThat(dialog().hasAttribute("data-sw-instant")).isTrue();
        assertThat(html()).contains("Shadwick.showDialog(");
    }

    @Test
    void givenASheetWithoutAFooter_whenItRenders_thenItKeepsItsCloseButton() {
        // given
        SheetPage page = new SheetPage();
        page.sheet.setFooterVisible(false);

        // when
        tester.startPage(page);

        // then
        assertThat(html()).doesNotContain("sw-sheet-footer");
        assertThat(tester.getTagByWicketId("close")).isNotNull();
    }
}
