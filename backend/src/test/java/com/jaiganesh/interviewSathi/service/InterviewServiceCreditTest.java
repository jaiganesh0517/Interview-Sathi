package com.jaiganesh.interviewSathi.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.jaiganesh.interviewSathi.dtos.CreateInterviewRequest;
import com.jaiganesh.interviewSathi.dtos.InterviewResponse;
import com.jaiganesh.interviewSathi.exception.*;
import com.jaiganesh.interviewSathi.model.*;
import com.jaiganesh.interviewSathi.repo.AnswerRepository;
import com.jaiganesh.interviewSathi.repo.CreditLedgerRepository;
import com.jaiganesh.interviewSathi.repo.InterviewRepository;
import com.jaiganesh.interviewSathi.repo.QuestionRepository;
import com.jaiganesh.interviewSathi.repo.ResumeRepository;
import com.jaiganesh.interviewSathi.repo.UserRepository;


@ExtendWith(MockitoExtension.class)
class InterviewServiceCreditTest {

    @Mock InterviewRepository interviews;
    @Mock QuestionRepository questions;
    @Mock ResumeRepository resumes;
    @Mock UserRepository users;
    @Mock AnswerRepository answerRepo;
    @Mock CreditLedgerRepository ledger;
    @Mock AiQuestionService ai;
    @Mock AiEvaluationService aiEvaluation;
    @InjectMocks InterviewService service;

    private User user;
    private Resume resume;
    private final CreateInterviewRequest request = new CreateInterviewRequest(5L, "Java Intern");

    @BeforeEach
    void setUp() {
        user = new User();
        user.setEmailId("a@test.com");
        user.setCredits(1);
        ReflectionTestUtils.setField(user, "userId", 1L);

        resume = new Resume();
        resume.setUser(user);
        resume.setExtractedText("Java developer");
        ReflectionTestUtils.setField(resume, "resumeId", 5L);
    }

    @Test
    void create_withNoCredits_failsBeforeCallingTheAi() {
        user.setCredits(0);
        when(users.findByEmailId("a@test.com")).thenReturn(Optional.of(user));
        when(resumes.findById(5L)).thenReturn(Optional.of(resume));

        assertThrows(InsufficientCreditsException.class, () -> service.create("a@test.com", request));

        verifyNoInteractions(ai);
        verify(users, never()).spendOneCredit(anyLong());
    }

    @Test
    void create_whenTheAtomicSpendLosesTheRace_savesNothing() {
        // The early check passed (credits = 1), but the database says no row was updated,
        // as if another request spent the last credit a moment earlier.
        when(users.findByEmailId("a@test.com")).thenReturn(Optional.of(user));
        when(resumes.findById(5L)).thenReturn(Optional.of(resume));
        when(ai.generateQuestions(anyString(), anyString(), anyInt())).thenReturn(List.of("Q1", "Q2"));
        when(users.spendOneCredit(1L)).thenReturn(0);

        assertThrows(InsufficientCreditsException.class, () -> service.create("a@test.com", request));

        verify(interviews, never()).save(any());
        verify(ledger, never()).save(any());
    }

    @Test
    void create_success_spendsOneCreditAndRecordsLedger() {
        when(users.findByEmailId("a@test.com")).thenReturn(Optional.of(user));
        when(resumes.findById(5L)).thenReturn(Optional.of(resume));
        when(ai.generateQuestions(anyString(), anyString(), anyInt())).thenReturn(List.of("Q1", "Q2"));
        when(users.spendOneCredit(1L)).thenReturn(1);
        when(users.findCredits(1L)).thenReturn(0);
        when(interviews.save(any(Interview.class))).thenAnswer(inv -> {
            Interview i = inv.getArgument(0);
            ReflectionTestUtils.setField(i, "id", 10L);
            return i;
        });
        when(questions.saveAll(any())).thenAnswer(inv -> {
            List<Question> list = inv.getArgument(0);
            for (int idx = 0; idx < list.size(); idx++) {
                ReflectionTestUtils.setField(list.get(idx), "id", (long) (idx + 1));
            }
            return list;
        });

        InterviewResponse res = service.create("a@test.com", request);

        assertEquals(0, res.creditsLeft());
        assertEquals(2, res.questions().size());
        verify(users).spendOneCredit(1L);

        ArgumentCaptor<CreditLedger> captor = ArgumentCaptor.forClass(CreditLedger.class);
        verify(ledger).save(captor.capture());
        assertEquals(-1, captor.getValue().getDelta());
        assertEquals(LedgerReason.INTERVIEW_SPEND, captor.getValue().getReason());
        assertEquals("10", captor.getValue().getReference());
    }

    @Test
    void create_withSomeoneElsesResume_isNotFound() {
        User other = new User();
        ReflectionTestUtils.setField(other, "userId", 2L);
        resume.setUser(other);
        when(users.findByEmailId("a@test.com")).thenReturn(Optional.of(user));
        when(resumes.findById(5L)).thenReturn(Optional.of(resume));

        assertThrows(ResourceNotFoundException.class, () -> service.create("a@test.com", request));

        verifyNoInteractions(ai);
    }
}