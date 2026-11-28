package com.tecnocampus.LS2.protube_back.controller;

import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.repository.UserRepository;
import com.tecnocampus.LS2.protube_back.repository.VideoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// POST /api/videos with the whole application, the real session and a temporary store folder
@SpringBootTest(properties = "pro_tube.load_initial_data=false")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VideoUploadTest {

    private static final Path STORE_FOLDER = createStoreFolder();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @DynamicPropertySource
    static void useTheTemporaryStoreFolder(DynamicPropertyRegistry registry) {
        registry.add("pro_tube.store.dir", STORE_FOLDER::toString);
    }

    @BeforeEach
    void createAnnaAndEmptyTheStore() throws IOException {
        userRepository.deleteAll();
        User anna = new User();
        anna.setUsername("anna");
        anna.setEmail("anna@example.com");
        anna.setPasswordHash(passwordEncoder.encode("secret123"));
        userRepository.save(anna);
        try (Stream<Path> files = Files.list(STORE_FOLDER)) {
            for (Path file : files.toList()) {
                Files.delete(file);
            }
        }
    }

    @Test
    void uploadingNeedsLogin() throws Exception {
        mockMvc.perform(multipart("/api/videos").file(videoFile())
                        .param("title", "My cat").param("description", "My cat playing"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aGoodUploadIsSavedAndShownInTheList() throws Exception {
        MockHttpSession annaSession = logInAsAnna();

        mockMvc.perform(multipart("/api/videos").file(videoFile()).session(annaSession)
                        .param("title", "My cat").param("description", "My cat playing"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("My cat"))
                .andExpect(jsonPath("$.author").value("anna"));

        assertEquals(1, countFilesInTheStore());
        mockMvc.perform(get("/api/videos").param("size", "100"))
                .andExpect(jsonPath("$[?(@.title == 'My cat')]").exists());
    }

    @Test
    void aFileThatIsNotAVideoAnswers400AndNothingIsSaved() throws Exception {
        MockHttpSession annaSession = logInAsAnna();
        long videosBefore = videoRepository.count();
        MockMultipartFile textFile = new MockMultipartFile("file", "notes.txt", "text/plain", new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/videos").file(textFile).session(annaSession)
                        .param("title", "My notes").param("description", "Not a video"))
                .andExpect(status().isBadRequest());

        assertEquals(0, countFilesInTheStore());
        assertEquals(videosBefore, videoRepository.count());
    }

    // ----- Helpers -----

    private static Path createStoreFolder() {
        try {
            return Files.createTempDirectory("protube-store-test");
        } catch (IOException error) {
            throw new IllegalStateException(error);
        }
    }

    private MockMultipartFile videoFile() {
        return new MockMultipartFile("file", "cat.mp4", "video/mp4", new byte[]{1, 2, 3, 4});
    }

    private long countFilesInTheStore() throws IOException {
        try (Stream<Path> files = Files.list(STORE_FOLDER)) {
            return files.count();
        }
    }

    private MockHttpSession logInAsAnna() throws Exception {
        String body = "{\"email\": \"anna@example.com\", \"password\": \"secret123\"}";
        MvcResult result = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
