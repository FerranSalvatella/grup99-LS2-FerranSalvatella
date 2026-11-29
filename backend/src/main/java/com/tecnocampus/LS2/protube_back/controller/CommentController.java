package com.tecnocampus.LS2.protube_back.controller;

import com.tecnocampus.LS2.protube_back.dto.CommentRequest;
import com.tecnocampus.LS2.protube_back.dto.CommentResponse;
import com.tecnocampus.LS2.protube_back.services.CommentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/videos/{videoId}/comments")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping
    public ResponseEntity<List<CommentResponse>> getComments(@PathVariable Long videoId,
                                                             Authentication authentication) {
        String loggedEmail = null;
        if (authentication != null) {
            loggedEmail = authentication.getName();
        }
        return ResponseEntity.ok(commentService.getComments(videoId, loggedEmail));
    }

    @PostMapping
    public ResponseEntity<CommentResponse> addComment(@PathVariable Long videoId,
                                                      @RequestBody CommentRequest request,
                                                      Authentication authentication) {
        String authorEmail = authentication.getName();
        CommentResponse comment = commentService.addComment(videoId, request.getText(), authorEmail);
        return ResponseEntity.status(HttpStatus.CREATED).body(comment);
    }
}
