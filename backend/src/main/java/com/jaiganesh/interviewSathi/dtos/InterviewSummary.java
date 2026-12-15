package com.jaiganesh.interviewSathi.dtos;

import java.time.LocalDateTime;

import com.jaiganesh.interviewSathi.model.InterviewStatus;

public record InterviewSummary(Long id, String jobRole, InterviewStatus status,
        Integer totalScore, LocalDateTime createdAt) {

}
