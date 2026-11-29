package com.tecnocampus.LS2.protube_back.repository;

import com.tecnocampus.LS2.protube_back.entity.Video;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface VideoRepository extends JpaRepository<Video, Long> {

    // Videos whose title, description or any tag contains the text (upper or lower case does not matter).
    // LEFT JOIN: videos without tags can also be found by title or description.
    // DISTINCT: a video with several matching tags must be counted only once, or the pages would be wrong.
    @Query("SELECT DISTINCT v FROM Video v LEFT JOIN v.tags t "
            + "WHERE LOWER(v.title) LIKE LOWER(CONCAT('%', :text, '%')) "
            + "OR LOWER(v.description) LIKE LOWER(CONCAT('%', :text, '%')) "
            + "OR LOWER(t) LIKE LOWER(CONCAT('%', :text, '%'))")
    Page<Video> searchByText(@Param("text") String text, Pageable pageable);

    // PG-45: the videos of one author, newest first (if two have the same date, the last saved first)
    List<Video> findByAuthorNameOrderByCreatedAtDescIdDesc(String authorName);
}
