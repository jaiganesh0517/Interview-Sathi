package com.jaiganesh.interviewSathi.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jaiganesh.interviewSathi.dtos.LedgerEntryDto;
import com.jaiganesh.interviewSathi.service.CreditService;

@RestController
@RequestMapping("/api/credits")
public class CreditController {

    private final CreditService creditService;

    public CreditController(CreditService creditService) {
        this.creditService = creditService;
    }

    @GetMapping("/history")
    public List<LedgerEntryDto> history(Authentication auth) {
        return creditService.history(auth.getName());
    }
}
