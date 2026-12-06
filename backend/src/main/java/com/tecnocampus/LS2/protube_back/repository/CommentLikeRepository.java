package com.tecnocampus.LS2.protube_back.repository;

import com.tecnocampus.LS2.protube_back.entity.Comment;
import com.tecnocampus.LS2.protube_back.entity.CommentLike;
import com.tecnocampus.LS2.protube_back.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CommentLikeRepository extends JpaRepository<CommentLike, Long> {

    // How many likes a comment has
    long countByComment(Comment comment);

    // The like of this user on this comment, if there is one
    Optional<CommentLike> findByCommentAndUser(Comment comment, User user);

    // PG-45: how many likes all the comments (and replies) of a video have together
    long countByCommentVideoId(Long videoId);
}
