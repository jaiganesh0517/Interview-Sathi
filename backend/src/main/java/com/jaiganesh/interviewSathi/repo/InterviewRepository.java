package com.jaiganesh.interviewSathi.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.jaiganesh.interviewSathi.model.Interview;
import com.jaiganesh.interviewSathi.model.InterviewStatus;

import jakarta.persistence.LockModeType;

public interface InterviewRepository extends JpaRepository<Interview,Long>{

	List<Interview> findByUser_UserIdOrderByCreatedAtDesc(Long userId);
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select i from Interview i where i.id = :id")
	Optional<Interview> findByIdForUpdate(@Param("id") Long id);
	
	List<Interview> findTop20ByUser_UserIdOrderByCreatedAtDesc(Long userId);

	long countByUser_UserId(Long userId);

	long countByUser_UserIdAndStatus(Long userId, InterviewStatus status);

	@Query("select avg(i.totalScore) from Interview i where i.user.userId = :userId and i.status = :status")
	Double averageScore(@Param("userId") Long userId, @Param("status") InterviewStatus status);

	@Query("select max(i.totalScore) from Interview i where i.user.userId = :userId and i.status = :status")
	Integer bestScore(@Param("userId") Long userId, @Param("status") InterviewStatus status);
}
