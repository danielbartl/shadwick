package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.Sw;
import dev.jbaby.shadwick.behaviors.ButtonBehavior;
import dev.jbaby.shadwick.behaviors.ItemBehavior;
import dev.jbaby.shadwick.behaviors.ItemGroupBehavior;
import dev.jbaby.shadwick.behaviors.ItemMediaBehavior;
import dev.jbaby.shadwick.components.SwAvatar;
import dev.jbaby.shadwick.components.SwEmptyState;
import dev.jbaby.shadwick.components.SwIcon;
import dev.jbaby.shadwick.components.SwItem;
import dev.jbaby.shadwick.components.SwItemGroup;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Fragment;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.request.resource.PackageResourceReference;

import java.io.Serializable;
import java.util.List;

/**
 * Items: variants and sizes, a setting with an action, a team that links to its people, notifications with
 * separators, a grid with pictures, your own markup and an empty group.
 */
public class ItemPage extends BasePage {

    record Person(String slug, String name, String role) implements Serializable {}

    record Notice(String icon, String title, String text) implements Serializable {}

    record Picture(String file, String title, String size) implements Serializable {}

    static final List<Person> TEAM = List.of(
            new Person("ada", "Ada Lovelace", "Support lead"),
            new Person("grace", "Grace Hopper", "Billing specialist"),
            new Person("alan", "Alan Turing", "On call this week"));

    static final List<Notice> NOTICES = List.of(
            new Notice("mail", "New reply on ticket #1042", "Grace answered the customer and set the ticket to pending."),
            new Notice("credit-card", "Invoice paid",
                    "Clover Studio paid invoice 2026-118 for the yearly plan, including the three seats added in"
                            + " November, the priority support add-on and the archived mailbox storage, which is"
                            + " billed per gigabyte from now on. The receipt went to the billing contact, a copy is in"
                            + " the customer's documents, and the next invoice is due on the first of December next"
                            + " year, when the seats renew with the plan and the storage is billed for the year."),
            new Notice("calendar", "Rota changed", "Alan covers the weekend shift."));

    static final List<Picture> PICTURES = List.of(
            new Picture("attachment-landscape.svg", "Hills at dawn", "1.2 MB"),
            new Picture("avatar.svg", "Profile picture", "18 KB"),
            new Picture("attachment-landscape.svg", "Hills again", "1.1 MB"));

    private final IModel<String> status = Model.of("");

    public ItemPage(PageParameters parameters) {
        super(parameters);
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        add(Sw.Behaviors.toasts());
        addSelectedPerson();
        addVariants();
        addSizes();
        addSetting();
        addTeam();
        addNotifications();
        addGallery();
        addOwnMarkup();
        add(new SwItemGroup<>("empty", Model.ofList(List.<Person>of()), Person::name)
                .setEmptyState(id -> new SwEmptyState(id, "No one yet", "Invite your team to share the inbox.")));
    }

    private void addSelectedPerson() {
        String slug = getPageParameters().get("person").toOptionalString();
        String name = TEAM.stream().filter(p -> p.slug().equals(slug)).map(Person::name).findFirst().orElse(null);
        add(new Label("selected", "Showing " + name).setVisible(name != null));
    }

    private void addVariants() {
        add(new SwItem("variantDefault", "Default").setDescription("No border and no background.")
                .addAction("Open", target -> Sw.toast(target, "Opened the default item")));
        add(new SwItem("variantOutline", "Outline").setDescription("A border around the item.")
                .setVariant(ItemBehavior.Variant.OUTLINE)
                .addAction("Open", target -> Sw.toast(target, "Opened the outline item")));
        add(new SwItem("variantMuted", "Muted").setDescription("A muted background.")
                .setVariant(ItemBehavior.Variant.MUTED)
                .addAction("Open", target -> Sw.toast(target, "Opened the muted item")));
    }

    private void addSizes() {
        add(new SwItem("sizeDefault", "Default size").setIcon("inbox").setVariant(ItemBehavior.Variant.OUTLINE));
        add(new SwItem("sizeSmall", "Small").setIcon("inbox").setVariant(ItemBehavior.Variant.OUTLINE)
                .setSize(ItemBehavior.Size.SMALL));
        add(new SwItem("sizeExtraSmall", "Extra small").setIcon("inbox").setVariant(ItemBehavior.Variant.OUTLINE)
                .setSize(ItemBehavior.Size.EXTRA_SMALL));
    }

    private void addSetting() {
        add(new Label("status", status).setOutputMarkupId(true));
        add(new SwItem("twoFactor", "Two-factor authentication")
                .setDescription("Ask for a code from an authenticator app at every sign-in.")
                .setIcon("shield-check")
                .setVariant(ItemBehavior.Variant.OUTLINE)
                .addAction("Enable", target -> {
                    status.setObject("Two-factor authentication is on.");
                    target.add(get("status"));
                }));
    }

    private void addTeam() {
        add(new SwItemGroup<>("team", Model.ofList(TEAM), Person::name)
                .setDescription(Person::role)
                .setMedia((id, person) -> new SwAvatar(id, SwAvatar.initialsOf(person.getObject().name())))
                .addAction("Message", (target, person) -> Sw.toast(target, "Message to " + person.name()))
                .setLink(ItemPage.class, person -> new PageParameters().set("person", person.slug()))
                .setVariant(ItemBehavior.Variant.OUTLINE));
    }

    private void addNotifications() {
        add(new SwItemGroup<>("notifications", Model.ofList(NOTICES), Notice::title)
                .setDescription(Notice::text)
                .setIcon(Notice::icon)
                .setSeparators(true)
                .setOnClick((target, notice) -> Sw.toast(target, "Opened: " + notice.title())));
    }

    private void addGallery() {
        add(new SwItemGroup<>("gallery", Model.ofList(PICTURES), Picture::title)
                .setDescription(Picture::size)
                .setLayout(ItemGroupBehavior.Layout.GRID)
                .setVariant(ItemBehavior.Variant.OUTLINE)
                .setSize(ItemBehavior.Size.SMALL)
                .setHeader((id, picture) -> {
                    Fragment cover = new Fragment(id, "cover", this);
                    String url = urlFor(new PackageResourceReference(ItemPage.class, picture.getObject().file()), null).toString();
                    cover.add(new WebMarkupContainer("img").add(AttributeModifier.replace("src", url)));
                    return cover;
                })
                .setLink(picture -> "#gallery-heading"));
    }

    private void addOwnMarkup() {
        WebMarkupContainer list = new WebMarkupContainer("own");
        list.add(Sw.Behaviors.itemGroup());
        WebMarkupContainer item = new WebMarkupContainer("ownItem");
        item.add(Sw.Behaviors.item().setVariant(ItemBehavior.Variant.MUTED).setSize(ItemBehavior.Size.SMALL));
        WebMarkupContainer media = new WebMarkupContainer("ownMedia");
        media.add(Sw.Behaviors.itemMedia().setVariant(ItemMediaBehavior.Variant.ICON));
        media.add(new SwIcon("ownIcon", "inbox"));
        item.add(media);
        item.add(new WebMarkupContainer("ownSettings").add(Sw.Behaviors.button()
                .setVariant(ButtonBehavior.Variant.OUTLINE).setSize(ButtonBehavior.Size.SMALL)));
        item.add(new WebMarkupContainer("ownTitle").add(Sw.Behaviors.itemTitle().setHeadingLevel(3)));
        list.add(item);
        add(list);
    }

    @Override
    protected void onDetach() {
        status.detach();
        super.onDetach();
    }

    @Override
    protected String getTitle() {
        return "Item";
    }
}
