package com.tecnocampus.LS2.protube_back.controller;

import com.tecnocampus.LS2.protube_back.dto.CommentRequest;
import com.tecnocampus.LS2.protube_back.dto.CommentResponse;
import com.tecnocampus.LS2.protube_back.services.CommentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/comments/{commentId}/replies")
public class ReplyController {

    private final CommentService commentService;

    public ReplyController(CommentService commentService) {
        this.commentService = commentService;
    }

    @PostMapping
    public ResponseEntity<CommentResponse> addReply(@PathVariable Long commentId,
                                                    @RequestBody CommentRequest request,
                                                    Authentication authentication) {
        String authorEmail = authentication.getName();
        CommentResponse reply = commentService.addReply(commentId, request.getText(), authorEmail);
        return ResponseEntity.status(HttpStatus.CREATED).body(reply);
    }
}
