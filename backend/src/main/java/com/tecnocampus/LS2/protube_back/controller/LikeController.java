package com.tecnocampus.LS2.protube_back.controller;

import com.tecnocampus.LS2.protube_back.dto.LikeResponse;
import com.tecnocampus.LS2.protube_back.services.CommentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/comments/{commentId}/like")
public class LikeController {

    private final CommentService commentService;

    public LikeController(CommentService commentService) {
        this.commentService = commentService;
    }

    @PostMapping
    public ResponseEntity<LikeResponse> likeComment(@PathVariable Long commentId, Authentication authentication) {
        return ResponseEntity.ok(commentService.likeComment(commentId, authentication.getName()));
    }

    @DeleteMapping
    public ResponseEntity<LikeResponse> unlikeComment(@PathVariable Long commentId, Authentication authentication) {
        return ResponseEntity.ok(commentService.unlikeComment(commentId, authentication.getName()));
    }
}
