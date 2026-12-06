package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.behaviors.ModeBehavior;
import dev.jbaby.shadwick.components.SwLoginForm;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.markup.head.CssHeaderItem;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.html.TransparentWebMarkupContainer;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.model.IModel;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.request.resource.CssResourceReference;

/**
 * Layout recipe "Sign-in page": a public page without the application's layout, the sign-in form in a card in the
 * middle. Any email with the password "lantern" signs in, and goes on to the page the visitor wanted, or home.
 */
public class SignInPage extends WebPage {

    static final CssResourceReference CSS = new CssResourceReference(SignInPage.class, "SignInPage.css");

    public SignInPage(PageParameters parameters) {
        super(parameters);
    }

    @Override
    protected void onInitialize() {
        super.onInitialize();
        TransparentWebMarkupContainer html = new TransparentWebMarkupContainer("html");
        html.add(AttributeModifier.replace("lang", (IModel<String>) () -> getLocale().toLanguageTag()));
        html.add(new ModeBehavior());
        add(html);
        add(SwLoginForm.signIn("login", (email, password) -> "lantern".equals(password))
                .setUsernameLabel("Email")
                .setRememberMe(true)
                .setForgotPasswordLink(ResetPasswordPage.class));
    }

    @Override
    public void renderHead(IHeaderResponse response) {
        super.renderHead(response);
        response.render(CssHeaderItem.forReference(CSS));
    }
}
