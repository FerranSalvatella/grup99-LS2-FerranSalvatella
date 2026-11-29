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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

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

    @BeforeEach
    void setUp() {
        commentService = new CommentService(commentRepository, videoRepository, userRepository, commentLikeRepository);
        anna = new User();
        anna.setUsername("anna");
        anna.setEmail("anna@example.com");
        pianoVideo = new Video();
        pianoVideo.setTitle("Relaxing piano music");
    }

    // ----- List the comments of a video -----

    @Test
    void shouldReturnTheCommentsOfAVideoInTheOrderOfTheRepository() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 28, 20, 0);
        when(videoRepository.findById(1L)).thenReturn(Optional.of(pianoVideo));
        when(commentRepository.findByVideoIdAndParentIsNullOrderByCreatedAtDescIdDesc(1L)).thenReturn(List.of(
                createComment("Newest", now), createComment("Oldest", now.minusHours(1))));
        when(commentRepository.findByParentIdOrderByCreatedAtAscIdAsc(any())).thenReturn(List.of());

        List<CommentResponse> comments = commentService.getComments(1L);

        assertEquals(2, comments.size());
        assertEquals("Newest", comments.get(0).getText());
        assertEquals("anna", comments.get(0).getAuthor());
        assertEquals(now, comments.get(0).getCreatedAt());
        assertEquals("Oldest", comments.get(1).getText());
    }

    @Test
    void shouldReturnAnEmptyListWhenTheVideoHasNoComments() {
        when(videoRepository.findById(1L)).thenReturn(Optional.of(pianoVideo));
        when(commentRepository.findByVideoIdAndParentIsNullOrderByCreatedAtDescIdDesc(1L)).thenReturn(List.of());

        assertTrue(commentService.getComments(1L).isEmpty());
    }

    @Test
    void shouldFailToListWhenTheVideoDoesNotExist() {
        when(videoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(VideoNotFoundException.class, () -> commentService.getComments(99L));
    }

    @Test
    void shouldGiveTheRepliesOfEachCommentUnderIt() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 29, 12, 0);
        Comment first = createComment("First", now.minusHours(2));
        when(videoRepository.findById(1L)).thenReturn(Optional.of(pianoVideo));
        when(commentRepository.findByVideoIdAndParentIsNullOrderByCreatedAtDescIdDesc(1L)).thenReturn(List.of(first));
        when(commentRepository.findByParentIdOrderByCreatedAtAscIdAsc(any())).thenReturn(List.of(
                createComment("A reply", now.minusHours(1)), createComment("Another reply", now)));

        List<CommentResponse> comments = commentService.getComments(1L);

        assertEquals(1, comments.size());
        assertEquals(2, comments.get(0).getReplies().size());
        assertEquals("A reply", comments.get(0).getReplies().get(0).getText());
        assertEquals("Another reply", comments.get(0).getReplies().get(1).getText());
    }

    // ----- Write a comment -----

    @Test
    void shouldSaveTheCommentWithItsAuthorVideoAndDate() {
        prepareAnnaPianoAndTheRepository();

        commentService.addComment(1L, "Nice music!", "anna@example.com");

        Comment saved = getSavedComment();
        assertEquals("Nice music!", saved.getText());
        assertSame(anna, saved.getAuthor());
        assertSame(pianoVideo, saved.getVideo());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void shouldReturnTheNewComment() {
        prepareAnnaPianoAndTheRepository();

        CommentResponse response = commentService.addComment(1L, "Nice music!", "anna@example.com");

        assertEquals("Nice music!", response.getText());
        assertEquals("anna", response.getAuthor());
        assertNotNull(response.getCreatedAt());
    }

    @Test
    void shouldRemoveTheSpacesAroundTheText() {
        prepareAnnaPianoAndTheRepository();

        commentService.addComment(1L, "   Nice music!   ", "anna@example.com");

        assertEquals("Nice music!", getSavedComment().getText());
    }

    @Test
    void shouldAcceptACommentOf1000Characters() {
        prepareAnnaPianoAndTheRepository();

        CommentResponse response = commentService.addComment(1L, "a".repeat(1000), "anna@example.com");

        assertEquals(1000, response.getText().length());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectAnEmptyComment(String emptyText) {
        InvalidCommentException error = assertThrows(InvalidCommentException.class,
                () -> commentService.addComment(1L, emptyText, "anna@example.com"));

        assertEquals("The comment cannot be empty", error.getMessage());
        verify(commentRepository, never()).save(any(Comment.class));
    }

    @Test
    void shouldRejectACommentLongerThan1000Characters() {
        InvalidCommentException error = assertThrows(InvalidCommentException.class,
                () -> commentService.addComment(1L, "a".repeat(1001), "anna@example.com"));

        assertEquals("The comment is too long (max 1000 characters)", error.getMessage());
        verify(commentRepository, never()).save(any(Comment.class));
    }

    @Test
    void shouldFailToWriteWhenTheVideoDoesNotExist() {
        when(videoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(VideoNotFoundException.class,
                () -> commentService.addComment(99L, "Nice music!", "anna@example.com"));
        verify(commentRepository, never()).save(any(Comment.class));
    }

    // ----- Helpers -----

    private void prepareAnnaPianoAndTheRepository() {
        when(videoRepository.findById(1L)).thenReturn(Optional.of(pianoVideo));
        when(userRepository.findByEmail("anna@example.com")).thenReturn(Optional.of(anna));
        when(commentRepository.save(any(Comment.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Comment getSavedComment() {
        ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
        verify(commentRepository).save(captor.capture());
        return captor.getValue();
    }

    private Comment createComment(String text, LocalDateTime createdAt) {
        Comment comment = new Comment();
        comment.setText(text);
        comment.setAuthor(anna);
        comment.setVideo(pianoVideo);
        comment.setCreatedAt(createdAt);
        return comment;
    }
}
