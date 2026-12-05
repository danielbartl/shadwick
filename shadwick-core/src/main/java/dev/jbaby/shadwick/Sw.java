package dev.jbaby.shadwick;

import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.CodeBlockBehavior;
import dev.jbaby.shadwick.behaviors.AjaxBusyBehavior;
import dev.jbaby.shadwick.behaviors.ProgressBehavior;
import dev.jbaby.shadwick.behaviors.MeterBehavior;
import dev.jbaby.shadwick.behaviors.BreadcrumbBehavior;
import dev.jbaby.shadwick.behaviors.SiteHeaderBehavior;
import dev.jbaby.shadwick.behaviors.SkipLinkBehavior;
import dev.jbaby.shadwick.behaviors.SidebarBehavior;
import dev.jbaby.shadwick.behaviors.SidebarActionBehavior;
import dev.jbaby.shadwick.behaviors.AccordionBehavior;
import dev.jbaby.shadwick.behaviors.CollapsibleBehavior;
import dev.jbaby.shadwick.behaviors.DisclosureTriggerBehavior;
import dev.jbaby.shadwick.behaviors.TabsBehavior;
import dev.jbaby.shadwick.components.SwAccordion;
import dev.jbaby.shadwick.components.SwTabs;
import dev.jbaby.shadwick.util.SerializableBiConsumer;
import org.apache.wicket.markup.html.list.ListItem;
import java.util.List;
import dev.jbaby.shadwick.behaviors.SidebarProviderBehavior;
import dev.jbaby.shadwick.behaviors.SidebarTriggerBehavior;
import dev.jbaby.shadwick.behaviors.AlertBehavior;
import dev.jbaby.shadwick.behaviors.BadgeBehavior;
import dev.jbaby.shadwick.behaviors.CardBehavior;
import dev.jbaby.shadwick.behaviors.FeedbackToastsBehavior;
import dev.jbaby.shadwick.behaviors.SeparatorBehavior;
import dev.jbaby.shadwick.behaviors.SkeletonBehavior;
import dev.jbaby.shadwick.behaviors.SpinnerBehavior;
import dev.jbaby.shadwick.behaviors.StyledBehavior;
import dev.jbaby.shadwick.behaviors.StackBehavior;
import dev.jbaby.shadwick.behaviors.GridBehavior;
import dev.jbaby.shadwick.behaviors.SwitchBehavior;
import dev.jbaby.shadwick.behaviors.ToggleBehavior;
import dev.jbaby.shadwick.behaviors.TooltipBehavior;
import dev.jbaby.shadwick.behaviors.ToastBehavior;
import dev.jbaby.shadwick.behaviors.DropdownMenuBehavior;
import dev.jbaby.shadwick.behaviors.DropdownMenuItemBehavior;
import dev.jbaby.shadwick.behaviors.DropdownMenuLabelBehavior;
import dev.jbaby.shadwick.behaviors.ToggleGroupBehavior;
import dev.jbaby.shadwick.behaviors.InputGroupBehavior;
import dev.jbaby.shadwick.behaviors.InputGroupAddonBehavior;
import dev.jbaby.shadwick.behaviors.InputGroupButtonBehavior;
import dev.jbaby.shadwick.components.SwButton;
import dev.jbaby.shadwick.components.SwSubmitButton;
import dev.jbaby.shadwick.util.SerializableConsumer;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.core.request.handler.IPartialPageRequestHandler;
import org.apache.wicket.Component;
import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.model.IModel;

/**
 * Shortcuts for Shadwick behaviors ({@link Behaviors}) and for the components driven by a callback
 * ({@link Components}, also available as static factories on the classes themselves, e.g.
 * {@link SwButton#onClick(String, String, SerializableConsumer)}). Every other component is created with its
 * constructor, like any Wicket component. {@link #toast(IPartialPageRequestHandler, String)}
 * sends a direct notification after the page adds {@code Sw.Behaviors.toasts()}.
 */
public final class Sw {

    private Sw() {
    }

    public static void toast(IPartialPageRequestHandler target, String message) { ToastBehavior.toast(target, message); }
    public static void toast(IPartialPageRequestHandler target, String message, ToastBehavior.Variant variant) {
        ToastBehavior.toast(target, message, variant);
    }
    public static void toast(IPartialPageRequestHandler target, String message, ToastBehavior.Variant variant, String title) {
        ToastBehavior.toast(target, message, variant, title);
    }
    public static void toast(IPartialPageRequestHandler target, String message, ToastBehavior.Variant variant, String title,
                             java.time.Duration duration) {
        ToastBehavior.toast(target, message, variant, title, duration);
    }

    /** Factory for Shadwick behaviors, which style an existing Wicket component. */
    public static final class Behaviors {

        private Behaviors() {
        }

        public static ButtonBehavior button() {
            return new ButtonBehavior();
        }

        public static dev.jbaby.shadwick.behaviors.ButtonGroupBehavior buttonGroup() {
            return new dev.jbaby.shadwick.behaviors.ButtonGroupBehavior();
        }

        public static dev.jbaby.shadwick.behaviors.DescriptionListBehavior descriptionList() {
            return new dev.jbaby.shadwick.behaviors.DescriptionListBehavior();
        }
        public static dev.jbaby.shadwick.behaviors.TimelineBehavior timeline() {
            return new dev.jbaby.shadwick.behaviors.TimelineBehavior();
        }
        public static dev.jbaby.shadwick.behaviors.TimelineEventBehavior timelineEvent() {
            return new dev.jbaby.shadwick.behaviors.TimelineEventBehavior();
        }

        public static AjaxBusyBehavior ajaxBusy() { return new AjaxBusyBehavior(); }
        public static ProgressBehavior progress() { return new ProgressBehavior(); }
        public static MeterBehavior meter() { return new MeterBehavior(); }

        public static ButtonBehavior button(ButtonBehavior.Variant variant) {
            return new ButtonBehavior(variant);
        }

        public static dev.jbaby.shadwick.behaviors.ModeBehavior mode() { return new dev.jbaby.shadwick.behaviors.ModeBehavior(); }
        public static SidebarBehavior sidebar() { return new SidebarBehavior(); }
        public static dev.jbaby.shadwick.behaviors.AttachmentBehavior attachment() { return new dev.jbaby.shadwick.behaviors.AttachmentBehavior(); }
        public static dev.jbaby.shadwick.behaviors.AttachmentGroupBehavior attachmentGroup() { return new dev.jbaby.shadwick.behaviors.AttachmentGroupBehavior(); }
        public static dev.jbaby.shadwick.behaviors.AttachmentControlBehavior attachmentAction() { return new dev.jbaby.shadwick.behaviors.AttachmentControlBehavior(dev.jbaby.shadwick.behaviors.AttachmentControlBehavior.Kind.ACTION); }
        public static dev.jbaby.shadwick.behaviors.AttachmentControlBehavior attachmentTrigger() { return new dev.jbaby.shadwick.behaviors.AttachmentControlBehavior(dev.jbaby.shadwick.behaviors.AttachmentControlBehavior.Kind.TRIGGER); }
        public static dev.jbaby.shadwick.behaviors.CalendarBehavior calendar() { return new dev.jbaby.shadwick.behaviors.CalendarBehavior(); }
        public static dev.jbaby.shadwick.behaviors.ComboboxBehavior combobox() { return new dev.jbaby.shadwick.behaviors.ComboboxBehavior(); }
        public static dev.jbaby.shadwick.behaviors.AvatarGroupBehavior avatarGroup() { return new dev.jbaby.shadwick.behaviors.AvatarGroupBehavior(); }
        public static dev.jbaby.shadwick.behaviors.TagInputBehavior tagInput(org.apache.wicket.markup.html.form.FormComponent<?> input) { return new dev.jbaby.shadwick.behaviors.TagInputBehavior(input); }
        public static dev.jbaby.shadwick.behaviors.SelectBehavior select() { return new dev.jbaby.shadwick.behaviors.SelectBehavior(); }
        public static dev.jbaby.shadwick.behaviors.TableBehavior table() { return new dev.jbaby.shadwick.behaviors.TableBehavior(); }
        public static StyledBehavior tableContainer() { return new StyledBehavior("sw-table-container"); }
        public static dev.jbaby.shadwick.behaviors.PaginationBehavior pagination() { return new dev.jbaby.shadwick.behaviors.PaginationBehavior(); }
        public static dev.jbaby.shadwick.behaviors.PaginationLinkBehavior paginationLink() { return new dev.jbaby.shadwick.behaviors.PaginationLinkBehavior(); }
        public static TabsBehavior tabs() { return new TabsBehavior(); }
        public static AccordionBehavior accordion() { return new AccordionBehavior(); }
        public static AccordionBehavior accordion(boolean exclusive) { return new AccordionBehavior(exclusive); }
        public static CollapsibleBehavior collapsible() { return new CollapsibleBehavior(); }
        public static DisclosureTriggerBehavior accordionTrigger() { return new DisclosureTriggerBehavior(DisclosureTriggerBehavior.Kind.ACCORDION); }
        public static DisclosureTriggerBehavior collapsibleTrigger() { return new DisclosureTriggerBehavior(DisclosureTriggerBehavior.Kind.COLLAPSIBLE); }
        public static StyledBehavior accordionContent() { return new StyledBehavior("sw-accordion-content"); }
        public static StyledBehavior collapsibleContent() { return new StyledBehavior("sw-collapsible-content"); }
        public static SidebarActionBehavior sidebarMenuAction() { return new SidebarActionBehavior(SidebarActionBehavior.Kind.MENU); }
        public static SidebarActionBehavior sidebarGroupAction() { return new SidebarActionBehavior(SidebarActionBehavior.Kind.GROUP); }
        public static SidebarProviderBehavior sidebarProvider() { return new SidebarProviderBehavior(); }
        public static SidebarTriggerBehavior sidebarTrigger(Component sidebar) { return new SidebarTriggerBehavior(sidebar); }
        public static StyledBehavior sidebarInset() {
            return new StyledBehavior("sw-sidebar-inset") {
                @Override public void onComponentTag(Component component, ComponentTag tag) {
                    super.onComponentTag(component, tag); if (tag.getAttribute("tabindex") == null) tag.put("tabindex", "-1");
                }
            };
        }
        public static StyledBehavior sidebarHeader() { return new StyledBehavior("sw-sidebar-header"); }
        public static StyledBehavior sidebarContent() { return new StyledBehavior("sw-sidebar-content"); }
        public static StyledBehavior sidebarFooter() { return new StyledBehavior("sw-sidebar-footer"); }
        public static StyledBehavior sidebarMenu() { return new StyledBehavior("sw-sidebar-menu"); }
        public static StyledBehavior sidebarMenuItem() { return new StyledBehavior("sw-sidebar-menu-item"); }
        public static StyledBehavior sidebarMenuButton() { return new StyledBehavior("sw-sidebar-menu-button"); }
        public static StyledBehavior sidebarMenuLabel() { return new StyledBehavior("sw-sidebar-menu-button-label"); }
        public static SiteHeaderBehavior siteHeader() { return new SiteHeaderBehavior(); }
        public static StyledBehavior siteHeaderEnd() { return new StyledBehavior("sw-site-header-end"); }
        public static BreadcrumbBehavior breadcrumb() { return new BreadcrumbBehavior(); }
        public static StyledBehavior breadcrumbList() { return new StyledBehavior("sw-breadcrumb-list"); }
        public static StyledBehavior breadcrumbItem() { return new StyledBehavior("sw-breadcrumb-item"); }
        public static StyledBehavior breadcrumbSeparator() {
            return new StyledBehavior("sw-breadcrumb-separator") {
                @Override public void onComponentTag(Component component, ComponentTag tag) {
                    super.onComponentTag(component, tag); tag.put("role", "presentation"); tag.put("aria-hidden", "true");
                }
            };
        }
        public static StyledBehavior breadcrumbLink() { return new StyledBehavior("sw-breadcrumb-link"); }
        public static StyledBehavior breadcrumbPage() {
            return new StyledBehavior("sw-breadcrumb-page") {
                @Override public void onComponentTag(Component component, ComponentTag tag) {
                    super.onComponentTag(component, tag); tag.put("aria-current", "page");
                }
            };
        }
        public static SkipLinkBehavior skipLink() { return new SkipLinkBehavior(); }
        public static SkipLinkBehavior skipLink(String targetId) { return new SkipLinkBehavior(targetId); }
        public static SkipLinkBehavior skipLink(Component target) { return new SkipLinkBehavior(target); }
        public static CardBehavior card() { return new CardBehavior(); }
        /** Stacks fields with the skin's spacing; responsive fields inside put their label beside the control when it is wide. */
        public static dev.jbaby.shadwick.behaviors.FieldGroupBehavior fieldGroup() { return new dev.jbaby.shadwick.behaviors.FieldGroupBehavior(); }
        public static BadgeBehavior badge() { return new BadgeBehavior(); }
        public static BadgeBehavior badge(BadgeBehavior.Variant variant) { return new BadgeBehavior(variant); }
        public static BadgeBehavior badge(IModel<BadgeBehavior.Variant> variant) { return new BadgeBehavior(variant); }
        public static AlertBehavior alert() { return new AlertBehavior(); }
        public static AlertBehavior alert(AlertBehavior.Variant variant) { return new AlertBehavior(variant); }
        public static AlertBehavior alert(IModel<AlertBehavior.Variant> variant) { return new AlertBehavior(variant); }
        public static SeparatorBehavior separator() { return new SeparatorBehavior(); }
        public static StyledBehavior kbd() { return new StyledBehavior("sw-kbd"); }
        /** Styles your own {@code <pre>} as a code block (no copy button: {@code SwCodeBlock} has one). */
        public static CodeBlockBehavior codeBlock() { return new CodeBlockBehavior(); }
        /** An item on your own element: media, content and actions in a row; the parts are classes in the template. */
        public static dev.jbaby.shadwick.behaviors.ItemBehavior item() { return new dev.jbaby.shadwick.behaviors.ItemBehavior(); }
        /** A list of items on your own {@code <ul>}: stacked, or in a grid. */
        public static dev.jbaby.shadwick.behaviors.ItemGroupBehavior itemGroup() { return new dev.jbaby.shadwick.behaviors.ItemGroupBehavior(); }
        /** The icon, avatar or image at the start of an item. */
        public static dev.jbaby.shadwick.behaviors.ItemMediaBehavior itemMedia() { return new dev.jbaby.shadwick.behaviors.ItemMediaBehavior(); }
        /** An item's title, optionally a heading. */
        public static dev.jbaby.shadwick.behaviors.ItemTitleBehavior itemTitle() { return new dev.jbaby.shadwick.behaviors.ItemTitleBehavior(); }
        /** Your own {@code <ol>} of messages, as a comment thread or a chat. */
        public static dev.jbaby.shadwick.behaviors.MessageListBehavior messageList() { return new dev.jbaby.shadwick.behaviors.MessageListBehavior(); }
        /** One message on your own element: avatar, header, content; the parts are classes in the template. */
        public static dev.jbaby.shadwick.behaviors.MessageBehavior message() { return new dev.jbaby.shadwick.behaviors.MessageBehavior(); }
        /** A wrapping, vertically centred row with the skin's gap: toolbars and row actions. */
        public static StackBehavior hstack() { return new StackBehavior(StackBehavior.Direction.HORIZONTAL); }
        /** A column with the skin's gap: sections, cards, a page's content. */
        public static StackBehavior vstack() { return new StackBehavior(StackBehavior.Direction.VERTICAL); }
        /** As many equal columns as fit, each at least {@link GridBehavior#setMinColumnWidth a minimum} wide. */
        public static GridBehavior grid() { return new GridBehavior(); }
        /** Secondary text: the skin's muted colour and description size. */
        public static StyledBehavior muted() { return new StyledBehavior("sw-muted"); }
        /** Tabular figures, so digits line up in columns and don't shift while a value changes. */
        public static StyledBehavior numeric() { return new StyledBehavior("sw-numeric"); }
        public static SkeletonBehavior skeleton() { return new SkeletonBehavior(); }
        public static SkeletonBehavior skeleton(SkeletonBehavior.Shape shape) { return new SkeletonBehavior(shape); }
        public static SpinnerBehavior spinner() { return new SpinnerBehavior(); }
        public static SpinnerBehavior spinner(SpinnerBehavior.Size size) { return new SpinnerBehavior(size); }
        public static ToggleBehavior toggle() { return new ToggleBehavior(); }
        public static TooltipBehavior tooltip(String label) { return new TooltipBehavior(label); }
        public static TooltipBehavior tooltip(IModel<String> label) { return new TooltipBehavior(label); }
        public static DropdownMenuBehavior dropdownMenu(Component trigger) { return new DropdownMenuBehavior(trigger); }
        public static DropdownMenuItemBehavior dropdownMenuItem() { return new DropdownMenuItemBehavior(); }
        public static DropdownMenuItemBehavior dropdownMenuItem(DropdownMenuItemBehavior.Variant variant) { return new DropdownMenuItemBehavior(variant); }
        public static DropdownMenuItemBehavior dropdownMenuCheckboxItem(IModel<Boolean> checked) { return DropdownMenuItemBehavior.checkbox(checked); }
        public static DropdownMenuItemBehavior dropdownMenuRadioItem(IModel<Boolean> checked) { return DropdownMenuItemBehavior.radio(checked); }
        /** A group label; {@code setInset(true)} lines it up with items that start with an icon. */
        public static DropdownMenuLabelBehavior dropdownMenuLabel() { return new DropdownMenuLabelBehavior(); }
        public static StyledBehavior dropdownMenuShortcut() { return new StyledBehavior("sw-dropdown-menu-shortcut"); }
        public static StyledBehavior dropdownMenuSeparator() { return menuPart("sw-dropdown-menu-separator", "separator"); }
        public static StyledBehavior dropdownMenuGroup() { return menuPart("sw-dropdown-menu-group", "group"); }
        private static StyledBehavior menuPart(String css, String role) {
            return new StyledBehavior(css) {
                @Override public void onComponentTag(Component component, ComponentTag tag) {
                    super.onComponentTag(component, tag); tag.put("role", role);
                }
            };
        }
        public static ToggleGroupBehavior toggleGroup() { return new ToggleGroupBehavior(); }
        public static InputGroupBehavior inputGroup() { return new InputGroupBehavior(); }
        public static InputGroupAddonBehavior inputGroupAddon() { return new InputGroupAddonBehavior(); }
        public static InputGroupButtonBehavior inputGroupButton() { return new InputGroupButtonBehavior(); }
        public static StyledBehavior inputGroupInput() { return new StyledBehavior("sw-input-group-input"); }
        public static StyledBehavior inputGroupTextArea() { return new StyledBehavior("sw-input-group-textarea"); }
        public static StyledBehavior inputGroupText() { return new StyledBehavior("sw-input-group-text"); }
        public static SwitchBehavior swSwitch() { return new SwitchBehavior(); }
        public static FeedbackToastsBehavior feedbackToasts() { return new FeedbackToastsBehavior(); }
        public static ToastBehavior toasts() { return new ToastBehavior(); }
        public static FeedbackToastsBehavior feedbackToasts(org.apache.wicket.feedback.IFeedbackMessageFilter filter) {
            return new FeedbackToastsBehavior(filter);
        }
    }

    /** Factory for the Shadwick components driven by a callback. */
    public static final class Components {

        private Components() {
        }

        public static <T> dev.jbaby.shadwick.components.SwAvatarGroup<T> avatarGroup(String id, IModel<List<T>> model,
                SerializableBiConsumer<ListItem<T>, T> populate) {
            return dev.jbaby.shadwick.components.SwAvatarGroup.of(id, model, populate);
        }
        public static <T> dev.jbaby.shadwick.components.SwAvatarGroup<T> avatarGroup(String id, IModel<List<T>> model,
                dev.jbaby.shadwick.components.SwAvatarGroup.Size size, SerializableBiConsumer<ListItem<T>, T> populate) {
            return dev.jbaby.shadwick.components.SwAvatarGroup.of(id, model, size, populate);
        }

        public static dev.jbaby.shadwick.components.SwLazyLoadPanel<Component> lazyLoad(String id,
                dev.jbaby.shadwick.util.SerializableFunction<String, ? extends Component> content) {
            return dev.jbaby.shadwick.components.SwLazyLoadPanel.of(id, content);
        }

        /** A wizard whose {@code onFinish} runs after the last step; add the steps with {@code addStep}. */
        public static dev.jbaby.shadwick.components.SwWizard wizard(String id,
                dev.jbaby.shadwick.util.SerializableConsumer<org.apache.wicket.ajax.AjaxRequestTarget> onFinish) {
            return dev.jbaby.shadwick.components.SwWizard.onFinish(id, onFinish);
        }

        /** A list showing a batch of items at a time, with Load more for the next. */
        public static <T> dev.jbaby.shadwick.components.SwLoadMoreList<T> loadMoreList(String id,
                org.apache.wicket.markup.repeater.data.IDataProvider<T> provider, long batchSize,
                dev.jbaby.shadwick.util.SerializableBiFunction<String, IModel<T>, ? extends Component> item) {
            return new dev.jbaby.shadwick.components.SwLoadMoreList<>(id, provider, batchSize, item);
        }

        /** A table of records with New, Edit and Delete; configure it with {@code setEditor}, {@code setOnSave}, ... */
        public static <T, S> dev.jbaby.shadwick.components.SwCrud<T, S> crud(String id,
                List<? extends org.apache.wicket.extensions.markup.html.repeater.data.table.IColumn<T, S>> columns,
                org.apache.wicket.extensions.markup.html.repeater.data.table.ISortableDataProvider<T, S> provider,
                long rowsPerPage) {
            return new dev.jbaby.shadwick.components.SwCrud<>(id, columns, provider, rowsPerPage);
        }

        public static <T> dev.jbaby.shadwick.components.SwButtonGroup<T> buttonGroup(String id, IModel<List<T>> items,
                SerializableBiConsumer<ListItem<T>, T> populate) {
            return dev.jbaby.shadwick.components.SwButtonGroup.of(id, items, populate);
        }

        public static <T> dev.jbaby.shadwick.components.SwPagination<T> pagination(String id, IModel<List<T>> items, SerializableBiConsumer<ListItem<T>, T> populate) {
            return dev.jbaby.shadwick.components.SwPagination.of(id, items, populate);
        }
        public static <T> SwAccordion<T> accordion(String id, IModel<List<T>> items, SerializableBiConsumer<ListItem<T>, T> populate) {
            return SwAccordion.of(id, items, populate);
        }
        public static <T> SwAccordion<T> accordion(String id, IModel<List<T>> items, boolean exclusive, SerializableBiConsumer<ListItem<T>, T> populate) {
            return SwAccordion.of(id, items, exclusive, populate);
        }
        public static <T> SwTabs<T> tabs(String id, IModel<List<T>> items, SerializableBiConsumer<ListItem<T>, T> tab,
                                        SerializableBiConsumer<ListItem<T>, T> panel) {
            return SwTabs.of(id, items, tab, panel);
        }

        public static SwButton button(String id, String label, SerializableConsumer<AjaxRequestTarget> onClick) {
            return SwButton.onClick(id, label, onClick);
        }

        public static SwButton button(String id, IModel<String> label, SerializableConsumer<AjaxRequestTarget> onClick) {
            return SwButton.onClick(id, label, onClick);
        }

        public static SwSubmitButton submitButton(String id, String label, SerializableConsumer<AjaxRequestTarget> onSubmit) {
            return SwSubmitButton.onSubmit(id, label, onSubmit);
        }

        public static SwSubmitButton submitButton(String id, IModel<String> label, SerializableConsumer<AjaxRequestTarget> onSubmit) {
            return SwSubmitButton.onSubmit(id, label, onSubmit);
        }

        public static SwSubmitButton submitButton(String id, String label, SerializableConsumer<AjaxRequestTarget> onSubmit,
                                                  SerializableConsumer<AjaxRequestTarget> onError) {
            return SwSubmitButton.onSubmit(id, label, onSubmit, onError);
        }

        public static SwSubmitButton submitButton(String id, IModel<String> label, SerializableConsumer<AjaxRequestTarget> onSubmit,
                                                  SerializableConsumer<AjaxRequestTarget> onError) {
            return SwSubmitButton.onSubmit(id, label, onSubmit, onError);
        }
    }
}
