package com.tecnocampus.LS2.protube_back.dto;

// Public profile of a user (GET /api/users/{username}). Anybody can see it, so it has no email.
public class ProfileResponse {

    private final String username;
    private final String description;
    private final String avatarUrl;

    public ProfileResponse(String username, String description, String avatarUrl) {
        this.username = username;
        this.description = description;
        this.avatarUrl = avatarUrl;
    }

    public String getUsername() {
        return username;
    }

    public String getDescription() {
        return description;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }
}
