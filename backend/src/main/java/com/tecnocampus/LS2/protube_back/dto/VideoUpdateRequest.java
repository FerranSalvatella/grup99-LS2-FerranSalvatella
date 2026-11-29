package com.tecnocampus.LS2.protube_back.dto;

import java.util.ArrayList;
import java.util.List;

// Data sent by the frontend to change the info of a video (PUT /api/videos/{id})
public class VideoUpdateRequest {

    private String title;
    private String description;
    private String category;
    private List<String> tags = new ArrayList<>();

    // Empty constructor: needed by Jackson to read the JSON body
    public VideoUpdateRequest() {
    }

    public VideoUpdateRequest(String title, String description, String category, List<String> tags) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.tags = tags;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }
}
