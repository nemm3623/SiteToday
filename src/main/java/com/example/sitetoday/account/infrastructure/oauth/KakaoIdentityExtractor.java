package com.example.sitetoday.account.infrastructure.oauth;

import java.util.Map;
import org.springframework.security.oauth2.core.*;
import org.springframework.stereotype.Component;

@Component
class KakaoIdentityExtractor implements SocialIdentityExtractor {
    public String registrationId() { return "kakao"; }

    public String extractSubject(Map<String, Object> attributes) {
        Object id = attributes.get("id");
        if (id instanceof Long || id instanceof Integer) return id.toString();
        throw new OAuth2AuthenticationException(new OAuth2Error("invalid_user_info"));
    }
}
