package com.tecnocampus.LS2.protube_back.repository;

import com.tecnocampus.LS2.protube_back.entity.Comment;
import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.entity.Video;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DataJpaTest
@ActiveProfiles("test")
class CommentRepositoryTest {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VideoRepository videoRepository;

    private User anna;
    private Video pianoVideo;
    private Video cookingVideo;

    @BeforeEach
    void createUserAndVideos() {
        anna = new User();
        anna.setUsername("anna");
        anna.setEmail("anna@example.com");
        anna = userRepository.save(anna);
        pianoVideo = saveVideo("Relaxing piano music");
        cookingVideo = saveVideo("Cooking pasta");
    }

    @Test
    void shouldSaveACommentWithItsAuthorAndVideo() {
        Comment saved = commentRepository.save(createComment("Nice music!", pianoVideo, LocalDateTime.now()));

        Comment found = commentRepository.findById(saved.getId()).orElseThrow();

        assertNotNull(found.getId());
        assertEquals("Nice music!", found.getText());
        assertEquals("anna", found.getAuthor().getUsername());
        assertEquals("Relaxing piano music", found.getVideo().getTitle());
    }

    @Test
    void shouldFindTheCommentsOfAVideoNewestFirst() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 28, 20, 0);
        commentRepository.save(createComment("First", pianoVideo, now.minusHours(2)));
        commentRepository.save(createComment("Third", pianoVideo, now));
        commentRepository.save(createComment("Second", pianoVideo, now.minusHours(1)));

        List<Comment> comments = commentRepository.findByVideoIdOrderByCreatedAtDescIdDesc(pianoVideo.getId());

        assertEquals(List.of("Third", "Second", "First"), comments.stream().map(Comment::getText).toList());
    }

    @Test
    void shouldNotReturnTheCommentsOfAnotherVideo() {
        commentRepository.save(createComment("About piano", pianoVideo, LocalDateTime.now()));
        commentRepository.save(createComment("About pasta", cookingVideo, LocalDateTime.now()));

        List<Comment> comments = commentRepository.findByVideoIdOrderByCreatedAtDescIdDesc(cookingVideo.getId());

        assertEquals(List.of("About pasta"), comments.stream().map(Comment::getText).toList());
    }

    // ----- Replies (PG-43) -----

    @Test
    void shouldFindOnlyTheCommentsThatAreNotReplies() {
        Comment first = commentRepository.save(createComment("First", pianoVideo, LocalDateTime.now().minusHours(1)));
        Comment reply = createComment("A reply", pianoVideo, LocalDateTime.now());
        reply.setParent(first);
        commentRepository.save(reply);

        List<Comment> comments =
                commentRepository.findByVideoIdAndParentIsNullOrderByCreatedAtDescIdDesc(pianoVideo.getId());

        assertEquals(List.of("First"), comments.stream().map(Comment::getText).toList());
    }

    @Test
    void shouldFindTheRepliesOfACommentOldestFirst() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 29, 12, 0);
        Comment first = commentRepository.save(createComment("First", pianoVideo, now.minusHours(3)));
        commentRepository.save(createReply("Second reply", first, now));
        commentRepository.save(createReply("First reply", first, now.minusHours(1)));

        List<Comment> replies = commentRepository.findByParentIdOrderByCreatedAtAscIdAsc(first.getId());

        assertEquals(List.of("First reply", "Second reply"), replies.stream().map(Comment::getText).toList());
        assertEquals("First", replies.get(0).getParent().getText());
    }

    // PG-45: the number of comments of a video counts the replies too, but not the comments of other videos
    @Test
    void shouldCountTheCommentsOfAVideoWithTheReplies() {
        Comment first = commentRepository.save(createComment("First", pianoVideo, LocalDateTime.now()));
        commentRepository.save(createReply("A reply", first, LocalDateTime.now()));
        commentRepository.save(createComment("About pasta", cookingVideo, LocalDateTime.now()));

        assertEquals(2, commentRepository.countByVideoId(pianoVideo.getId()));
    }

    private Comment createReply(String text, Comment parent, LocalDateTime createdAt) {
        Comment reply = createComment(text, parent.getVideo(), createdAt);
        reply.setParent(parent);
        return reply;
    }

    private Video saveVideo(String title) {
        Video video = new Video();
        video.setTitle(title);
        video.setCreatedAt(LocalDateTime.now());
        return videoRepository.save(video);
    }

    private Comment createComment(String text, Video video, LocalDateTime createdAt) {
        Comment comment = new Comment();
        comment.setText(text);
        comment.setAuthor(anna);
        comment.setVideo(video);
        comment.setCreatedAt(createdAt);
        return comment;
    }
}
