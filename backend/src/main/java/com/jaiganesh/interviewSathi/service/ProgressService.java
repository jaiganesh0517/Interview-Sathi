package com.jaiganesh.interviewSathi.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jaiganesh.interviewSathi.dtos.InterviewSummary;
import com.jaiganesh.interviewSathi.dtos.ProgressResponse;
import com.jaiganesh.interviewSathi.exception.InvalidCredentialsException;
import com.jaiganesh.interviewSathi.model.InterviewStatus;
import com.jaiganesh.interviewSathi.model.User;
import com.jaiganesh.interviewSathi.repo.InterviewRepository;
import com.jaiganesh.interviewSathi.repo.UserRepository;

@Service
public class ProgressService {

    private final UserRepository users;
    private final InterviewRepository interviews;

    public ProgressService(UserRepository users, InterviewRepository interviews) {
        this.users = users;
        this.interviews = interviews;
    }

    @Transactional(readOnly = true)
    public ProgressResponse getProgress(String email) {
        User user = users.findByEmailId(email)
                .orElseThrow(() -> new InvalidCredentialsException("User not found"));
        Long userId = user.getUserId();

        Double avg = interviews.averageScore(userId, InterviewStatus.COMPLETED);
        Integer best = interviews.bestScore(userId, InterviewStatus.COMPLETED);

        List<InterviewSummary> recent = interviews
                .findTop20ByUser_UserIdOrderByCreatedAtDesc(userId).stream()
                .map(i -> new InterviewSummary(i.getId(), i.getJobRole(), i.getStatus(),
                        i.getTotalScore(), i.getCreatedAt()))
                .toList();

        return new ProgressResponse(
                interviews.countByUser_UserId(userId),
                interviews.countByUser_UserIdAndStatus(userId, InterviewStatus.COMPLETED),
                avg == null ? null : (int) Math.round(avg),
                best,
                recent);
    }
}
