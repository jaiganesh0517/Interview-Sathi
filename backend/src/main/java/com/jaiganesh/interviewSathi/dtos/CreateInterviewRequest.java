package com.jaiganesh.interviewSathi.dtos;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateInterviewRequest(
    @NotNull Long resumeId,
    @NotBlank @Size(max = 100) String jobRole) {}
