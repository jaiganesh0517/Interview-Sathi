package com.jaiganesh.interviewSathi.security;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {
   
	private final JwtService jwtService;
	
	public JwtAuthFilter(JwtService jwtService) {
		this.jwtService = jwtService;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String header = request.getHeader("Authorization");
		if(header != null && header.startsWith("Bearer ")) {
			try {
				String email = jwtService.extractEmail(header.substring(7));
				var auth = new UsernamePasswordAuthenticationToken(email, null , List.of());
				SecurityContextHolder.getContext().setAuthentication(auth);
			} catch(JwtException | IllegalArgumentException e) {
				
			}
		}
		filterChain.doFilter(request,response);
	}
	
}
