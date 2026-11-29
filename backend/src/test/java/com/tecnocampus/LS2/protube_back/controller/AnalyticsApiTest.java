package com.tecnocampus.LS2.protube_back.controller;

import com.tecnocampus.LS2.protube_back.entity.Comment;
import com.tecnocampus.LS2.protube_back.entity.CommentLike;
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

// PG-45: views of a video and GET /api/users/me/analytics with the whole application and the real session
@SpringBootTest({
        "pro_tube.store.dir=/tmp/",
        "pro_tube.load_initial_data=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AnalyticsApiTest {

    private static final String ANALYTICS_URL = "/api/users/me/analytics";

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

    private User lucia;
    private User marc;
    private Video luciaVideo;

    @BeforeEach
    void createLuciaMarcAndAVideoOfLucia() {
        deleteTheDataOfThisTest();
        userRepository.deleteAll();
        lucia = saveUser("lucia");
        marc = saveUser("marc");
        luciaVideo = saveVideo("My cat", "lucia");
    }

    // Other test classes delete the users and the comments: the data of this test is deleted first
    @AfterEach
    void deleteTheData() {
        deleteTheDataOfThisTest();
    }

    @Test
    void theAnalyticsNeedLogin() throws Exception {
        mockMvc.perform(get(ANALYTICS_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void openingAVideoAddsOneView() throws Exception {
        MockHttpSession luciaSession = logIn("lucia");

        mockMvc.perform(get("/api/videos/" + luciaVideo.getId())).andExpect(status().isOk());
        mockMvc.perform(get("/api/videos/" + luciaVideo.getId()).session(luciaSession)).andExpect(status().isOk());

        mockMvc.perform(get(ANALYTICS_URL).session(luciaSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].views").value(2));
    }

    @Test
    void theAnalyticsGiveTheViewsCommentsAndLikesOfMyVideo() throws Exception {
        Comment marcComment = saveComment("Nice cat!", marc, null);
        Comment luciaReply = saveComment("Thanks!", lucia, marcComment);
        commentLikeRepository.save(new CommentLike(lucia, marcComment));
        commentLikeRepository.save(new CommentLike(marc, luciaReply));
        commentLikeRepository.save(new CommentLike(marc, marcComment));
        MockHttpSession luciaSession = logIn("lucia");

        mockMvc.perform(get(ANALYTICS_URL).session(luciaSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].videoId").value(luciaVideo.getId()))
                .andExpect(jsonPath("$[0].title").value("My cat"))
                .andExpect(jsonPath("$[0].views").value(0))
                .andExpect(jsonPath("$[0].comments").value(2))
                .andExpect(jsonPath("$[0].likes").value(3));
    }

    @Test
    void theAnalyticsOnlyGiveMyVideos() throws Exception {
        saveVideo("Video of marc", "marc");
        MockHttpSession luciaSession = logIn("lucia");

        mockMvc.perform(get(ANALYTICS_URL).session(luciaSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("My cat"));
    }

    @Test
    void theAnalyticsOfAUserWithoutVideosAreAnEmptyList() throws Exception {
        MockHttpSession marcSession = logIn("marc");

        mockMvc.perform(get(ANALYTICS_URL).session(marcSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ----- Helpers -----

    private void deleteTheDataOfThisTest() {
        commentLikeRepository.deleteAll();
        List<Comment> replies = commentRepository.findAll().stream()
                .filter(comment -> comment.getParent() != null)
                .toList();
        commentRepository.deleteAll(replies);
        commentRepository.deleteAll();
        videoRepository.deleteAll(videoRepository.findByAuthorNameOrderByCreatedAtDescIdDesc("lucia"));
        videoRepository.deleteAll(videoRepository.findByAuthorNameOrderByCreatedAtDescIdDesc("marc"));
    }

    private User saveUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setPasswordHash(passwordEncoder.encode("secret123"));
        return userRepository.save(user);
    }

    private Video saveVideo(String title, String authorName) {
        Video video = new Video();
        video.setTitle(title);
        video.setAuthorName(authorName);
        video.setVideoFileName("cat.mp4");
        video.setCreatedAt(LocalDateTime.now());
        return videoRepository.save(video);
    }

    private Comment saveComment(String text, User author, Comment parent) {
        Comment comment = new Comment();
        comment.setText(text);
        comment.setAuthor(author);
        comment.setVideo(luciaVideo);
        comment.setParent(parent);
        comment.setCreatedAt(LocalDateTime.now());
        return commentRepository.save(comment);
    }

    private MockHttpSession logIn(String username) throws Exception {
        String body = "{\"email\": \"" + username + "@example.com\", \"password\": \"secret123\"}";
        MvcResult result = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
