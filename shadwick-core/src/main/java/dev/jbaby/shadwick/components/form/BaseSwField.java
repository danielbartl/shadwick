package dev.jbaby.shadwick.components.form;

import com.github.openjson.JSONObject;

import dev.jbaby.shadwick.Shadwick;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.Component;
import org.apache.wicket.MarkupContainer;
import org.apache.wicket.MetaDataKey;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior;
import org.apache.wicket.ajax.form.AjaxFormValidatingBehavior;
import org.apache.wicket.behavior.Behavior;
import org.apache.wicket.event.IEvent;
import org.apache.wicket.feedback.FeedbackMessage;
import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.JavaScriptHeaderItem;
import org.apache.wicket.markup.html.TransparentWebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.FormComponent;
import org.apache.wicket.markup.html.form.FormComponentUpdatingBehavior;
import org.apache.wicket.markup.html.form.IFormSubmittingComponent;
import org.apache.wicket.markup.html.panel.GenericPanel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.IObjectClassAwareModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.StringResourceModel;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.util.string.Strings;
import org.apache.wicket.util.visit.IVisit;
import org.apache.wicket.validation.IValidator;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Base class for every Shadwick form field: wraps a label, the underlying Wicket {@link
 * FormComponent}, a description and an inline error in shadcn's field markup ({@code sw-field}).
 * Wires accessibility automatically - the input's {@code aria-describedby} points at the
 * description and the error, and {@code aria-invalid} on the input and {@code data-invalid} on the
 * field follow its validation state - so subclasses get this for free.
 *
 * <p>It is meant to be used like a plain Wicket form component:
 *
 * <ul>
 *   <li>The model is this panel's model, which the input reads and writes. Leave it out to inherit
 *       one from a parent {@code CompoundPropertyModel}, keyed by the id.
 *   <li>Leave the label out to look it up in the {@code .properties} files with the id as the key
 *       (falling back to the id itself), as Wicket does for {@code ${label}} in validation
 *       messages.
 *   <li>After an Ajax request that validated it, e.g. a submit, it shows an error that appeared,
 *       changed or went away by itself, without {@code target.add(field)}: it updates its message
 *       and the error state in place, so the input keeps its focus and what the user typed. Other
 *       Ajax requests leave the error it shows alone.
 *   <li>The panel renders its own tag with a markup id, so it can be re-rendered with {@code
 *       target.add(field)} too.
 *   <li>The wrapped form component is the panel's child {@code input}, so a test sets its value
 *       with {@code formTester.setValue("email:input", ...)}; {@link #getInput()} returns it.
 *   <li>Validators and {@link AjaxFormComponentUpdatingBehavior}s passed to {@link
 *       #add(Behavior...)} are added to the input, as they only work there; any other behavior
 *       applies to the panel's own tag. {@link #addToInput} adds one to the input, e.g. an {@code
 *       AttributeModifier} for {@code autocomplete}.
 * </ul>
 *
 * @param <T> the model object type
 * @param <C> the concrete {@link FormComponent} type this field wraps
 * @param <F> the concrete field type, returned by the fluent setters
 */
public abstract class BaseSwField<T, C extends FormComponent<T>, F extends BaseSwField<T, C, F>>
        extends GenericPanel<T> {

    /** The id of the wrapped form component, a child of this panel. */
    public static final String INPUT_ID = "input";

    /**
     * Where the label goes, for a field whose label comes first (text, number, date, select, combobox, textarea and the
     * like): above the control ({@link #VERTICAL}, the default), beside it ({@link #HORIZONTAL}), or beside it only
     * when the enclosing {@code sw-field-group} is at least 28rem wide ({@link #RESPONSIVE}). Beside the control, the
     * description stays under the label and the error under the control. A checkbox or switch always comes before its
     * label, and a group of radios, checkboxes or toggles keeps its legend on top, whatever is set.
     */
    public enum Orientation {
        VERTICAL, HORIZONTAL, RESPONSIVE;

        /** The {@code data-orientation} value, or {@code null} for {@link #VERTICAL}, which sets none. */
        public String value() { return this == VERTICAL ? null : name().toLowerCase(java.util.Locale.ROOT); }
    }

    private C input;
    private IModel<String> description;
    private Orientation orientation = Orientation.VERTICAL;
    private final Label label;
    private final Label descriptionLabel;
    private final Label error;

    // What the page shows: the error (null for none), and whether a form component inside
    // a multi-input input showed its own error
    private String shownError;
    private boolean shownInnerError;
    private boolean errorRendered;

    // The fields whose input's model was updated in this request. Kept with the request,
    // not in a field: a FileUploadField sets its model to null as it is detached, after
    // this panel, which would count for the next request.
    private static final MetaDataKey<Set<BaseSwField<?, ?, ?>>> INPUT_UPDATED =
            new MetaDataKey<>() {};

    /**
     * @param id the component id, also the resource key for a missing label
     * @param label the label, or {@code null} to look it up by {@code id}
     * @param model the model, or {@code null} to inherit one from a parent {@code
     *     CompoundPropertyModel}
     * @param description help text shown below the input, or {@code null}
     */
    public BaseSwField(
            String id, IModel<String> label, IModel<T> model, IModel<String> description) {
        super(id, model);
        this.description = description;
        setOutputMarkupId(true);
        TransparentWebMarkupContainer container = newFieldContainer();
        add(container);
        this.label = newLabel(id, label);
        add(this.label);
        descriptionLabel = newDescription();
        add(descriptionLabel);
        error = newError();
        // Keep an empty status region present so Ajax validation messages are announced.
        add(error);
    }

    /**
     * Creates the wrapped form component. Called lazily - on the first {@link #getInput()} or, at
     * the latest, in {@link #onInitialize()} - so fields a subclass sets in its own constructor are
     * already available here.
     *
     * @param id the component id to use ({@link #INPUT_ID})
     * @param model the model to use; it reads and writes this panel's model
     */
    protected abstract C newInput(String id, IModel<T> model);

    /**
     * The wrapped form component, for what this field doesn't offer itself: e.g. a form validator
     * comparing two fields, {@code new EqualPasswordInputValidator(password.getInput(),
     * repeat.getInput())}.
     */
    public C getInput() {
        if (input == null) {
            input = newInput(INPUT_ID, new InputModel());
            configureInput();
            add(input);
        }
        return input;
    }

    /**
     * What the {@code <label>} is for: the input, unless the user types somewhere else, e.g. in the
     * text box of a widget that keeps its value in a hidden input. Its markup id must be rendered.
     */
    protected Component getLabelTarget() {
        return getInput();
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        // create it now if no fluent call or subclass has done so yet
        getInput();
    }

    private TransparentWebMarkupContainer newFieldContainer() {
        // Transparent children keep short paths such as "email:input".
        TransparentWebMarkupContainer container = new TransparentWebMarkupContainer("container");
        container.add(
                AttributeModifier.replace(
                        "data-invalid",
                        (IModel<String>) () -> currentError() != null ? "true" : null));
        container.add(new Behavior() {
            @Override
            public void onComponentTag(Component component, ComponentTag tag) {
                // A layout the markup declares (a checkbox's or switch's) stays
                if (orientation.value() != null && tag.getAttribute("data-orientation") == null) {
                    tag.put("data-orientation", orientation.value());
                }
            }
        });
        return container;
    }

    private Label newLabel(String id, IModel<String> label) {
        Label component =
                new Label(
                        "label",
                        label != null
                                ? label
                                : new StringResourceModel(id, this).setDefaultValue(id));
        component.add(
                new Behavior() {

                    @Override
                    public void onComponentTag(Component component, ComponentTag tag) {
                        // Only a <label> takes "for"; group fields label themselves with a <legend>
                        if ("label".equalsIgnoreCase(tag.getName())) {
                            tag.put("for", getLabelTarget().getMarkupId());
                        }
                    }
                });
        return component;
    }

    private Label newDescription() {
        Label component =
                new Label("description", (IModel<String>) this::getDescriptionText) {

                    @Override
                    protected void onConfigure() {
                        super.onConfigure();
                        setVisible(hasDescription());
                    }
                };
        component.setOutputMarkupId(true);
        return component;
    }

    private Label newError() {
        Label component =
                new Label("error", (IModel<String>) () -> text(currentError())) {

                    @Override
                    protected void onAfterRender() {
                        super.onAfterRender();
                        FeedbackMessage message = currentError();
                        if (message != null) {
                            message.markRendered();
                        }
                        shownError = text(message);
                        shownInnerError = hasInnerError();
                        errorRendered = true;
                    }
                };
        component.setOutputMarkupId(true);
        return component;
    }

    private boolean hasDescription() {
        return !Strings.isEmpty(getDescriptionText());
    }

    private static String text(FeedbackMessage error) {
        return error != null ? String.valueOf(error.getMessage()) : null;
    }

    // Whether a form component inside the input, made of several, has an error
    private boolean hasInnerError() {
        Boolean found =
                getInput()
                        .visitChildren(
                                FormComponent.class,
                                (Component inner, IVisit<Boolean> visit) -> {
                                    if (inner.hasErrorMessage()) {
                                        visit.stop(true);
                                    }
                                });
        return found != null;
    }

    private String getDescriptionText() {
        return description != null ? Objects.toString(wrap(description).getObject(), "") : "";
    }

    private String getDescribedBy() {
        String describedBy =
                hasDescription()
                        ? descriptionLabel.getMarkupId() + " " + error.getMarkupId()
                        : error.getMarkupId();
        String additional = getAdditionalDescribedByMarkupIds();
        return Strings.isEmpty(additional) ? describedBy : describedBy + " " + additional;
    }

    /** Extra description elements owned by a specialized field, such as input-group units. */
    protected String getAdditionalDescribedByMarkupIds() {
        return null;
    }

    /** The inline error; compound fields may surface an inner input's error here. */
    protected FeedbackMessage currentError() {
        return getInput().getFeedbackMessages().first(FeedbackMessage.ERROR);
    }

    @Override
    public void renderHead(IHeaderResponse response) {
        super.renderHead(response);
        Shadwick.renderResources(response);
        // Shadwick.fieldFeedback
        response.render(JavaScriptHeaderItem.forReference(Shadwick.SHADWICK_JS));
    }

    @Override
    public void onEvent(IEvent<?> event) {
        super.onEvent(event);
        // Wicket broadcasts the AjaxRequestTarget to every component before responding,
        // and maybe more than once, when a handler sends it on
        if (!(event.getPayload() instanceof AjaxRequestTarget target)
                || !errorRendered
                || !isVisibleInHierarchy()) {
            return;
        }
        FeedbackMessage message = currentError();
        boolean innerError = hasInnerError();
        if (message == null && !innerError) {
            if (shownError == null && !shownInnerError) {
                return;
            }
            // Wicket removes the messages it showed at the end of each request, so no error
            // only means that the shown one went away if the input was validated in this one
            if (!isInputUpdated() && !validatedByForm()) {
                return;
            }
        }
        if (innerError || shownInnerError) {
            // Only a render sets aria-invalid on each inner input from its own error
            target.add(this);
            return;
        }
        String text = text(message);
        if (Objects.equals(text, shownError) || isRenderedBy(target)) {
            if (message != null) {
                // the same error is still shown
                message.markRendered();
            }
            return;
        }
        // Not a render: that would lose the input's focus, what the user typed since, a
        // chosen file or a password
        if (message != null) {
            message.markRendered();
        }
        shownError = text;
        target.appendJavaScript(
                "Shadwick.fieldFeedback("
                        + JSONObject.quote(getMarkupId())
                        + ","
                        + JSONObject.quote(error.getMarkupId())
                        + ","
                        + JSONObject.quote(text != null ? text : "")
                        + ","
                        + (message != null)
                        + ")");
    }

    // Whether the input's form validated it in this request, which a button with
    // setDefaultFormProcessing(false) skips. On its own, by an Ajax behavior, a valid
    // input updates its model.
    private boolean validatedByForm() {
        Form<?> form = Form.findForm(getInput());
        if (form == null || !form.isSubmitted()) {
            return false;
        }
        IFormSubmittingComponent submitter = form.getRootForm().findSubmitter();
        return submitter == null || submitter.getDefaultFormProcessing();
    }

    // Whether this field is rendered with a component the target has, e.g. its form
    private boolean isRenderedBy(AjaxRequestTarget target) {
        for (Component added : target.getComponents()) {
            if (added == this
                    || added instanceof MarkupContainer container
                            && container.contains(this, true)) {
                return true;
            }
        }
        return false;
    }

    private boolean isInputUpdated() {
        RequestCycle cycle = RequestCycle.get();
        Set<BaseSwField<?, ?, ?>> updated = cycle != null ? cycle.getMetaData(INPUT_UPDATED) : null;
        return updated != null && updated.contains(this);
    }

    private void inputUpdated() {
        RequestCycle cycle = RequestCycle.get();
        if (cycle == null) {
            return;
        }
        Set<BaseSwField<?, ?, ?>> updated = cycle.getMetaData(INPUT_UPDATED);
        if (updated == null) {
            updated = new HashSet<>();
            cycle.setMetaData(INPUT_UPDATED, updated);
        }
        updated.add(this);
    }

    /**
     * The markup ids the input's {@code aria-describedby} lists, for a subclass whose input is made
     * of several inputs, so each can point at the description and the error.
     */
    protected final String getDescribedByMarkupIds() {
        return getDescribedBy();
    }

    /** The label model, as given or looked up by id. */
    @SuppressWarnings("unchecked")
    public IModel<String> getLabel() {
        return (IModel<String>) label.getDefaultModel();
    }

    @SuppressWarnings("unchecked")
    protected final F self() {
        return (F) this;
    }

    @Override
    protected void onDetach() {
        if (description != null) {
            description.detach();
        }
        super.onDetach();
    }

    // Fluent API, typed to the concrete field so calls chain with its own setters
    /**
     * Behaviors that only work on a form component are added to the {@link #getInput() input}:
     * validators, {@link AjaxFormComponentUpdatingBehavior}s (which include {@code
     * OnChangeAjaxBehavior} and {@code AjaxFormChoiceComponentUpdatingBehavior}), {@link
     * FormComponentUpdatingBehavior}s and {@link AjaxFormValidatingBehavior}s. Any other behavior
     * applies to this panel's own tag, as with any component; add one to the input with {@link
     * #addToInput}.
     */
    @Override
    public F add(Behavior... behaviors) {
        for (Behavior behavior : behaviors) {
            if (isForInput(behavior)) {
                getInput().add(behavior);
            } else {
                super.add(behavior);
            }
        }
        return self();
    }

    private static boolean isForInput(Behavior behavior) {
        return behavior instanceof IValidator<?>
                || behavior instanceof AjaxFormComponentUpdatingBehavior
                || behavior instanceof FormComponentUpdatingBehavior
                || behavior instanceof AjaxFormValidatingBehavior;
    }

    /**
     * Adds behaviors to the {@link #getInput() input} rather than to this panel, e.g. {@code
     * addToInput(AttributeModifier.replace("autocomplete", "email"))}.
     */
    public F addToInput(Behavior... behaviors) {
        getInput().add(behaviors);
        return self();
    }

    public F addValidator(IValidator<? super T> validator) {
        getInput().add(validator);
        return self();
    }

    /**
     * The type the input converts what the user typed to, as {@code TextField}'s {@code type}: e.g.
     * {@code Integer.class} for a field over an {@code IModel<Integer>}. Not needed with a {@code
     * CompoundPropertyModel} or {@code PropertyModel}, which know the property's type, nor with a
     * model that holds a value already; for an empty plain {@code Model}, set it.
     */
    /**
     * Puts the label beside the control, always or when the enclosing field group is wide enough; see
     * {@link Orientation}. Null restores {@link Orientation#VERTICAL}.
     */
    public F setOrientation(Orientation orientation) {
        this.orientation = orientation != null ? orientation : Orientation.VERTICAL;
        return self();
    }

    public Orientation getOrientation() {
        return orientation;
    }

    public F setType(Class<?> type) {
        getInput().setType(type);
        return self();
    }

    public F setRequired(boolean required) {
        getInput().setRequired(required);
        return self();
    }

    public F setLabel(String label) {
        return setLabel(Model.of(label));
    }

    public F setLabel(IModel<String> label) {
        this.label.setDefaultModel(label);
        getInput().setLabel(label);
        return self();
    }

    /** Help text shown below the input, e.g. what format it takes. */
    public F setDescription(String description) {
        return setDescription(Model.of(description));
    }

    /** Help text shown below the input; a {@code null} or empty one shows none. */
    public F setDescription(IModel<String> description) {
        this.description = description;
        return self();
    }

    public F setPlaceholder(String placeholder) {
        return setPlaceholder(Model.of(placeholder));
    }

    public F setPlaceholder(IModel<String> placeholder) {
        getInput().add(AttributeModifier.replace("placeholder", placeholder));
        return self();
    }

    /**
     * The input's model: reads and writes this panel's model, which may be one inherited from a
     * parent {@code CompoundPropertyModel}. Passes on that model's object class too - or else the
     * class of the value it holds - so text fields can resolve their type for conversion.
     */
    private final class InputModel implements IObjectClassAwareModel<T> {

        @Override
        public T getObject() {
            return getModelObject();
        }

        @Override
        public void setObject(T object) {
            IModel<T> model = getModel();
            if (model == null) {
                throw new IllegalStateException(
                        "Form field '"
                                + getPageRelativePath()
                                + "' has no model: pass one to its constructor, or add it to a"
                                + " container with a CompoundPropertyModel");
            }
            model.setObject(object);
            inputUpdated();
        }

        @Override
        @SuppressWarnings("unchecked")
        public Class<T> getObjectClass() {
            if (getModel() instanceof IObjectClassAwareModel<?> aware
                    && aware.getObjectClass() != null) {
                return (Class<T>) aware.getObjectClass();
            }
            T object = getModelObject();
            return object != null ? (Class<T>) object.getClass() : null;
        }
    }

    private void configureInput() {
        input.setLabel(getLabel());
        input.setOutputMarkupId(true);
        // Wicket 11 derives native constraints and a placeholder from validators/the label.
        // Preserve inline server validation and explicit placeholders. Later addToInput
        // modifiers can still opt into native attributes for an application-owned flow.
        input.add(AttributeModifier.remove("required"), AttributeModifier.remove("pattern"),
                AttributeModifier.remove("placeholder"));
        // Link the input to its description and error for screen readers
        input.add(
                AttributeModifier.replace(
                        "aria-describedby", (IModel<String>) this::getDescribedBy));
        input.add(
                AttributeModifier.replace(
                        "aria-invalid",
                        (IModel<String>) () -> currentError() != null ? "true" : "false"));
        // Not the native "required", which would make the browser block the submit
        // with its own message before Wicket's validation could show one inline
        input.add(
                AttributeModifier.replace(
                        "aria-required",
                        (IModel<String>) () -> input.isRequired() ? "true" : null));
    }
}
