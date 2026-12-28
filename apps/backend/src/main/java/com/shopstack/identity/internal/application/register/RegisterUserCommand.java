package com.shopstack.identity.internal.application.register;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterUserCommand(@NotBlank @Email String email, @NotBlank @Size(min = 8, max = 72) String password,
		@NotBlank @Size(max = 120) String displayName) {
}
