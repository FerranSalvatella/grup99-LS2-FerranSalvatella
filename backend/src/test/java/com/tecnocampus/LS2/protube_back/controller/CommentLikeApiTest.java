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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// POST and DELETE /api/comments/{id}/like with the whole application and the real session
@SpringBootTest({
        "pro_tube.store.dir=/tmp/",
        "pro_tube.load_initial_data=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CommentLikeApiTest {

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

    private String likeUrl;
    private String commentsUrl;

    @BeforeEach
    void createAnnaAndACommentOfBob() {
        deleteLikesAndComments();
        userRepository.deleteAll();
        saveUser("anna");
        User bob = saveUser("bob");
        Video video = new Video();
        video.setTitle("Relaxing piano music");
        video.setCreatedAt(LocalDateTime.now());
        video = videoRepository.save(video);
        Comment comment = new Comment();
        comment.setText("Nice music!");
        comment.setAuthor(bob);
        comment.setVideo(video);
        comment.setCreatedAt(LocalDateTime.now());
        comment = commentRepository.save(comment);
        likeUrl = "/api/comments/" + comment.getId() + "/like";
        commentsUrl = "/api/videos/" + video.getId() + "/comments";
    }

    // Other test classes delete the users: likes and comments that point to them are deleted first
    @AfterEach
    void deleteTheLikesAndTheComments() {
        deleteLikesAndComments();
    }

    @Test
    void likingNeedsLogin() throws Exception {
        mockMvc.perform(post(likeUrl))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aLikeAddsOneAndIsMarkedAsMine() throws Exception {
        MockHttpSession annaSession = logIn("anna");

        mockMvc.perform(post(likeUrl).session(annaSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(1))
                .andExpect(jsonPath("$.likedByMe").value(true));
    }

    @Test
    void aSecondLikeOfTheSameUserDoesNotCount() throws Exception {
        MockHttpSession annaSession = logIn("anna");

        mockMvc.perform(post(likeUrl).session(annaSession));
        mockMvc.perform(post(likeUrl).session(annaSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(1));
    }

    @Test
    void removingTheLikeTakesOneAway() throws Exception {
        MockHttpSession annaSession = logIn("anna");
        mockMvc.perform(post(likeUrl).session(annaSession));

        mockMvc.perform(delete(likeUrl).session(annaSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(0))
                .andExpect(jsonPath("$.likedByMe").value(false));
    }

    @Test
    void theCommentsShowTheLikesAndIfTheyAreMine() throws Exception {
        MockHttpSession annaSession = logIn("anna");
        mockMvc.perform(post(likeUrl).session(annaSession));

        mockMvc.perform(get(commentsUrl))
                .andExpect(jsonPath("$[0].likeCount").value(1))
                .andExpect(jsonPath("$[0].likedByMe").value(false));
        mockMvc.perform(get(commentsUrl).session(annaSession))
                .andExpect(jsonPath("$[0].likeCount").value(1))
                .andExpect(jsonPath("$[0].likedByMe").value(true));
    }

    @Test
    void likingAnUnknownCommentAnswers404() throws Exception {
        MockHttpSession annaSession = logIn("anna");

        mockMvc.perform(post("/api/comments/999999/like").session(annaSession))
                .andExpect(status().isNotFound());
    }

    // ----- Helpers -----

    private void deleteLikesAndComments() {
        commentLikeRepository.deleteAll();
        List<Comment> replies = commentRepository.findAll().stream()
                .filter(comment -> comment.getParent() != null)
                .toList();
        commentRepository.deleteAll(replies);
        commentRepository.deleteAll();
    }

    private User saveUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setPasswordHash(passwordEncoder.encode("secret123"));
        return userRepository.save(user);
    }

    private MockHttpSession logIn(String username) throws Exception {
        String body = "{\"email\": \"" + username + "@example.com\", \"password\": \"secret123\"}";
        MvcResult result = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
