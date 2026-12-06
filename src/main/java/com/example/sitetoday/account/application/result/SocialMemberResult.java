package com.example.sitetoday.account.application.result;

import java.util.UUID;
import com.example.sitetoday.account.domain.Member.Role;

public record SocialMemberResult(UUID id, Role role) {}
