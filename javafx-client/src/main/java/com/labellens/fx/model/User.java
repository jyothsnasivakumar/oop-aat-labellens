package com.labellens.fx.model;

import com.labellens.fx.json.JsonObject;

/** A signed-in account: a shopper or a registered dietitian. */
public class User {

    private final String id;
    private final String email;
    private final String name;
    private final String role;
    private final String credentials;
    private final UserProfile profile;

    private User(String id, String email, String name, String role, String credentials, UserProfile profile) {
        this.id = id;
        this.email = email;
        this.name = name;
        this.role = role;
        this.credentials = credentials;
        this.profile = profile;
    }

    public static User fromJson(JsonObject json) {
        return new User(
                json.getString("id", json.getString("_id")),
                json.getString("email"),
                json.getString("name"),
                json.getString("role", "user"),
                json.getString("credentials"),
                UserProfile.fromJson(json.getObject("profile")));
    }

    public boolean isDietitian() { return "dietitian".equals(role); }
    public String getId() { return id; }
    public String getEmail() { return email; }
    public String getName() { return name; }
    public String getRole() { return role; }
    public String getCredentials() { return credentials; }
    public UserProfile getProfile() { return profile; }
}
