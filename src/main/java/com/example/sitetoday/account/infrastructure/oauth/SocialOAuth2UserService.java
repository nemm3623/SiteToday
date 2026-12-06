package com.example.sitetoday.account.infrastructure.oauth;

import com.example.sitetoday.account.application.result.SocialMemberResult;
import com.example.sitetoday.account.application.SocialAccountService;
import java.util.*;
import com.example.sitetoday.account.domain.SocialIdentity;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.core.user.*;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SocialOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {
    private final DefaultOAuth2UserService provider = new DefaultOAuth2UserService();
    private final SocialAccountService accounts;

    private final List<SocialIdentityExtractor> extractors;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest request) {
        String registration = request.getClientRegistration().getRegistrationId();
        SocialIdentityExtractor extractor = extractors.stream().filter(candidate -> candidate.registrationId().equals(registration))
                .findFirst().orElseThrow(() -> new OAuth2AuthenticationException(new OAuth2Error("unsupported_provider")));
        SocialIdentity identity = new SocialIdentity(registration, extractor.extractSubject(provider.loadUser(request).getAttributes()));
        SocialMemberResult member = accounts.find(identity).orElseThrow(() -> new SocialSignupRequired(identity));
        return new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("ROLE_" + member.role().name())),
                Map.of("memberId", member.id().toString()), "memberId");
    }
}
