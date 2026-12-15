# Choose a component family

The links below lead to Markdown guides with matching markup and source-derived API signatures. Use them to
verify constructors, callback shapes and slots for the task. Several controls share a family guide.

| Need | Starting point | Guide |
| --- | --- | --- |
| Actions or submit buttons | `SwButton`, `SwSubmitButton`; button behaviors for existing links | [Buttons](https://shadwick.dev/docs/components/buttons/index.md) |
| Labeled fields and validation | `SwTextField`, typed models and a Wicket `Form` | [Forms](https://shadwick.dev/docs/components/forms/index.md) |
| Email, numbers, search, multiline text | Typed field wrappers | [Inputs](https://shadwick.dev/docs/components/inputs/index.md) |
| Boolean/radio choices | Checkbox, switch and radio controls | [Choices](https://shadwick.dev/docs/components/choices/index.md) |
| Native single/multiple choice | Native select controls | [Native selects](https://shadwick.dev/docs/components/native-selects/index.md) |
| Rich single choice | `SwSelect` | [Custom select](https://shadwick.dev/docs/components/select/index.md) |
| Searchable or multiple choice | `SwCombobox`, `SwMultiCombobox` | [Combobox](https://shadwick.dev/docs/components/combobox/index.md) |
| Freeform labels or tags | `SwTagInput`, `TagInputBehavior` | [Freeform tags](https://shadwick.dev/docs/components/tag-input/index.md) |
| Date/time input | Native typed fields | [Date and time](https://shadwick.dev/docs/components/date-time/index.md) |
| Calendar or date range | `SwCalendar`, `SwDatePicker`, range equivalents | [Calendar](https://shadwick.dev/docs/components/calendar/index.md) |
| Agenda | `SwMonthView` | [Month view](https://shadwick.dev/docs/components/month-view/index.md) |
| Charts, forecasts, rankings and small trends | `SwChart`, `ChartSeries`, `SwDonutChart`, `SwSparkline` | [Charts](https://shadwick.dev/docs/components/charts/index.md) |
| Toggle buttons or field addons | Toggles and input groups | [Groups](https://shadwick.dev/docs/components/toggles-input-groups/index.md) |
| Upload a file | `SwFileUpload`; application-owned storage | [Upload](https://shadwick.dev/docs/components/file-upload/index.md) |
| Show existing files | `SwAttachment`, `SwAttachmentGroup` | [Attachments](https://shadwick.dev/docs/components/attachments/index.md) |
| Dialog/form overlay | `SwDialog` | [Dialogs](https://shadwick.dev/docs/components/dialog/index.md) |
| Confirm an action | `SwConfirmDialog` | [Confirmation](https://shadwick.dev/docs/components/confirmation-dialog/index.md) |
| Side panel | `SwSheet` | [Sheets](https://shadwick.dev/docs/components/sheet/index.md) |
| Anchored content/help | Popover or tooltip components/behaviors | [Popover](https://shadwick.dev/docs/components/popover/index.md), [tooltip](https://shadwick.dev/docs/components/tooltip/index.md) |
| Menu actions or account navigation | Dropdown menu and `SwUserMenu` | [Menus](https://shadwick.dev/docs/components/dropdown-menu/index.md), [user menu](https://shadwick.dev/docs/components/user-menu/index.md) |
| Notifications or validation messages | Toast helpers and `SwFeedbackPanel` | [Toasts](https://shadwick.dev/docs/components/toasts/index.md), [feedback](https://shadwick.dev/docs/components/feedback/index.md) |
| Access denied, page expired, not found or internal error pages | Installed by `Shadwick.install`; `SwNotFoundPage` for the container's 404; subclass `SwErrorPage` | [Error pages](https://shadwick.dev/docs/components/error-pages/index.md) |
| Data from a sortable/paged provider | `SwDataTable`, standard Wicket columns | [Data table](https://shadwick.dev/docs/components/data-table/index.md) |
| Inline edits, CSV or column choice | Data-table options and editing columns | [Advanced tables](https://shadwick.dev/docs/components/advanced-table/index.md) |
| Independent paging | `SwPagination` and Wicket paging helpers | [Pagination](https://shadwick.dev/docs/components/pagination/index.md) |
| Workspace shell | `SwAppLayout`, `SwSidebar`, `MenuItem` | [Layouts](https://shadwick.dev/docs/components/app-layout/index.md) |
| Tabs/disclosure | `SwTabs`, accordion and collapsible controls | [Tabs](https://shadwick.dev/docs/components/tabs/index.md), [accordion](https://shadwick.dev/docs/components/accordion/index.md), [collapsible](https://shadwick.dev/docs/components/collapsible/index.md) |
| Cards, badges, avatars or loading states | Display components | [Cards](https://shadwick.dev/docs/components/cards/index.md), [badges](https://shadwick.dev/docs/components/badges/index.md), [loading](https://shadwick.dev/docs/components/loading/index.md) |
| Overlapping team members or an avatar cluster | `SwAvatarGroup`, `AvatarGroupBehavior` | [Avatars and groups](https://shadwick.dev/docs/components/avatars/index.md) |
| Rows of people, settings, notifications or files with actions (`OatList`) | `SwItemGroup` from a model, `SwItem` | [Item](https://shadwick.dev/docs/components/item/index.md) |
| Comments, a ticket conversation or an assistant chat, with a box to write in (`OatMessageList`, `OatMessageInput`) | `SwMessageList`, `SwMessageInput` | [Messages](https://shadwick.dev/docs/components/messages/index.md) |
| Sign-in form or page, with Wicket or Spring Security's form login (`OatLoginForm`) | `SwLoginForm`, the sign-in page recipe | [Sign-in form](https://shadwick.dev/docs/components/sign-in-form/index.md), [sign-in page](https://shadwick.dev/docs/layouts/sign-in/index.md) |
| Connected actions | Button groups, split buttons | [Button groups and split buttons](https://shadwick.dev/docs/components/button-groups/index.md) |
| Record details and history | Description lists, timelines | [Description lists](https://shadwick.dev/docs/components/description-list/index.md), [timelines](https://shadwick.dev/docs/components/timeline/index.md) |
| Deferred report or expensive content | `SwLazyLoadPanel` | [Lazy-loaded panels](https://shadwick.dev/docs/components/lazy-load/index.md) |
| Ordered process stages or current stage | `SwSteps` | [Steps indicator](https://shadwick.dev/docs/components/steps/index.md) |
| Pending actions and measurements | Busy controls, progress, meters, ratings | [Busy](https://shadwick.dev/docs/components/busy-controls/index.md), [progress](https://shadwick.dev/docs/components/progress/index.md), [meters](https://shadwick.dev/docs/components/meters/index.md), [ratings](https://shadwick.dev/docs/components/ratings/index.md) |

Use the [documentation index](https://shadwick.dev/llms.txt) for the remaining families and the
[live catalog](https://shadwick-production.up.railway.app/components) for runnable compositions and exact page source.
Do not translate a Shadleaf/React attribute API into Java by guesswork; inspect Shadwick's own type and guide.

Form completion: `SwFieldset` and `SwCustomField` compose native groups and compound inputs; see [fieldsets/custom fields](https://shadwick.dev/docs/components/fieldsets-custom-fields/index.md). `SwMoneyField` and `SwPercentField` use exact localized `BigDecimal` values (19 means 19%); see [money/percent](https://shadwick.dev/docs/components/money-percent/index.md). `SwRangeField` is a native single-value slider with server-validated bounds/step; see [range](https://shadwick.dev/docs/components/range/index.md).
