package com.tecnocampus.LS2.protube_back.controller;

import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.repository.UserRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// See and change profiles with the whole application and the real session (without a real server)
@SpringBootTest({
        "pro_tube.store.dir=/tmp/",
        "pro_tube.load_initial_data=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserProfileTest {

    private static final String ANNA_PROFILE_URL = "/api/users/anna";
    private static final String NEW_PROFILE_BODY =
            "{\"description\": \"Now I like music\", \"avatarUrl\": \"https://example.com/new.png\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void createAnnaAndBob() {
        userRepository.deleteAll();
        saveUser("anna", "anna@example.com", "I like cooking videos");
        saveUser("bob", "bob@example.com", "Bob here");
    }

    // ----- Anybody can see a profile -----

    @Test
    void anybodyCanSeeAProfileWithoutLogin() throws Exception {
        mockMvc.perform(get(ANNA_PROFILE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("anna"))
                .andExpect(jsonPath("$.description").value("I like cooking videos"))
                .andExpect(jsonPath("$.avatarUrl").value("https://example.com/anna.png"));
    }

    @Test
    void theProfileDoesNotShowTheEmailOrThePassword() throws Exception {
        mockMvc.perform(get(ANNA_PROFILE_URL))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void anUnknownProfileAnswers404() throws Exception {
        mockMvc.perform(get("/api/users/nobody"))
                .andExpect(status().isNotFound());
    }

    // ----- Only I can change my profile -----

    @Test
    void changingAProfileNeedsLogin() throws Exception {
        mockMvc.perform(put(ANNA_PROFILE_URL).contentType(MediaType.APPLICATION_JSON).content(NEW_PROFILE_BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void iCanChangeMyProfileAndTheChangesAreSaved() throws Exception {
        MockHttpSession annaSession = logIn("anna@example.com");

        mockMvc.perform(put(ANNA_PROFILE_URL).session(annaSession)
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_PROFILE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Now I like music"))
                .andExpect(jsonPath("$.avatarUrl").value("https://example.com/new.png"));

        mockMvc.perform(get(ANNA_PROFILE_URL))
                .andExpect(jsonPath("$.description").value("Now I like music"));
    }

    @Test
    void iCannotChangeTheProfileOfAnotherUser() throws Exception {
        MockHttpSession bobSession = logIn("bob@example.com");

        mockMvc.perform(put(ANNA_PROFILE_URL).session(bobSession)
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_PROFILE_BODY))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(ANNA_PROFILE_URL))
                .andExpect(jsonPath("$.description").value("I like cooking videos"));
    }

    @Test
    void aDescriptionThatIsTooLongAnswers400() throws Exception {
        MockHttpSession annaSession = logIn("anna@example.com");
        String tooLongBody = "{\"description\": \"" + "a".repeat(1001) + "\", \"avatarUrl\": \"\"}";

        mockMvc.perform(put(ANNA_PROFILE_URL).session(annaSession)
                        .contentType(MediaType.APPLICATION_JSON).content(tooLongBody))
                .andExpect(status().isBadRequest());
    }

    // ----- Helpers -----

    private void saveUser(String username, String email, String description) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("secret123"));
        user.setDescription(description);
        user.setAvatarUrl("https://example.com/" + username + ".png");
        userRepository.save(user);
    }

    private MockHttpSession logIn(String email) throws Exception {
        String body = "{\"email\": \"" + email + "\", \"password\": \"secret123\"}";
        MvcResult result = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
