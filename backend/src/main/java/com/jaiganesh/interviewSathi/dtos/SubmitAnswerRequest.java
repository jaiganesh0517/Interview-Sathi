package com.jaiganesh.interviewSathi.dtos;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

public record SubmitAnswerRequest(@NotEmpty @Valid List<AnswerInput> answers) {

}
