package com.example.sitetoday.account.infrastructure.oauth;

import java.util.Map;

public interface SocialIdentityExtractor {
    String registrationId();
    String extractSubject(Map<String, Object> attributes);
}
