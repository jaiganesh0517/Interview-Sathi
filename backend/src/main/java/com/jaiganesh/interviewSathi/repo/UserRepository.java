package com.jaiganesh.interviewSathi.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.jaiganesh.interviewSathi.model.User;

public interface UserRepository extends JpaRepository<User,Long>{

	Optional<User> findByEmailId(String emailId);
	boolean existsByEmailId(String emailId);
	@Modifying
	@Query("update User u set u.credits = u.credits + :delta where u.userId = :id")
	int addCredits(@Param("id") Long id, @Param("delta") int delta);

	@Query("select u.credits from User u where u.userId = :id")
	int findCredits(@Param("id") Long id);
	@Modifying
	@Query("update User u set u.credits = u.credits - 1 where u.userId = :id and u.credits > 0")
	int spendOneCredit(@Param("id") Long id);
}
