package com.tecnocampus.LS2.protube_back.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// One comment as the API returns it: the author is the username (never the email)
public class CommentResponse {

    private final Long id;
    private final String text;
    private final String author;
    private final LocalDateTime createdAt;
    private final List<CommentResponse> replies;

    public CommentResponse(Long id, String text, String author, LocalDateTime createdAt) {
        this.id = id;
        this.text = text;
        this.author = author;
        this.createdAt = createdAt;
        this.replies = new ArrayList<>();
    }

    // With its replies (PG-43): a comment of the video and the answers under it
    public CommentResponse(Long id, String text, String author, LocalDateTime createdAt,
                           List<CommentResponse> replies) {
        this.id = id;
        this.text = text;
        this.author = author;
        this.createdAt = createdAt;
        this.replies = replies;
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

    public List<CommentResponse> getReplies() {
        return replies;
    }
}
