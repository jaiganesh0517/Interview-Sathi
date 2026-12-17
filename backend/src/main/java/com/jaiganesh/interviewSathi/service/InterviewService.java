package com.jaiganesh.interviewSathi.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jaiganesh.interviewSathi.dtos.AnswerEvaluation;
import com.jaiganesh.interviewSathi.dtos.AnswerInput;
import com.jaiganesh.interviewSathi.dtos.CreateInterviewRequest;
import com.jaiganesh.interviewSathi.dtos.EvaluationResult;
import com.jaiganesh.interviewSathi.dtos.InterviewResponse;
import com.jaiganesh.interviewSathi.dtos.QuestionDto;
import com.jaiganesh.interviewSathi.dtos.SubmitAnswerRequest;
import com.jaiganesh.interviewSathi.exception.ConflictException;
import com.jaiganesh.interviewSathi.exception.InsufficientCreditsException;
import com.jaiganesh.interviewSathi.exception.InvalidCredentialsException;
import com.jaiganesh.interviewSathi.exception.InvalidRequestException;
import com.jaiganesh.interviewSathi.exception.ResourceNotFoundException;
import com.jaiganesh.interviewSathi.model.Answer;
import com.jaiganesh.interviewSathi.model.CreditLedger;
import com.jaiganesh.interviewSathi.model.Interview;
import com.jaiganesh.interviewSathi.model.InterviewStatus;
import com.jaiganesh.interviewSathi.model.LedgerReason;
import com.jaiganesh.interviewSathi.model.Question;
import com.jaiganesh.interviewSathi.model.Resume;
import com.jaiganesh.interviewSathi.model.User;
import com.jaiganesh.interviewSathi.repo.AnswerRepository;
import com.jaiganesh.interviewSathi.repo.CreditLedgerRepository;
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
    private final AnswerRepository answerRepo;
    private final AiEvaluationService aiEvaluation;
    private final CreditLedgerRepository ledger;

    

    public InterviewService(InterviewRepository interviews, QuestionRepository questions, ResumeRepository resumes,
			UserRepository users, AiQuestionService ai, AnswerRepository answerRepo, AiEvaluationService aiEvaluation, CreditLedgerRepository ledger) {
		super();
		this.interviews = interviews;
		this.questions = questions;
		this.resumes = resumes;
		this.users = users;
		this.ai = ai;
		this.answerRepo = answerRepo;
		this.aiEvaluation = aiEvaluation;
		this.ledger = ledger;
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

        if (users.spendOneCredit(user.getUserId()) == 0) {
            throw new InsufficientCreditsException("No interview credits left");
        }

        Interview interview = new Interview();
        interview.setUser(user);
        interview.setResume(resume);
        interview.setJobRole(req.jobRole().trim());
        interview.setStatus(InterviewStatus.IN_PROGRESS);
        interview = interviews.save(interview);

        CreditLedger spend = new CreditLedger();
        spend.setUser(user);
        spend.setDelta(-1);
        spend.setReason(LedgerReason.INTERVIEW_SPEND);
        spend.setReference(String.valueOf(interview.getId()));
        ledger.save(spend);
        
        List<Question> toSave = new ArrayList<>();
        for (int i = 0; i < texts.size(); i++) {
            Question q = new Question();
            q.setInterview(interview);
            q.setQuestionText(texts.get(i));
            q.setOrderNo(i + 1);
            toSave.add(q);
        }
        List<Question> saved = questions.saveAll(toSave);

        return toResponse(interview, saved, Map.of(), users.findCredits(user.getUserId()));
    }

	@Transactional(readOnly = true)
	public InterviewResponse get(String email, Long id) {
	    User user = findUser(email);
	    Interview interview = interviews.findById(id)
	            .filter(i -> i.getUser().getUserId().equals(user.getUserId()))
	            .orElseThrow(() -> new ResourceNotFoundException("Interview not found"));
	    Map<Long, Answer> byQuestion = answerRepo.findByQuestions_Interview_Id(id).stream()
	            .collect(Collectors.toMap(a -> a.getQuestions().getId(), a -> a));
	    return toResponse(interview, questions.findByInterview_IdOrderByOrderNo(id), byQuestion, user.getCredits());
	}

    private User findUser(String email) {
        return users.findByEmailId(email)
                .orElseThrow(() -> new InvalidCredentialsException("User not found"));
    }

    private InterviewResponse toResponse(Interview i, List<Question> qs,
            Map<Long, Answer> answers, int creditsLeft) {
         List<QuestionDto> dtos = qs.stream().map(q -> {
         Answer a = answers.get(q.getId());
         return new QuestionDto(q.getId(), q.getOrderNo(), q.getQuestionText(),
         a == null ? null : a.getAnswertext(),
         a == null ? null : a.getScore(),
         a == null ? null : a.getFeedback());
         }).toList();
         return new InterviewResponse(i.getId(), i.getJobRole(), i.getStatus(), creditsLeft,
        i.getTotalScore(), i.getSummary(), dtos);
     }
    @Transactional
    public InterviewResponse submit(String email, Long interviewId, SubmitAnswerRequest req) {
        User user = findUser(email);

        Interview interview = interviews.findByIdForUpdate(interviewId)
                .filter(i -> i.getUser().getUserId().equals(user.getUserId()))
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found"));

        if (interview.getStatus() == InterviewStatus.COMPLETED) {
            throw new ConflictException("This interview has already been submitted");
        }

        List<Question> qs = questions.findByInterview_IdOrderByOrderNo(interviewId);
        Set<Long> validIds = qs.stream().map(Question::getId).collect(Collectors.toSet());

        Map<Long, String> given = new HashMap<>();
        for (AnswerInput a : req.answers()) {
            if (!validIds.contains(a.questionId())) {
                throw new InvalidRequestException("An answer refers to a question that is not part of this interview");
            }
            given.put(a.questionId(), a.answerText() == null ? "" : a.answerText().trim());
        }
        if (given.values().stream().allMatch(String::isBlank)) {
            throw new InvalidRequestException("Please answer at least one question");
        }

        List<AiEvaluationService.QaPair> pairs = qs.stream()
                .map(q -> new AiEvaluationService.QaPair(q.getQuestionText(), given.getOrDefault(q.getId(), "")))
                .toList();

        EvaluationResult result = aiEvaluation.evaluate(interview.getJobRole(), pairs);

        List<Answer> toSave = new ArrayList<>();
        int sum = 0;
        for (int i = 0; i < qs.size(); i++) {
            String text = pairs.get(i).answer();
            AnswerEvaluation ev = result.evaluations().get(i);
            boolean blank = text.isBlank();
            int score = blank ? 0 : ev.score();

            Answer a = new Answer();
            a.setQuestions(qs.get(i));
            a.setAnswertext(text);
            a.setScore(score);
            a.setFeedback(blank ? "No answer provided." : ev.feedback());
            toSave.add(a);
            sum += score;
        }
        List<Answer> saved = answerRepo.saveAll(toSave);

        interview.setTotalScore((int) Math.round(sum * 100.0 / (10 * qs.size())));
        interview.setSummary(result.summary());
        interview.setStatus(InterviewStatus.COMPLETED);

        Map<Long, Answer> byQuestion = saved.stream()
                .collect(Collectors.toMap(a -> a.getQuestions().getId(), a -> a));
        return toResponse(interview, qs, byQuestion, user.getCredits());
    }
}
