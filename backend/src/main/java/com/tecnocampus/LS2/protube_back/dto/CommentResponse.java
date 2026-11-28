package com.tecnocampus.LS2.protube_back.dto;

import java.time.LocalDateTime;

// One comment as the API returns it: the author is the username (never the email)
public class CommentResponse {

    private final Long id;
    private final String text;
    private final String author;
    private final LocalDateTime createdAt;

    public CommentResponse(Long id, String text, String author, LocalDateTime createdAt) {
        this.id = id;
        this.text = text;
        this.author = author;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    public String getAuthor() {
        return author;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
