package com.tecnocampus.LS2.protube_back.services;

import com.tecnocampus.LS2.protube_back.dto.CommentResponse;
import com.tecnocampus.LS2.protube_back.dto.LikeResponse;
import com.tecnocampus.LS2.protube_back.entity.Comment;
import com.tecnocampus.LS2.protube_back.entity.CommentLike;
import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.entity.Video;
import com.tecnocampus.LS2.protube_back.repository.CommentLikeRepository;
import com.tecnocampus.LS2.protube_back.repository.CommentRepository;
import com.tecnocampus.LS2.protube_back.repository.UserRepository;
import com.tecnocampus.LS2.protube_back.repository.VideoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// PG-44: like and unlike a comment, and the likes in the list of comments
@ExtendWith(MockitoExtension.class)
class CommentLikeServiceTest {

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private VideoRepository videoRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CommentLikeRepository commentLikeRepository;

    private CommentService commentService;

    private User anna;
    private Comment bobComment;

    @BeforeEach
    void setUp() {
        commentService = new CommentService(commentRepository, videoRepository, userRepository, commentLikeRepository);
        anna = new User();
        anna.setUsername("anna");
        anna.setEmail("anna@example.com");
        User bob = new User();
        bob.setUsername("bob");
        Video video = new Video();
        video.setTitle("Relaxing piano music");
        bobComment = new Comment();
        bobComment.setText("Nice music!");
        bobComment.setAuthor(bob);
        bobComment.setVideo(video);
        bobComment.setCreatedAt(LocalDateTime.now());
    }

    // ----- Like -----

    @Test
    void shouldSaveTheLikeOfTheUser() {
        prepareTheCommentAndAnna();
        when(commentLikeRepository.findByCommentAndUser(bobComment, anna)).thenReturn(Optional.empty());
        when(commentLikeRepository.countByComment(bobComment)).thenReturn(1L);

        LikeResponse response = commentService.likeComment(5L, "anna@example.com");

        ArgumentCaptor<CommentLike> captor = ArgumentCaptor.forClass(CommentLike.class);
        verify(commentLikeRepository).save(captor.capture());
        assertSame(anna, captor.getValue().getUser());
        assertSame(bobComment, captor.getValue().getComment());
        assertEquals(1, response.getLikeCount());
        assertTrue(response.isLikedByMe());
    }

    @Test
    void shouldNotSaveASecondLikeOfTheSameUser() {
        prepareTheCommentAndAnna();
        when(commentLikeRepository.findByCommentAndUser(bobComment, anna))
                .thenReturn(Optional.of(new CommentLike(anna, bobComment)));
        when(commentLikeRepository.countByComment(bobComment)).thenReturn(1L);

        LikeResponse response = commentService.likeComment(5L, "anna@example.com");

        verify(commentLikeRepository, never()).save(any(CommentLike.class));
        assertEquals(1, response.getLikeCount());
        assertTrue(response.isLikedByMe());
    }

    // ----- Unlike -----

    @Test
    void shouldRemoveTheLikeOfTheUser() {
        prepareTheCommentAndAnna();
        CommentLike annaLike = new CommentLike(anna, bobComment);
        when(commentLikeRepository.findByCommentAndUser(bobComment, anna)).thenReturn(Optional.of(annaLike));
        when(commentLikeRepository.countByComment(bobComment)).thenReturn(0L);

        LikeResponse response = commentService.unlikeComment(5L, "anna@example.com");

        verify(commentLikeRepository).delete(annaLike);
        assertEquals(0, response.getLikeCount());
        assertFalse(response.isLikedByMe());
    }

    @Test
    void shouldDoNothingWhenUnlikingACommentThatWasNotLiked() {
        prepareTheCommentAndAnna();
        when(commentLikeRepository.findByCommentAndUser(bobComment, anna)).thenReturn(Optional.empty());
        when(commentLikeRepository.countByComment(bobComment)).thenReturn(0L);

        LikeResponse response = commentService.unlikeComment(5L, "anna@example.com");

        verify(commentLikeRepository, never()).delete(any(CommentLike.class));
        assertEquals(0, response.getLikeCount());
        assertFalse(response.isLikedByMe());
    }

    @Test
    void shouldFailToLikeAnUnknownComment() {
        when(commentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(CommentNotFoundException.class, () -> commentService.likeComment(99L, "anna@example.com"));
        verify(commentLikeRepository, never()).save(any(CommentLike.class));
    }

    @Test
    void shouldFailToUnlikeAnUnknownComment() {
        when(commentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(CommentNotFoundException.class, () -> commentService.unlikeComment(99L, "anna@example.com"));
    }

    // ----- Likes in the list of comments -----

    @Test
    void shouldGiveTheLikesOfEachCommentAndIfTheLoggedUserLikesIt() {
        Video video = bobComment.getVideo();
        when(videoRepository.findById(1L)).thenReturn(Optional.of(video));
        when(commentRepository.findByVideoIdAndParentIsNullOrderByCreatedAtDescIdDesc(1L)).thenReturn(List.of(bobComment));
        when(commentRepository.findByParentIdOrderByCreatedAtAscIdAsc(any())).thenReturn(List.of());
        when(userRepository.findByEmail("anna@example.com")).thenReturn(Optional.of(anna));
        when(commentLikeRepository.countByComment(bobComment)).thenReturn(3L);
        when(commentLikeRepository.findByCommentAndUser(bobComment, anna))
                .thenReturn(Optional.of(new CommentLike(anna, bobComment)));

        List<CommentResponse> comments = commentService.getComments(1L, "anna@example.com");

        assertEquals(3, comments.get(0).getLikeCount());
        assertTrue(comments.get(0).isLikedByMe());
    }

    @Test
    void shouldGiveTheLikesButNotLikedByMeToAVisitor() {
        Video video = bobComment.getVideo();
        when(videoRepository.findById(1L)).thenReturn(Optional.of(video));
        when(commentRepository.findByVideoIdAndParentIsNullOrderByCreatedAtDescIdDesc(1L)).thenReturn(List.of(bobComment));
        when(commentRepository.findByParentIdOrderByCreatedAtAscIdAsc(any())).thenReturn(List.of());
        when(commentLikeRepository.countByComment(bobComment)).thenReturn(3L);

        // A visitor has no email (null)
        List<CommentResponse> comments = commentService.getComments(1L, null);

        assertEquals(3, comments.get(0).getLikeCount());
        assertFalse(comments.get(0).isLikedByMe());
        verify(userRepository, never()).findByEmail(anyString());
    }

    // ----- Helpers -----

    private void prepareTheCommentAndAnna() {
        when(commentRepository.findById(5L)).thenReturn(Optional.of(bobComment));
        when(userRepository.findByEmail("anna@example.com")).thenReturn(Optional.of(anna));
    }
}
