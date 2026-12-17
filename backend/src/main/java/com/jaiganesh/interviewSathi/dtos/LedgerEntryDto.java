package com.jaiganesh.interviewSathi.dtos;

import java.time.LocalDateTime;

import com.jaiganesh.interviewSathi.model.LedgerReason;

public record LedgerEntryDto(Long id, int delta, LedgerReason reason,
        String reference, LocalDateTime createdAt) {

}
