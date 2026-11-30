package com.example.sitetoday.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.*;

@Configuration
class KakaoClientConfig {
    @Bean
    ClientRegistration kakaoRegistration(@Value("${kakao.client-id:}") String id,
            @Value("${kakao.client-secret:}") String secret, @Value("${kakao.redirect-uri:}") String redirect,
            @Value("${kakao.token-uri:https://kauth.kakao.com/oauth/token}") String tokenUri,
            @Value("${kakao.user-info-uri:https://kapi.kakao.com/v2/user/me}") String userInfoUri) {
        if (id.isBlank() || redirect.isBlank()) return null;
        ClientRegistration.Builder client = ClientRegistration.withRegistrationId("kakao").clientId(id)
                .clientAuthenticationMethod(secret.isBlank() ? ClientAuthenticationMethod.NONE : ClientAuthenticationMethod.CLIENT_SECRET_POST)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE).redirectUri(redirect)
                .authorizationUri("https://kauth.kakao.com/oauth/authorize").tokenUri(tokenUri)
                .userInfoUri(userInfoUri).userNameAttributeName("id").clientName("Kakao");
        if (!secret.isBlank()) client.clientSecret(secret);
        return client.build();
    }
}
