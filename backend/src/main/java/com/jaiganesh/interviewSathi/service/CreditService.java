package com.jaiganesh.interviewSathi.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jaiganesh.interviewSathi.dtos.LedgerEntryDto;
import com.jaiganesh.interviewSathi.exception.InvalidCredentialsException;
import com.jaiganesh.interviewSathi.model.User;
import com.jaiganesh.interviewSathi.repo.CreditLedgerRepository;
import com.jaiganesh.interviewSathi.repo.UserRepository;

@Service
public class CreditService {

    private final UserRepository users;
    private final CreditLedgerRepository ledger;

    public CreditService(UserRepository users, CreditLedgerRepository ledger) {
        this.users = users;
        this.ledger = ledger;
    }

    @Transactional(readOnly = true)
    public List<LedgerEntryDto> history(String email) {
        User user = users.findByEmailId(email)
                .orElseThrow(() -> new InvalidCredentialsException("User not found"));
        return ledger.findTop50ByUser_UserIdOrderByCreatedAtDesc(user.getUserId()).stream()
                .map(l -> new LedgerEntryDto(l.getId(), l.getDelta(), l.getReason(),
                        l.getReference(), l.getCreatedAt()))
                .toList();
    }
}
