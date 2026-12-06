package com.tecnocampus.LS2.protube_back.controller;

import com.tecnocampus.LS2.protube_back.entity.Comment;
import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.entity.Video;
import com.tecnocampus.LS2.protube_back.repository.CommentLikeRepository;
import com.tecnocampus.LS2.protube_back.repository.CommentRepository;
import com.tecnocampus.LS2.protube_back.repository.UserRepository;
import com.tecnocampus.LS2.protube_back.repository.VideoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// GET and POST /api/videos/{id}/comments with the whole application and the real session
@SpringBootTest({
        "pro_tube.store.dir=/tmp/",
        "pro_tube.load_initial_data=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CommentApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CommentLikeRepository commentLikeRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String commentsUrl;

    @BeforeEach
    void createAnnaAndAVideo() {
        deleteAllComments();
        userRepository.deleteAll();
        User anna = new User();
        anna.setUsername("anna");
        anna.setEmail("anna@example.com");
        anna.setPasswordHash(passwordEncoder.encode("secret123"));
        userRepository.save(anna);
        Video video = new Video();
        video.setTitle("Relaxing piano music");
        video.setCreatedAt(LocalDateTime.now());
        Long videoId = videoRepository.save(video).getId();
        commentsUrl = "/api/videos/" + videoId + "/comments";
    }

    // Other test classes delete the users: the comments that point to them must be deleted first
    @AfterEach
    void deleteTheComments() {
        deleteAllComments();
    }

    // The replies first: a comment cannot be deleted while a reply points to it (PG-43)
    private void deleteAllComments() {
        // The likes first: they point to the comments (PG-44)
        commentLikeRepository.deleteAll();
        List<Comment> replies = commentRepository.findAll().stream()
                .filter(comment -> comment.getParent() != null)
                .toList();
        commentRepository.deleteAll(replies);
        commentRepository.deleteAll();
    }

    @Test
    void anybodyCanReadTheCommentsWithoutLogin() throws Exception {
        mockMvc.perform(get(commentsUrl))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void writingACommentNeedsLogin() throws Exception {
        mockMvc.perform(post(commentsUrl).contentType(MediaType.APPLICATION_JSON).content(commentBody("Hello")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aLoggedUserWritesACommentAndItIsListedFirst() throws Exception {
        MockHttpSession annaSession = logInAsAnna();

        mockMvc.perform(post(commentsUrl).session(annaSession)
                        .contentType(MediaType.APPLICATION_JSON).content(commentBody("First comment")));
        mockMvc.perform(post(commentsUrl).session(annaSession)
                        .contentType(MediaType.APPLICATION_JSON).content(commentBody("Second comment")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.text").value("Second comment"))
                .andExpect(jsonPath("$.author").value("anna"))
                .andExpect(jsonPath("$.createdAt").exists());

        mockMvc.perform(get(commentsUrl))
                .andExpect(jsonPath("$[0].text").value("Second comment"))
                .andExpect(jsonPath("$[1].text").value("First comment"));
    }

    @Test
    void anEmptyCommentAnswers400() throws Exception {
        MockHttpSession annaSession = logInAsAnna();

        mockMvc.perform(post(commentsUrl).session(annaSession)
                        .contentType(MediaType.APPLICATION_JSON).content(commentBody("   ")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void theCommentsOfAnUnknownVideoAnswer404() throws Exception {
        mockMvc.perform(get("/api/videos/999999/comments"))
                .andExpect(status().isNotFound());
    }

    // ----- Replies (PG-43) -----

    @Test
    void replyingNeedsLogin() throws Exception {
        mockMvc.perform(post("/api/comments/1/replies").contentType(MediaType.APPLICATION_JSON)
                        .content(commentBody("Hello")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aReplyIsShownUnderItsComment() throws Exception {
        MockHttpSession annaSession = logInAsAnna();
        Long commentId = writeComment(annaSession, "First comment");

        mockMvc.perform(post("/api/comments/" + commentId + "/replies").session(annaSession)
                        .contentType(MediaType.APPLICATION_JSON).content(commentBody("A reply")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.text").value("A reply"))
                .andExpect(jsonPath("$.author").value("anna"));

        mockMvc.perform(get(commentsUrl))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].text").value("First comment"))
                .andExpect(jsonPath("$[0].replies[0].text").value("A reply"));
    }

    @Test
    void aReplyToAReplyIsShownUnderTheFirstComment() throws Exception {
        MockHttpSession annaSession = logInAsAnna();
        Long commentId = writeComment(annaSession, "First comment");
        MvcResult replyResult = mockMvc.perform(post("/api/comments/" + commentId + "/replies").session(annaSession)
                        .contentType(MediaType.APPLICATION_JSON).content(commentBody("A reply")))
                .andReturn();
        Long replyId = readId(replyResult);

        mockMvc.perform(post("/api/comments/" + replyId + "/replies").session(annaSession)
                        .contentType(MediaType.APPLICATION_JSON).content(commentBody("Another reply")))
                .andExpect(status().isCreated());

        mockMvc.perform(get(commentsUrl))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].replies[0].text").value("A reply"))
                .andExpect(jsonPath("$[0].replies[1].text").value("Another reply"));
    }

    @Test
    void replyingToAnUnknownCommentAnswers404() throws Exception {
        MockHttpSession annaSession = logInAsAnna();

        mockMvc.perform(post("/api/comments/999999/replies").session(annaSession)
                        .contentType(MediaType.APPLICATION_JSON).content(commentBody("A reply")))
                .andExpect(status().isNotFound());
    }

    private Long writeComment(MockHttpSession session, String text) throws Exception {
        MvcResult result = mockMvc.perform(post(commentsUrl).session(session)
                        .contentType(MediaType.APPLICATION_JSON).content(commentBody(text)))
                .andExpect(status().isCreated())
                .andReturn();
        return readId(result);
    }

    // Reads the "id" of the JSON answer
    private Long readId(MvcResult result) throws Exception {
        String json = result.getResponse().getContentAsString();
        Number id = com.jayway.jsonpath.JsonPath.read(json, "$.id");
        return id.longValue();
    }

    // ----- Helpers -----

    private String commentBody(String text) {
        return "{\"text\": \"" + text + "\"}";
    }

    private MockHttpSession logInAsAnna() throws Exception {
        String body = "{\"email\": \"anna@example.com\", \"password\": \"secret123\"}";
        MvcResult result = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
