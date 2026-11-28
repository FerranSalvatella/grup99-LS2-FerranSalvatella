package com.tecnocampus.LS2.protube_back.controller;

import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.entity.Video;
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
        commentRepository.deleteAll();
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
