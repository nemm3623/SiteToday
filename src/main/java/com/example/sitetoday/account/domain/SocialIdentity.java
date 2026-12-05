package com.example.sitetoday.account.domain;

public record SocialIdentity(String provider, String subject) {
    public SocialIdentity {
        if (provider == null || provider.isBlank() || subject == null || subject.isBlank()) {
            throw new IllegalArgumentException("Social provider and subject are required");
        }
    }
}
