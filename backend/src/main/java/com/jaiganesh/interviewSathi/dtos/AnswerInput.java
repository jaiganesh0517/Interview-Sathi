package com.jaiganesh.interviewSathi.dtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AnswerInput(@NotNull Long questionId, @Size(max = 2000) String answerText) {

}
