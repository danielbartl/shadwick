package dev.jbaby.shadwick.components.form;

import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.model.CompoundPropertyModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class SwRatingFieldTest {
    private static final String FORM = "<form wicket:id='form'><div wicket:id='rating'></div></form>";

    private WicketTester tester;

    @BeforeEach
    void setup() {
        tester = new WicketTester();
    }

    @AfterEach
    void cleanup() {
        tester.destroy();
    }

    /** A page whose resources change the stars' text to markup (see SwRatingFieldTest$EscapingPage.properties). */
    public static class EscapingPage extends WebPage implements IMarkupResourceStreamProvider {
        public EscapingPage() {
            add(new SwRatingField("rating", "Rating", Model.of()));
        }

        @Override
        public IResourceStream getMarkupResourceStream(MarkupContainer container, Class<?> type) {
            return new StringResourceStream("<html><body><div wicket:id='rating'></div></body></html>");
        }
    }

    public static class Survey implements Serializable {
        public Integer rating;
    }

    private void start(SwRatingField rating) {
        Form<Void> form = new Form<>("form");
        form.add(rating);
        tester.startComponentInPage(form, Markup.of(FORM));
    }

    private void choose(String stars) {
        var form = tester.newFormTester("form");
        form.setValue("rating:input", stars);
        form.submit();
    }

    private String html() {
        return tester.getLastResponseAsString();
    }

    @Test
    void givenARequiredRatingWithoutStars_whenTheFormIsSubmitted_thenTheErrorIsShownInline() {
        // given
        start(new SwRatingField("rating", "Service", Model.of()).setRequired(true));

        // when
        tester.newFormTester("form").submit();

        // then
        assertThat(html()).contains("Service", "is required", "aria-invalid=\"true\"");
    }

    @Test
    void givenARequiredRating_whenFourStarsAreChosen_thenTheModelIsFour() {
        // given
        Model<Integer> value = Model.of();
        start(new SwRatingField("rating", "Service", value).setRequired(true));

        // when
        choose("4");

        // then
        tester.assertNoErrorMessage();
        assertThat(value.getObject()).isEqualTo(4);
    }

    @Test
    void givenARatingOfThree_whenAForgedValueAboveTheMaximumIsSubmitted_thenTheModelKeepsThreeAndTheFieldIsInvalid() {
        // given
        Model<Integer> value = Model.of(3);
        start(new SwRatingField("rating", "Service", value));

        // when
        choose("9");

        // then
        assertThat(value.getObject()).isEqualTo(3);
        assertThat(html()).contains("aria-invalid=\"true\"");
    }

    @Test
    void givenACroatianSessionAndTenStars_whenTheRatingRenders_thenItIsANativeRadioGroupWithCroatianLabels() {
        // given
        tester.getSession().setLocale(Locale.forLanguageTag("hr"));

        // when
        start(new SwRatingField("rating", "Ocjena", Model.of(7)).setMax(10));

        // then
        assertThat(html()).contains("Broj zvjezdica: 7", "value=\"10\"", "role=\"radiogroup\"", "<legend")
                .doesNotContain("style=").doesNotContainPattern("\\son[a-z]+=");
    }

    @Test
    void givenARating_whenAMaximumOfZeroIsSet_thenItIsRefused() {
        // given
        var rating = new SwRatingField("rating");

        // when / then
        assertThatIllegalArgumentException().isThrownBy(() -> rating.setMax(0));
    }

    @Test
    void whenAPageWhoseTextHasMarkupRendersARating_thenTheTextIsEscapedInsideTheStars() {
        // when
        tester.startPage(EscapingPage.class);

        // then
        assertThat(html()).contains("&lt;img src=x&gt; Stars: 1").doesNotContain("<img src=x>");
    }

    @Test
    void givenACompoundPropertyModel_whenTwoStarsAreChosen_thenThePropertyIsTwo() {
        // given
        Survey survey = new Survey();
        Form<Survey> form = new Form<>("form", new CompoundPropertyModel<>(survey));
        form.add(new SwRatingField("rating"));
        tester.startComponentInPage(form, Markup.of(FORM));

        // when
        choose("2");

        // then
        assertThat(survey.rating).isEqualTo(2);
    }

    @Test
    void givenADisabledRating_whenAValueIsForgedIntoTheRequest_thenThePropertyKeepsItsValue() {
        // given
        Survey survey = new Survey();
        survey.rating = 2;
        Form<Survey> form = new Form<>("form", new CompoundPropertyModel<>(survey));
        SwRatingField rating = new SwRatingField("rating");
        form.add(rating.setEnabled(false));
        tester.startComponentInPage(form, Markup.of(FORM));

        // when
        tester.getRequest().setParameter(rating.getInput().getInputName(), "5");
        tester.submitForm("form");

        // then
        assertThat(survey.rating).isEqualTo(2);
    }
}
