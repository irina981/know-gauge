package com.knowgauge.restapi.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.knowgauge.contract.api.SignUpApi;
import com.knowgauge.contract.dto.SignUpInput;
import com.knowgauge.core.service.signup.SignUpService;

import jakarta.servlet.http.HttpServletRequest;

/** Creating an account (ADR018). */
@RestController
public class SignUpController implements SignUpApi {

	private final SignUpService signUpService;
	/** Spring's proxy of the current request. */
	private final HttpServletRequest request;

	public SignUpController(SignUpService signUpService, HttpServletRequest request) {
		this.signUpService = signUpService;
		this.request = request;
	}

	@Override
	public ResponseEntity<Void> signUp(SignUpInput input) {
		signUpService.signUp(input.email(), input.firstName(), input.lastName(), request.getRemoteAddr());
		return ResponseEntity.accepted().build();
	}
}
