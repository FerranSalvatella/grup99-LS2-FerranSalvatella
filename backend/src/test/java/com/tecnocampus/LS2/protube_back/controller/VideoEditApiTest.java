package com.tecnocampus.LS2.protube_back.controller;

import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.entity.Video;
import com.tecnocampus.LS2.protube_back.repository.CommentRepository;
import com.tecnocampus.LS2.protube_back.repository.UserRepository;
import com.tecnocampus.LS2.protube_back.repository.VideoRepository;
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
import java.util.ArrayList;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// PUT /api/videos/{id} with the whole application and the real session
@SpringBootTest({
        "pro_tube.store.dir=/tmp/",
        "pro_tube.load_initial_data=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VideoEditApiTest {

    private static final String NEW_INFO =
            "{\"title\": \"My funny cat\", \"description\": \"My cat jumping\","
                    + " \"category\": \"Animals\", \"tags\": [\"cat\", \"funny\"]}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String videoUrl;

    @BeforeEach
    void createAnnaBobAndAnnaVideo() {
        commentRepository.deleteAll();
        userRepository.deleteAll();
        saveUser("anna");
        saveUser("bob");
        Video video = new Video();
        video.setTitle("My cat");
        video.setDescription("My cat playing");
        video.setAuthorName("anna");
        video.setVideoFileName("abc.mp4");
        video.setTags(new ArrayList<>(List.of("cat")));
        video.setCreatedAt(LocalDateTime.now());
        videoUrl = "/api/videos/" + videoRepository.save(video).getId();
    }

    @Test
    void editingAVideoNeedsLogin() throws Exception {
        mockMvc.perform(put(videoUrl).contentType(MediaType.APPLICATION_JSON).content(NEW_INFO))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void theOwnerEditsTheVideoAndTheChangesAreSaved() throws Exception {
        MockHttpSession annaSession = logIn("anna");

        mockMvc.perform(put(videoUrl).session(annaSession).contentType(MediaType.APPLICATION_JSON).content(NEW_INFO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("My funny cat"))
                .andExpect(jsonPath("$.category").value("Animals"));

        mockMvc.perform(get(videoUrl))
                .andExpect(jsonPath("$.title").value("My funny cat"))
                .andExpect(jsonPath("$.description").value("My cat jumping"))
                .andExpect(jsonPath("$.category").value("Animals"))
                .andExpect(jsonPath("$.tags[1]").value("funny"));
    }

    @Test
    void anotherUserCannotEditTheVideo() throws Exception {
        MockHttpSession bobSession = logIn("bob");

        mockMvc.perform(put(videoUrl).session(bobSession).contentType(MediaType.APPLICATION_JSON).content(NEW_INFO))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(videoUrl))
                .andExpect(jsonPath("$.title").value("My cat"));
    }

    @Test
    void anEmptyTitleAnswers400() throws Exception {
        MockHttpSession annaSession = logIn("anna");
        String emptyTitle = "{\"title\": \"\", \"description\": \"My cat\", \"category\": \"\", \"tags\": []}";

        mockMvc.perform(put(videoUrl).session(annaSession).contentType(MediaType.APPLICATION_JSON).content(emptyTitle))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anUnknownVideoAnswers404() throws Exception {
        MockHttpSession annaSession = logIn("anna");

        mockMvc.perform(put("/api/videos/999999").session(annaSession)
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_INFO))
                .andExpect(status().isNotFound());
    }

    // ----- Helpers -----

    private void saveUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setPasswordHash(passwordEncoder.encode("secret123"));
        userRepository.save(user);
    }

    private MockHttpSession logIn(String username) throws Exception {
        String body = "{\"email\": \"" + username + "@example.com\", \"password\": \"secret123\"}";
        MvcResult result = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
