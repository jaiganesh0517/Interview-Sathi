package com.jaiganesh.interviewSathi.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jaiganesh.interviewSathi.model.Answer;

public interface AnswerRepository extends JpaRepository<Answer,Long>{

	List<Answer> findByQuestions_Interview_Id(Long interviewId);
}
