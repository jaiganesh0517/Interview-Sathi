package com.jaiganesh.interviewSathi.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jaiganesh.interviewSathi.dtos.CreateInterviewRequest;
import com.jaiganesh.interviewSathi.dtos.InterviewResponse;
import com.jaiganesh.interviewSathi.dtos.QuestionDto;
import com.jaiganesh.interviewSathi.exception.InsufficientCreditsException;
import com.jaiganesh.interviewSathi.exception.InvalidCredentialsException;
import com.jaiganesh.interviewSathi.exception.ResourceNotFoundException;
import com.jaiganesh.interviewSathi.model.Interview;
import com.jaiganesh.interviewSathi.model.InterviewStatus;
import com.jaiganesh.interviewSathi.model.Question;
import com.jaiganesh.interviewSathi.model.Resume;
import com.jaiganesh.interviewSathi.model.User;
import com.jaiganesh.interviewSathi.repo.InterviewRepository;
import com.jaiganesh.interviewSathi.repo.QuestionRepository;
import com.jaiganesh.interviewSathi.repo.ResumeRepository;
import com.jaiganesh.interviewSathi.repo.UserRepository;



@Service
public class InterviewService {

    private static final int QUESTION_COUNT = 5;

    private final InterviewRepository interviews;
    private final QuestionRepository questions;
    private final ResumeRepository resumes;
    private final UserRepository users;
    private final AiQuestionService ai;

    public InterviewService(InterviewRepository interviews, QuestionRepository questions,
                            ResumeRepository resumes, UserRepository users, AiQuestionService ai) {
        this.interviews = interviews;
        this.questions = questions;
        this.resumes = resumes;
        this.users = users;
        this.ai = ai;
    }

    @Transactional
    public InterviewResponse create(String email, CreateInterviewRequest req) {
        User user = findUser(email);

        Resume resume = resumes.findById(req.resumeId())
                .filter(r -> r.getUser().getUserId().equals(user.getUserId()))
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));

        if (user.getCredits() <= 0) {
            throw new InsufficientCreditsException("No interview credits left");
        }

        List<String> texts = ai.generateQuestions(
                resume.getExtractedText(), req.jobRole().trim(), QUESTION_COUNT);

        user.setCredits(user.getCredits() - 1);

        Interview interview = new Interview();
        interview.setUser(user);
        interview.setResume(resume);
        interview.setJobRole(req.jobRole().trim());
        interview.setStatus(InterviewStatus.IN_PROGRESS);
        interview = interviews.save(interview);

        List<Question> toSave = new ArrayList<>();
        for (int i = 0; i < texts.size(); i++) {
            Question q = new Question();
            q.setInterview(interview);
            q.setQuestionText(texts.get(i));
            q.setOrderNo(i + 1);
            toSave.add(q);
        }
        List<Question> saved = questions.saveAll(toSave);

        return toResponse(interview, saved, user.getCredits());
    }

    @Transactional(readOnly = true)
    public InterviewResponse get(String email, Long id) {
        User user = findUser(email);
        Interview interview = interviews.findById(id)
                .filter(i -> i.getUser().getUserId().equals(user.getUserId()))
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found"));
        return toResponse(interview, questions.findByInterview_IdOrderByOrderNo(id), user.getCredits());
    }

    private User findUser(String email) {
        return users.findByEmailId(email)
                .orElseThrow(() -> new InvalidCredentialsException("User not found"));
    }

    private InterviewResponse toResponse(Interview i, List<Question> qs, int creditsLeft) {
        List<QuestionDto> dtos = qs.stream()
                .map(q -> new QuestionDto(q.getId(), q.getOrderNo(), q.getQuestionText()))
                .toList();
        return new InterviewResponse(i.getId(), i.getJobRole(), i.getStatus(), creditsLeft, dtos);
    }
}
