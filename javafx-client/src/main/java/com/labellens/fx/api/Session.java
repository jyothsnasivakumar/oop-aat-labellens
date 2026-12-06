package com.labellens.fx.api;

import com.labellens.fx.model.Region;
import com.labellens.fx.model.User;

import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * Who is signed in, which region is selected and which server to talk to.
 * The token, region and server address are kept between runs with java.util.prefs.
 */
public final class Session {

    private static final Session INSTANCE = new Session();

    private static final String KEY_TOKEN = "token";
    private static final String KEY_REGION = "region";
    private static final String KEY_SERVER = "serverUrl";
    public static final String DEFAULT_SERVER = "http://localhost:3000";

    private final Preferences prefs = Preferences.userNodeForPackage(Session.class);
    private final List<Runnable> listeners = new ArrayList<>();
    private User user;

    private Session() { }

    public static Session get() {
        return INSTANCE;
    }

    public String getToken() { return prefs.get(KEY_TOKEN, null); }

    public User getUser() { return user; }

    public boolean isLoggedIn() { return user != null; }

    public void signIn(String token, User user) {
        prefs.put(KEY_TOKEN, token);
        setUser(user);
    }

    /** Replaces the user (e.g. after a profile update) and tells listeners. */
    public void setUser(User user) {
        this.user = user;
        if (user != null && !user.getProfile().getRegion().isEmpty()) {
            prefs.put(KEY_REGION, user.getProfile().getRegion());
        }
        fireChanged();
    }

    public void signOut() {
        prefs.remove(KEY_TOKEN);
        user = null;
        fireChanged();
    }

    public String getRegion() { return prefs.get(KEY_REGION, Region.DEFAULT); }

    public void setRegion(String code) { prefs.put(KEY_REGION, code); }

    public String getServerUrl() { return prefs.get(KEY_SERVER, DEFAULT_SERVER); }

    public void setServerUrl(String url) {
        String clean = url.trim();
        while (clean.endsWith("/")) clean = clean.substring(0, clean.length() - 1);
        prefs.put(KEY_SERVER, clean.isEmpty() ? DEFAULT_SERVER : clean);
    }

    /** Runs the callback (on the JavaFX thread) whenever the user signs in, signs out or changes. */
    public void addListener(Runnable listener) { listeners.add(listener); }

    private void fireChanged() {
        listeners.forEach(Runnable::run);
    }
}
