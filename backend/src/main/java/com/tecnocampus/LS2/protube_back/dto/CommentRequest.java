package com.tecnocampus.LS2.protube_back.dto;

// Data sent by the frontend to write a comment (POST /api/videos/{id}/comments)
public class CommentRequest {

    private String text;

    // Empty constructor: needed by Jackson to read the JSON body
    public CommentRequest() {
    }

    public CommentRequest(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }
}
