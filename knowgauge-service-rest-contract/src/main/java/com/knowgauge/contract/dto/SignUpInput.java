package com.knowgauge.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Who wants an account. The password is chosen through the emailed link, never sent here")
public record SignUpInput(@Schema(example = "Ana") @NotBlank @Size(max = 100) String firstName,
		@Schema(example = "Petrovic") @NotBlank @Size(max = 100) String lastName,
		@Schema(example = "ana@example.com") @NotBlank @Email @Size(max = 320) String email) {
}
