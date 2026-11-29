package com.tecnocampus.LS2.protube_back.services;

import com.tecnocampus.LS2.protube_back.dto.CommentResponse;
import com.tecnocampus.LS2.protube_back.entity.Comment;
import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.entity.Video;
import com.tecnocampus.LS2.protube_back.repository.CommentLikeRepository;
import com.tecnocampus.LS2.protube_back.repository.CommentRepository;
import com.tecnocampus.LS2.protube_back.repository.UserRepository;
import com.tecnocampus.LS2.protube_back.repository.VideoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// PG-43: a logged user replies to a comment. There is only one level of replies.
@ExtendWith(MockitoExtension.class)
class CommentReplyServiceTest {

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private VideoRepository videoRepository;

    @Mock
    private UserRepository userRepository;

    // Needed since PG-44: the comments are listed with their likes
    @Mock
    private CommentLikeRepository commentLikeRepository;

    private CommentService commentService;

    private User anna;
    private Video pianoVideo;
    private Comment bobComment;

    @BeforeEach
    void setUp() {
        commentService = new CommentService(commentRepository, videoRepository, userRepository, commentLikeRepository);
        anna = new User();
        anna.setUsername("anna");
        anna.setEmail("anna@example.com");
        User bob = new User();
        bob.setUsername("bob");
        pianoVideo = new Video();
        pianoVideo.setTitle("Relaxing piano music");
        bobComment = new Comment();
        bobComment.setText("Nice music!");
        bobComment.setAuthor(bob);
        bobComment.setVideo(pianoVideo);
        bobComment.setCreatedAt(LocalDateTime.now().minusHours(1));
    }

    @Test
    void shouldSaveTheReplyUnderTheCommentWithItsAuthorVideoAndDate() {
        prepareTheCommentAnnaAndTheRepository(5L, bobComment);

        commentService.addReply(5L, "I agree", "anna@example.com");

        Comment saved = getSavedComment();
        assertEquals("I agree", saved.getText());
        assertSame(anna, saved.getAuthor());
        assertSame(bobComment, saved.getParent());
        assertSame(pianoVideo, saved.getVideo());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void shouldReturnTheNewReply() {
        prepareTheCommentAnnaAndTheRepository(5L, bobComment);

        CommentResponse reply = commentService.addReply(5L, "I agree", "anna@example.com");

        assertEquals("I agree", reply.getText());
        assertEquals("anna", reply.getAuthor());
    }

    @Test
    void shouldRemoveTheSpacesAroundTheText() {
        prepareTheCommentAnnaAndTheRepository(5L, bobComment);

        commentService.addReply(5L, "   I agree   ", "anna@example.com");

        assertEquals("I agree", getSavedComment().getText());
    }

    @Test
    void shouldPutAReplyToAReplyUnderTheFirstComment() {
        Comment annaReply = new Comment();
        annaReply.setText("I agree");
        annaReply.setAuthor(anna);
        annaReply.setVideo(pianoVideo);
        annaReply.setParent(bobComment);
        prepareTheCommentAnnaAndTheRepository(6L, annaReply);

        commentService.addReply(6L, "Me too", "anna@example.com");

        assertSame(bobComment, getSavedComment().getParent());
    }

    @Test
    void shouldFailWhenTheCommentDoesNotExist() {
        when(commentRepository.findById(99L)).thenReturn(Optional.empty());

        CommentNotFoundException error = assertThrows(CommentNotFoundException.class,
                () -> commentService.addReply(99L, "I agree", "anna@example.com"));

        assertEquals("Comment not found: 99", error.getMessage());
        verify(commentRepository, never()).save(any(Comment.class));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectAnEmptyReply(String emptyText) {
        InvalidCommentException error = assertThrows(InvalidCommentException.class,
                () -> commentService.addReply(5L, emptyText, "anna@example.com"));

        assertEquals("The comment cannot be empty", error.getMessage());
        verify(commentRepository, never()).save(any(Comment.class));
    }

    @Test
    void shouldRejectAReplyLongerThan1000Characters() {
        InvalidCommentException error = assertThrows(InvalidCommentException.class,
                () -> commentService.addReply(5L, "a".repeat(1001), "anna@example.com"));

        assertEquals("The comment is too long (max 1000 characters)", error.getMessage());
        verify(commentRepository, never()).save(any(Comment.class));
    }

    // ----- Helpers -----

    private void prepareTheCommentAnnaAndTheRepository(Long commentId, Comment comment) {
        when(commentRepository.findById(commentId)).thenReturn(Optional.of(comment));
        when(userRepository.findByEmail("anna@example.com")).thenReturn(Optional.of(anna));
        when(commentRepository.save(any(Comment.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Comment getSavedComment() {
        ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
        verify(commentRepository).save(captor.capture());
        return captor.getValue();
    }
}
