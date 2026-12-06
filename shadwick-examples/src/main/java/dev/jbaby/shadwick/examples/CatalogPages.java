package dev.jbaby.shadwick.examples;

import org.apache.wicket.Page;
import org.apache.wicket.request.mapper.parameter.PageParameters;

import java.io.Serializable;
import java.util.List;

/** One inventory for routes, navigation, the catalog overview and guide links. */
final class CatalogPages {
    record Example(String route, String title, String group, String description,
                   Class<? extends Page> page, String guide) implements Serializable {}
    record Group(String title, List<Example> examples) implements Serializable {}
    static final List<Example> ALL = List.of(
        new Example("buttons", "Buttons", "Inputs & forms", "Variants, sizes, links and Ajax actions.", ButtonPage.class, "components/buttons"),
        new Example("button-groups", "Button groups & split buttons", "Inputs & forms", "Connected actions and a primary action with related commands.", ButtonGroupPage.class, "components/button-groups"),
        new Example("form", "Forms & validation", "Inputs & forms", "Connect models, validation and form feedback.", FormPage.class, "components/forms"),
        new Example("inputs", "Text & number fields", "Inputs & forms", "Typed inputs, labels and validation states.", InputPage.class, "components/inputs"),
        new Example("form-completion", "Quote fields", "Inputs & forms", "Money, percentages, range and compound fields.", FormCompletionPage.class, "components/fieldsets-custom-fields"),
        new Example("choices", "Checkboxes & switches", "Inputs & forms", "Checkboxes, switches and radio groups.", ChoicePage.class, "components/choices"),
        new Example("selections", "Native selects", "Inputs & forms", "Single, multiple and grouped native choices.", SelectPage.class, "components/native-selects"),
        new Example("custom-select", "Custom select", "Inputs & forms", "Rich choices with a native foundation.", CustomSelectPage.class, "components/select"),
        new Example("combobox", "Combobox", "Inputs & forms", "Search, select and manage multiple choices.", ComboboxPage.class, "components/combobox"),
        new Example("tag-input", "Freeform tags", "Inputs & forms", "Create and remove tags with native and Ajax validation.", TagInputPage.class, "components/tag-input"),
        new Example("dates", "Date & time fields", "Inputs & forms", "Native date, time, month and week inputs.", DateTimePage.class, "components/date-time"),
        new Example("groups", "Toggles & input groups", "Inputs & forms", "Compose toggles, addons and input actions.", GroupPage.class, "components/toggles-input-groups"),
        new Example("uploads", "File upload", "Inputs & forms", "Dropzones, selected files and multipart forms.", UploadPage.class, "components/file-upload"),
        new Example("dialog", "Dialogs", "Overlays & feedback", "Open content and validated forms in a dialog.", DialogPage.class, "components/dialog"),
        new Example("overlays", "Confirmations & sheets", "Overlays & feedback", "Confirm actions and reveal side panels.", OverlayPage.class, "components/sheet"),
        new Example("popups", "Popovers & tooltips", "Overlays & feedback", "Anchored content and contextual help.", PopupPage.class, "components/popover"),
        new Example("menus", "Dropdown menus", "Overlays & feedback", "Actions, navigation and checked choices.", MenuPage.class, "components/dropdown-menu"),
        new Example("toasts", "Toasts", "Overlays & feedback", "Timed notifications with keyboard access.", ToastPage.class, "components/toasts"),
        new Example("error-pages", "Error pages", "Overlays & feedback", "Access denied, page expired, not found and internal error pages.", ErrorPagesPage.class, "components/error-pages"),
        new Example("feedback", "Alerts & feedback", "Overlays & feedback", "Validation messages and persistent notices.", FeedbackPage.class, "components/feedback"),
        new Example("tables", "Tables", "Tables & data", "Native cells, compact rows and pinned columns.", TablePage.class, "components/table"),
        new Example("data", "Data tables", "Tables & data", "Providers, sorting, selection and row actions.", DataTablePage.class, "components/data-table"),
        new Example("advanced-tables", "Advanced tables", "Tables & data", "Inline editing, row details, columns and CSV.", AdvancedTablePage.class, "components/advanced-table"),
        new Example("collections", "Load more & CRUD", "Tables & data", "A feed that loads a batch at a time, and records to create, edit and delete.", CollectionsPage.class, "components/crud"),
        new Example("pagination", "Pagination", "Tables & data", "Page sizes, summaries and bookmarkable state.", PaginationPage.class, "components/pagination"),
        new Example("invoice", "Invoice detail", "Tables & data", "A detail view connected to the data-table example.", InvoicePage.class, "components/data-table"),
        new Example("calendar", "Calendar & date picker", "Dates & charts", "Single dates, ranges and locale-aware calendars.", CalendarPage.class, "components/calendar"),
        new Example("month-view", "Month view", "Dates & charts", "An agenda with custom day content and navigation.", MonthViewPage.class, "components/month-view"),
        new Example("charts", "Charts", "Dates & charts", "Charts, custom appearance, independent formats, forecasts, donuts, sparklines and exact data.", ChartPage.class, "components/charts"),
        new Example("shell", "App shell", "Layout & navigation", "Headers, breadcrumbs and skip navigation.", ShellPage.class, "components/app-shell"),
        new Example("sidebar", "Sidebar", "Layout & navigation", "Grouped links, icon rails and mobile navigation.", SidebarPage.class, "components/sidebar"),
        new Example("user-menu", "User menu", "Layout & navigation", "Account actions in a header or sidebar.", UserMenuPage.class, "components/user-menu"),
        new Example("mode", "Light & dark mode", "Layout & navigation", "Light, dark and system appearance preferences.", ModePage.class, "guides/mode"),
        new Example("themes", "Themes", "Layout & navigation", "Three example themes: tokens only, tokens made for a skin, and tokens with rules of their own.", ThemesPage.class, "guides/theming"),
        new Example("layout-helpers", "Layout helpers", "Layout & navigation", "Rows, columns and card grids with the skin's spacing, muted text and aligned figures.", LayoutHelpersPage.class, "components/layout-helpers"),
        new Example("layouts", "Sidebar layout", "Layout & navigation", "A reusable workspace with sidebar navigation.", AppLayoutPage.class, "components/app-layout"),
        new Example("header-layout", "Header layout", "Layout & navigation", "The same workspace with navigation in the header.", HeaderLayoutPage.class, "components/app-layout"),
        new Example("recipes/collapses-to-icons", "Collapses to icons", "Layout recipes", "A team switcher and sub-menus beside the page, collapsing to a strip of icons.", IconRailPage.class, "layouts/collapses-to-icons"),
        new Example("recipes/grouped-by-section", "Grouped by section", "Layout recipes", "Documentation-style groups with a version switcher and search.", SectionsPage.class, "layouts/grouped-by-section"),
        new Example("recipes/collapsible-sub-menus", "Collapsible sub-menus", "Layout recipes", "Sections that open and close in a floating sidebar.", SubmenuPage.class, "layouts/collapsible-sub-menus"),
        new Example("recipes/secondary-navigation", "Inset with secondary navigation", "Layout recipes", "Section pages with sub-menus, help links and the user menu.", SecondaryNavPage.class, "layouts/secondary-navigation"),
        new Example("recipes/table-of-contents", "Table of contents on the end", "Layout recipes", "A page's sections in a sidebar at the end of the line.", TableOfContentsPage.class, "layouts/table-of-contents"),
        new Example("recipes/header-navigation", "Navigation in the header", "Layout recipes", "A handful of pages as a row in the site header.", HeaderNavPage.class, "layouts/header-navigation"),
        new Example("recipes/sign-in", "Sign-in page", "Layout recipes", "A public page with the sign-in form in a card.", SignInPage.class, "layouts/sign-in"),
        new Example("disclosure", "Tabs & disclosures", "Layout & navigation", "Tabs, accordions and standalone collapsibles.", DisclosurePage.class, "components/tabs"),
        new Example("workflow", "Wizard, filter & master–detail", "Inputs & forms", "A sign-up in steps, and an inbox narrowed by status beside the selected ticket.", WorkflowPage.class, "components/wizard"),
        new Example("steps", "Steps indicator", "Layout & navigation", "Numbered process stages and completed-step selection.", StepsPage.class, "components/steps"),
        new Example("display", "Cards, badges & display", "Display & media", "Cards, avatars, badges, icons and loading states.", DisplayPage.class, "components/cards"),
        new Example("items", "Item", "Display & media", "Rows of media, a title, a description and actions: settings, people, notifications and files.", ItemPage.class, "components/item"),
        new Example("messages", "Messages", "Display & media", "Comments on a ticket and a conversation with an assistant, each with a box to write in.", MessagesPage.class, "components/messages"),
        new Example("code-block", "Code block", "Display & media", "Commands, snippets and stack traces with a copy button.", CodeBlockPage.class, "components/code-block"),
        new Example("stat-cards", "Stat cards", "Display & media", "Dashboard figures with their change, trend and a hint.", StatCardPage.class, "components/stat-card"),
        new Example("avatar-groups", "Avatar groups", "Display & media", "Overlapping team members, native links, sizes and wrapping.", AvatarGroupPage.class, "components/avatars"),
        new Example("record-display", "Details & activity", "Display & media", "Description lists and ordered customer histories.", RecordDisplayPage.class, "components/description-list"),
        new Example("lazy-load", "Lazy-loaded panels", "Display & media", "Deferred reports, readiness polling and application-owned retry.", LazyLoadPage.class, "components/lazy-load"),
        new Example("attachments", "Attachments", "Display & media", "File cards, image previews and download actions.", AttachmentPage.class, "components/attachments"),
        new Example("status-controls", "Progress & ratings", "Display & media", "Busy buttons, progress, meters and star ratings.", StatusControlsPage.class, "components/progress"),
        new Example("internationalization", "Internationalization", "Getting started", "Nine component languages and application overrides.", InternationalizationPage.class, "guides/internationalization")
    );
    static final List<Group> GROUPS = ALL.stream().map(Example::group).distinct()
            .map(title -> new Group(title, ALL.stream().filter(e -> e.group().equals(title)).toList())).toList();
    static Example find(Class<?> page) {
        return ALL.stream().filter(e -> e.page().equals(page)).findFirst().orElse(null);
    }
    static PageParameters preferences(PageParameters source) {
        var result = new PageParameters();
        for (String name : List.of("skin", "mode", "lang")) if (!source.get(name).isEmpty()) result.set(name, source.get(name).toString());
        return result;
    }
    static String guide(Class<?> page) {
        Example entry = find(page);
        return "https://danielbartl.github.io/shadwick/docs/" + (entry == null ? "guides/installation" : entry.guide()) + "/";
    }
    private CatalogPages() {}
}
