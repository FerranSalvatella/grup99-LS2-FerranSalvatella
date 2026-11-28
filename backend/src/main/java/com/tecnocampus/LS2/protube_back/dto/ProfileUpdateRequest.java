package com.tecnocampus.LS2.protube_back.dto;

// Data sent by the frontend to change a profile (PUT /api/users/{username})
public class ProfileUpdateRequest {

    private String description;
    private String avatarUrl;

    // Empty constructor: needed by Jackson to read the JSON body
    public ProfileUpdateRequest() {
    }

    public ProfileUpdateRequest(String description, String avatarUrl) {
        this.description = description;
        this.avatarUrl = avatarUrl;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }
}
