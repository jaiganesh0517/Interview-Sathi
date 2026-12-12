package com.jaiganesh.interviewSathi.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jaiganesh.interviewSathi.dtos.CreateInterviewRequest;
import com.jaiganesh.interviewSathi.dtos.InterviewResponse;
import com.jaiganesh.interviewSathi.dtos.SubmitAnswerRequest;
import com.jaiganesh.interviewSathi.service.InterviewService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/interviews")
public class InterviewController {

    private final InterviewService interviewService;

    public InterviewController(InterviewService interviewService) {
        this.interviewService = interviewService;
    }

    @PostMapping
    public ResponseEntity<InterviewResponse> create(@Valid @RequestBody CreateInterviewRequest req,
                                                    Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(interviewService.create(auth.getName(), req));
    }

    @GetMapping("/{id}")
    public InterviewResponse get(@PathVariable Long id, Authentication auth) {
        return interviewService.get(auth.getName(), id);
    }
    @PostMapping("/{id}/submit")
    public InterviewResponse submit(@PathVariable Long id,
                                    @Valid @RequestBody SubmitAnswerRequest req,
                                    Authentication auth) {
        return interviewService.submit(auth.getName(), id, req);
    }
}