package com.jaiganesh.interviewSathi.dtos;

import java.util.List;

public record ProgressResponse(long totalInterviews, long completedInterviews,
        Integer averageScore, Integer bestScore,
        List<InterviewSummary> recent) {

}
