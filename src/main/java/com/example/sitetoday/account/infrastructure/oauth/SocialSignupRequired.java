package com.example.sitetoday.account.infrastructure.oauth;

import com.example.sitetoday.account.domain.SocialIdentity;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;

public class SocialSignupRequired extends OAuth2AuthenticationException {
    private final SocialIdentity identity;

    SocialSignupRequired(SocialIdentity identity) {
        super(new OAuth2Error("signup_required"));
        this.identity = identity;
    }

    public SocialIdentity identity() { return identity; }
}
