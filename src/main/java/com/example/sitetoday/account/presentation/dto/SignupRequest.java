package com.example.sitetoday.account.presentation.dto;

import com.example.sitetoday.account.application.command.RegisterMemberCommand;
import com.example.sitetoday.account.domain.Member;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 128) String password,
        @NotNull Member.Role role
) {
    public RegisterMemberCommand toCommand() {
        return new RegisterMemberCommand(email, password, role);
    }
}
