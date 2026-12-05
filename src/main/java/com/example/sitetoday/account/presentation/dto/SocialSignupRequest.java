package com.example.sitetoday.account.presentation.dto;

import com.example.sitetoday.account.domain.Member.Role;
import jakarta.validation.constraints.NotNull;

public record SocialSignupRequest(@NotNull Role role) {}
