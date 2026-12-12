package com.jaiganesh.interviewSathi.dtos;

public record QuestionDto(Long id, int orderNo, String text,
        String answerText, Integer score, String feedback) {

}
