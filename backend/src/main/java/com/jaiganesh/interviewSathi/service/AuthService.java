package com.jaiganesh.interviewSathi.service;


import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.jaiganesh.interviewSathi.dtos.AuthResponse;
import com.jaiganesh.interviewSathi.dtos.LoginRequest;
import com.jaiganesh.interviewSathi.dtos.RegisterRequest;
import com.jaiganesh.interviewSathi.excception.EmailAlreadyExistsException;
import com.jaiganesh.interviewSathi.excception.InvalidCredentialsException;
import com.jaiganesh.interviewSathi.model.User;
import com.jaiganesh.interviewSathi.repo.UserRepository;
import com.jaiganesh.interviewSathi.security.JwtService;

import jakarta.transaction.Transactional;

@Service
public class AuthService {

	private final UserRepository users;
	private final PasswordEncoder encoder;
	private final JwtService jwt;
	public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
		super();
		this.users = users;
		this.encoder = encoder;
		this.jwt = jwt;
	}
	
	@Transactional
	public AuthResponse register(RegisterRequest req) {
		String email = normalize(req.emailId());
		if(users.existsByEmailId(email)) {
			throw new EmailAlreadyExistsException("Email already registered");
		}
		User u = new User();
		u.setUserName(req.userName());
		u.setEmailId(email);
		u.setPasswordHash(encoder.encode(req.password()));
		users.save(u);
		return new AuthResponse(jwt.generatToken(email),u.getUserName(),u.getCredits());
	}
	
	public AuthResponse login(LoginRequest req) {
		String email = normalize(req.emailId());
		User u = users.findByEmailId(email)
				.filter(x -> encoder.matches(req.password(), x.getPasswordHash()))
				.orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));
		return new AuthResponse(jwt.generatToken(email),u.getUserName(),u.getCredits());
	}
	
	private String normalize(String email) {
		return email.trim().toLowerCase();
	}
}
