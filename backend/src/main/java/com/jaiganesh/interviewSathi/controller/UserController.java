package com.jaiganesh.interviewSathi.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jaiganesh.interviewSathi.dtos.UserProfileResponse;
import com.jaiganesh.interviewSathi.service.UserService;

@RestController
@RequestMapping("/api")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserProfileResponse me(Authentication auth) {
        return userService.getProfile(auth.getName());
    }
}
