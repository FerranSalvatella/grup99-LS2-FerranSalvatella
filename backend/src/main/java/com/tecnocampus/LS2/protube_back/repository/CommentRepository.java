package com.tecnocampus.LS2.protube_back.repository;

import com.tecnocampus.LS2.protube_back.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    // The comments of one video, newest first (if two have the same date, the last saved first)
    List<Comment> findByVideoIdOrderByCreatedAtDescIdDesc(Long videoId);
}
