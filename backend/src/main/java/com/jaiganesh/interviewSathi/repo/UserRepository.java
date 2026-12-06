package com.jaiganesh.interviewSathi.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jaiganesh.interviewSathi.model.User;

public interface UserRepository extends JpaRepository<User,Long>{

	Optional<User> findByEmailId(String emailId);
	boolean existsByEmailId(String emailId);
}
