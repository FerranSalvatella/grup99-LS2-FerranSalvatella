package com.tecnocampus.LS2.protube_back.controller;

import com.tecnocampus.LS2.protube_back.dto.ProfileResponse;
import com.tecnocampus.LS2.protube_back.dto.ProfileUpdateRequest;
import com.tecnocampus.LS2.protube_back.services.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{username}")
    public ProfileResponse getProfile(@PathVariable String username) {
        return userService.getProfile(username);
    }

    @PutMapping("/{username}")
    public ProfileResponse updateProfile(@PathVariable String username,
                                         @RequestBody ProfileUpdateRequest changes,
                                         Authentication authentication) {
        String loggedEmail = authentication.getName();
        return userService.updateProfile(username, loggedEmail, changes);
    }
}
