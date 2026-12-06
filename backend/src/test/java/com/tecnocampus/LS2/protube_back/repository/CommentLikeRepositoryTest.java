package com.tecnocampus.LS2.protube_back.repository;

import com.tecnocampus.LS2.protube_back.entity.Comment;
import com.tecnocampus.LS2.protube_back.entity.CommentLike;
import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.entity.Video;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("test")
class CommentLikeRepositoryTest {

    @Autowired
    private CommentLikeRepository commentLikeRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VideoRepository videoRepository;

    private User anna;
    private User bob;
    private Comment comment;

    @BeforeEach
    void createUsersAndAComment() {
        anna = saveUser("anna");
        bob = saveUser("bob");
        Video video = new Video();
        video.setTitle("Relaxing piano music");
        video.setCreatedAt(LocalDateTime.now());
        video = videoRepository.save(video);
        comment = new Comment();
        comment.setText("Nice music!");
        comment.setAuthor(bob);
        comment.setVideo(video);
        comment.setCreatedAt(LocalDateTime.now());
        comment = commentRepository.save(comment);
    }

    @Test
    void shouldCountTheLikesOfAComment() {
        commentLikeRepository.save(new CommentLike(anna, comment));
        commentLikeRepository.save(new CommentLike(bob, comment));

        assertEquals(2, commentLikeRepository.countByComment(comment));
    }

    @Test
    void shouldFindTheLikeOfAUserOnAComment() {
        commentLikeRepository.save(new CommentLike(anna, comment));

        assertTrue(commentLikeRepository.findByCommentAndUser(comment, anna).isPresent());
        assertFalse(commentLikeRepository.findByCommentAndUser(comment, bob).isPresent());
    }

    @Test
    void shouldNotSaveTwoLikesOfTheSameUserOnTheSameComment() {
        commentLikeRepository.saveAndFlush(new CommentLike(anna, comment));

        CommentLike secondLike = new CommentLike(anna, comment);

        assertThrows(DataIntegrityViolationException.class, () -> commentLikeRepository.saveAndFlush(secondLike));
    }

    // PG-45: the likes of a video are the likes of all its comments and replies, not of other videos
    @Test
    void shouldCountTheLikesOfAllTheCommentsOfAVideo() {
        Comment reply = new Comment();
        reply.setText("Thanks!");
        reply.setAuthor(anna);
        reply.setVideo(comment.getVideo());
        reply.setParent(comment);
        reply.setCreatedAt(LocalDateTime.now());
        reply = commentRepository.save(reply);
        Comment commentOnOtherVideo = saveCommentOnANewVideo();
        commentLikeRepository.save(new CommentLike(anna, comment));
        commentLikeRepository.save(new CommentLike(bob, comment));
        commentLikeRepository.save(new CommentLike(bob, reply));
        commentLikeRepository.save(new CommentLike(anna, commentOnOtherVideo));

        assertEquals(3, commentLikeRepository.countByCommentVideoId(comment.getVideo().getId()));
    }

    private Comment saveCommentOnANewVideo() {
        Video otherVideo = new Video();
        otherVideo.setTitle("Cooking pasta");
        otherVideo.setCreatedAt(LocalDateTime.now());
        otherVideo = videoRepository.save(otherVideo);
        Comment other = new Comment();
        other.setText("Yummy");
        other.setAuthor(bob);
        other.setVideo(otherVideo);
        other.setCreatedAt(LocalDateTime.now());
        return commentRepository.save(other);
    }

    private User saveUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        return userRepository.save(user);
    }
}
