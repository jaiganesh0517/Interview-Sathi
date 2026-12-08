package com.jaiganesh.interviewSathi.dtos;

import java.time.LocalDateTime;

public record ResumeResponse(Long id, String fileName, int textLength, LocalDateTime createdAt) {

}
