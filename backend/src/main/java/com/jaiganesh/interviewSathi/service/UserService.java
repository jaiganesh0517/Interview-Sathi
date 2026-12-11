package com.jaiganesh.interviewSathi.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jaiganesh.interviewSathi.dtos.UserProfileResponse;
import com.jaiganesh.interviewSathi.exception.InvalidCredentialsException;
import com.jaiganesh.interviewSathi.model.User;
import com.jaiganesh.interviewSathi.repo.UserRepository;

@Service
public class UserService {

    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(String email) {
        User u = users.findByEmailId(email)
                .orElseThrow(() -> new InvalidCredentialsException("User not found"));
        return new UserProfileResponse(u.getUserName(), u.getEmailId(), u.getCredits());
    }
}