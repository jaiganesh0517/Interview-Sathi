package com.jaiganesh.interviewSathi.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jaiganesh.interviewSathi.model.Question;

public interface QuestionRepository extends JpaRepository<Question,Long> {

	List<Question> findByInterview_IdOrderByOrderNo(Long interviewId);
}
