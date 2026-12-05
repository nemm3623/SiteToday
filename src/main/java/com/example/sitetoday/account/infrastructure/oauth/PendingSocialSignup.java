package com.example.sitetoday.account.infrastructure.oauth;

import com.example.sitetoday.account.domain.SocialIdentity;
import java.time.Instant;

public record PendingSocialSignup(SocialIdentity identity, Instant expires) {
    public static final String SESSION_KEY = "social.signup";
}
