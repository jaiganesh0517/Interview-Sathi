package com.jaiganesh.interviewSathi.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.jaiganesh.interviewSathi.model.Interview;

import jakarta.persistence.LockModeType;

public interface InterviewRepository extends JpaRepository<Interview,Long>{

	List<Interview> findByUser_UserIdOrderByCreatedAtDesc(Long userId);
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select i from Interview i where i.id = :id")
	Optional<Interview> findByIdForUpdate(@Param("id") Long id);
}
