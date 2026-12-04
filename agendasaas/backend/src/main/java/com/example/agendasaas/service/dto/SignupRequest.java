package com.example.agendasaas.service.dto;

import com.example.agendasaas.config.Constants;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** A customer signing up in one company. The company comes from the URL; the role is always CUSTOMER. */
public record SignupRequest(
    @NotBlank @Pattern(regexp = Constants.LOGIN_REGEX) @Size(min = 3, max = 50) String login,
    @NotBlank @Email @Size(max = 120) String email,
    @NotBlank @Size(min = 4, max = 100) String password,
    @NotBlank @Size(max = 120) String fullName,
    @Size(max = 30) String phone
) {}
