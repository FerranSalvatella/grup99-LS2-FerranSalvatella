package com.tecnocampus.LS2.protube_back.repository;

import com.tecnocampus.LS2.protube_back.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    // The comments of one video, newest first (if two have the same date, the last saved first)
    List<Comment> findByVideoIdOrderByCreatedAtDescIdDesc(Long videoId);

    // PG-43: only the comments that are not replies, newest first
    List<Comment> findByVideoIdAndParentIsNullOrderByCreatedAtDescIdDesc(Long videoId);

    // PG-43: the replies of one comment, oldest first (like a conversation)
    List<Comment> findByParentIdOrderByCreatedAtAscIdAsc(Long parentId);

    // PG-45: how many comments a video has (replies included)
    long countByVideoId(Long videoId);
}
