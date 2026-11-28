package com.tecnocampus.LS2.protube_back.services;

import com.tecnocampus.LS2.protube_back.dto.ProfileResponse;
import com.tecnocampus.LS2.protube_back.dto.ProfileUpdateRequest;
import com.tecnocampus.LS2.protube_back.dto.RegisterRequest;
import com.tecnocampus.LS2.protube_back.dto.UserResponse;
import com.tecnocampus.LS2.protube_back.entity.User;
import com.tecnocampus.LS2.protube_back.repository.UserRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class UserService {

    // The same limits as the columns of the users table
    private static final int MAX_DESCRIPTION_LENGTH = 1000;
    private static final int MAX_AVATAR_URL_LENGTH = 255;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse register(RegisterRequest request) {
        String email = request.getEmail();
        String password = request.getPassword();

        if (!isValidEmail(email)) {
            throw new InvalidRegistrationException("Email is not valid");
        }

        if (!isValidPassword(password)) {
            throw new InvalidRegistrationException(
                    "Password must have at least 8 characters, a letter and a number");
        }

        if (userRepository.findByEmail(email).isPresent()) {
            throw new EmailAlreadyUsedException();
        }

        User user = new User();
        user.setEmail(email);
        user.setUsername(createUsername(email));
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setCreatedAt(LocalDateTime.now());

        User savedUser = userRepository.save(user);
        return new UserResponse(savedUser.getId(), savedUser.getUsername(), savedUser.getEmail());
    }

    public UserResponse getUserByEmail(String email) {
        Optional<User> foundUser = userRepository.findByEmail(email);
        if (foundUser.isEmpty()) {
            throw new UsernameNotFoundException("There is no user with this email");
        }

        User user = foundUser.get();
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail());
    }

    public ProfileResponse getProfile(String username) {
        Optional<User> foundUser = userRepository.findByUsername(username);
        if (foundUser.isEmpty()) {
            throw new UserNotFoundException(username);
        }

        User user = foundUser.get();
        return new ProfileResponse(user.getUsername(), user.getDescription(), user.getAvatarUrl());
    }

    public ProfileResponse updateProfile(String username, String loggedEmail, ProfileUpdateRequest changes) {
        Optional<User> foundUser = userRepository.findByUsername(username);
        if (foundUser.isEmpty()) {
            throw new UserNotFoundException(username);
        }

        User user = foundUser.get();
        if (!loggedEmail.equals(user.getEmail())) {
            throw new NotProfileOwnerException();
        }

        String newDescription = changes.getDescription();
        if (newDescription != null && newDescription.length() > MAX_DESCRIPTION_LENGTH) {
            throw new InvalidProfileException("Description is too long");
        }

        String newAvatarUrl = changes.getAvatarUrl();
        if (newAvatarUrl != null && newAvatarUrl.length() > MAX_AVATAR_URL_LENGTH) {
            throw new InvalidProfileException("Avatar URL is too long");
        }

        user.setDescription(newDescription);
        user.setAvatarUrl(newAvatarUrl);
        User savedUser = userRepository.save(user);
        return new ProfileResponse(savedUser.getUsername(), savedUser.getDescription(), savedUser.getAvatarUrl());
    }

    private boolean isValidEmail(String email) {
        if (email == null) {
            return false;
        }

        String emailPattern = "[^@\\s]+@[^@\\s.]+(\\.[^@\\s.]+)+";
        return email.matches(emailPattern);
    }

    private boolean isValidPassword(String password) {
        if (password == null || password.length() < 8) {
            return false;
        }

        boolean hasLetter = false;
        boolean hasDigit = false;

        for (char character : password.toCharArray()) {
            if (Character.isLetter(character)) {
                hasLetter = true;
            }
            if (Character.isDigit(character)) {
                hasDigit = true;
            }
        }

        return hasLetter && hasDigit;
    }

    private String createUsername(String email) {
        String baseName = email.substring(0, email.indexOf('@'));
        String username = baseName;
        int suffix = 2;

        while (userRepository.findByUsername(username).isPresent()) {
            username = baseName + suffix;
            suffix++;
        }

        return username;
    }
}
