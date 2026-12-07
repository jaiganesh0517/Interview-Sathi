package com.jaiganesh.interviewSathi.dtos;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String emailId, @NotBlank String password) {

}
