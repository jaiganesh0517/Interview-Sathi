package com.jaiganesh.interviewSathi.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jaiganesh.interviewSathi.model.Resume;

public interface ResumeRepository extends JpaRepository<Resume,Long> {
	List<Resume> findByUser_UserId(Long userId);
	List<Resume> findByUser_UserIdOrderByCreatedAtDesc(Long userId);
}
