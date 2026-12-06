package com.jaiganesh.interviewSathi.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jaiganesh.interviewSathi.model.Interview;

public interface InterviewRepository extends JpaRepository<Interview,Long>{

	List<Interview> findByUser_UserIdOrderByCreatedAtDesc(Long userId);
}
