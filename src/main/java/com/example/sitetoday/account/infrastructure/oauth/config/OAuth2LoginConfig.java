package com.example.sitetoday.account.infrastructure.oauth.config;

import com.example.sitetoday.account.domain.AccountErrorCode;
import com.example.sitetoday.account.infrastructure.oauth.*;
import com.example.sitetoday.common.exception.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.client.registration.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.ObjectMapper;

@Configuration
class OAuth2LoginConfig {
    @Bean
    ClientRegistrationRepository registrations(java.util.List<ClientRegistration> clients) {
        return clients.isEmpty() ? registrationId -> null : new InMemoryClientRegistrationRepository(clients);
    }

    @Bean
    @Order(1)
    SecurityFilterChain socialLogin(HttpSecurity http, OAuth2AuthorizationRequests requests,
            SocialOAuth2UserService users, ObjectMapper mapper) throws Exception {
        String callback = "/api/auth/*/callback";
        return http.securityMatcher("/oauth2/authorization/*", callback)
                .oauth2Login(login -> login.loginProcessingUrl(callback)
                        .authorizationEndpoint(endpoint -> endpoint.authorizationRequestRepository(requests))
                        .userInfoEndpoint(endpoint -> endpoint.userService(users))
                        .successHandler((request, response, authentication) -> response.setStatus(204))
                        .failureHandler((request, response, error) -> failed(request, response, error, mapper)))
                .build();
    }

    private void failed(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception,
                        ObjectMapper mapper) throws IOException {
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        if (exception instanceof SocialSignupRequired pending) {
            request.getSession().setAttribute(PendingSocialSignup.SESSION_KEY,
                    new PendingSocialSignup(pending.identity(), Instant.now().plusSeconds(600)));
            mapper.writeValue(response.getOutputStream(), Map.of("status", "SIGNUP_REQUIRED"));
            return;
        }
        ErrorCode error = exception.getCause() instanceof BusinessException business
                ? business.errorCode() : AccountErrorCode.socialAuthFailed(request.getServletPath().split("/")[3]);
        response.setStatus(ErrorResponse.statusFor(error).value());
        mapper.writeValue(response.getOutputStream(), ErrorResponse.from(error));
    }
}
