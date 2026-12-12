package com.jaiganesh.interviewSathi.dtos;

import java.util.List;

import com.jaiganesh.interviewSathi.model.InterviewStatus;

public record InterviewResponse(Long id, String jobRole, InterviewStatus status, int creditsLeft,
        Integer totalScore, String summary, List<QuestionDto> questions) {

}
