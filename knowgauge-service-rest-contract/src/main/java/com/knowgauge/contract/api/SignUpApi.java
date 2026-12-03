package com.knowgauge.contract.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.knowgauge.contract.dto.SignUpInput;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Creating an account (ADR018). */
@Tag(name = "Sign-up", description = "Creating an account")
public interface SignUpApi {

	@PostMapping("/api/public/sign-up")
	@Operation(summary = "Create an account", description = "If the email may sign up and has no account yet, it gets a link to confirm the address and choose a password. The answer is the same either way, so it tells nothing about the email.")
	@ApiResponses({ @ApiResponse(responseCode = "202", description = "Accepted"),
			@ApiResponse(responseCode = "400", description = "Missing or invalid name or email"),
			@ApiResponse(responseCode = "429", description = "Too many requests"),
			@ApiResponse(responseCode = "503", description = "Sign-up is not configured") })
	ResponseEntity<Void> signUp(@RequestBody @Valid SignUpInput input);
}
