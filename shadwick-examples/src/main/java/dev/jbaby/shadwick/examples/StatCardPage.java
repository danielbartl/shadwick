package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.behaviors.CardBehavior;
import dev.jbaby.shadwick.components.SwButton;
import dev.jbaby.shadwick.components.SwStatCard;
import dev.jbaby.shadwick.components.ValueFormat;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.link.ExternalLink;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;

/** Dashboard figures as stat cards in an auto-fit grid; Refresh swaps in the next month's numbers over Ajax. */
public class StatCardPage extends BasePage {

    private final Model<BigDecimal> revenue = Model.of(new BigDecimal("48250.50"));
    private final Model<Double> revenueChange = Model.of(12.5);
    private final Model<ArrayList<Integer>> revenueTrend = new Model<>(new ArrayList<>(List.of(31, 35, 33, 38, 41, 44, 48)));
    private final Model<Integer> customers = Model.of(1234);
    private final Model<Double> customersChange = Model.of(-20.0);
    private WebMarkupContainer figures;

    public StatCardPage(PageParameters parameters) {
        super(parameters);
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        addFigures();
        add(SwButton.onClick("refresh", "Refresh", this::refresh)
                .setVariant(dev.jbaby.shadwick.behaviors.ButtonBehavior.Variant.OUTLINE));
        addHeadingCards();
    }

    private void addFigures() {
        figures = new WebMarkupContainer("figures");
        figures.setOutputMarkupId(true);
        add(figures);
        SwStatCard revenueCard = new SwStatCard("revenue", "Revenue", revenue)
                .setCurrency(Currency.getInstance("EUR"))
                .setChange(revenueChange)
                .setTrend(revenueTrend)
                .setHint("vs. last month");
        revenueCard.add(new ExternalLink("report", "#dashboard-example"));
        figures.add(revenueCard);
        figures.add(new SwStatCard("customers", "New customers", customers)
                .setValueFormat(ValueFormat.INTEGER)
                .setChange(customersChange)
                .setHint("Acquisition needs attention"));
        figures.add(new SwStatCard("accounts", "Active accounts", Model.of(45678))
                .setValueFormat(ValueFormat.COMPACT)
                .setChange(Model.of(12.5))
                .setHint("Strong user retention"));
        figures.add(new SwStatCard("response", "First response", Model.of("1h 12m"))
                .setChange(Model.of(8.0), false)
                .setHint("Slower than last week"));
    }

    private void addHeadingCards() {
        add(new SwStatCard("open", "Open tickets", Model.of(128))
                .setHeadingLevel(3).setSize(CardBehavior.Size.SMALL).setChange(Model.of(0)));
        add(new SwStatCard("satisfaction", "Satisfaction", Model.of(0.94))
                .setValueFormat(ValueFormat.PERCENT).setHeadingLevel(3).setSize(CardBehavior.Size.SMALL)
                .setChange((IModel<Double>) () -> 1.5));
    }

    private void refresh(AjaxRequestTarget target) {
        revenue.setObject(revenue.getObject().add(new BigDecimal("1520.25")));
        revenueChange.setObject(3.2);
        revenueTrend.getObject().add(50);
        customers.setObject(1482);
        customersChange.setObject(20.1);
        target.add(figures);
    }

    @Override
    protected String getTitle() {
        return "Stat cards";
    }
}
