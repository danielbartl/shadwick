package dev.jbaby.shadwick.examples;

import dev.jbaby.shadwick.ThemeStore;
import org.apache.wicket.MetaDataKey;
import org.apache.wicket.Session;

/** Keeps the theme a visitor picked in their session; until then, they see the default (none). */
public class SessionThemeStore implements ThemeStore {

    private static final MetaDataKey<String> THEME = new MetaDataKey<>() {};

    @Override
    public String load() {
        return Session.exists() ? Session.get().getMetaData(THEME) : null;
    }

    @Override
    public void save(String name) {
        Session session = Session.get();
        session.bind();
        session.setMetaData(THEME, name);
    }
}
