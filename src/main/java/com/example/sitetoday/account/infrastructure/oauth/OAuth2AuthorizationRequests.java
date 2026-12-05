package com.example.sitetoday.account.infrastructure.oauth;

import jakarta.servlet.http.*;
import java.time.Instant;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.web.*;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Component;

@Component
public class OAuth2AuthorizationRequests implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {
    private final HttpSessionOAuth2AuthorizationRequestRepository sessions = new HttpSessionOAuth2AuthorizationRequestRepository();
    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        return sessions.loadAuthorizationRequest(request);
    }

    @Override
    public void saveAuthorizationRequest(OAuth2AuthorizationRequest authorization, HttpServletRequest request,
                                         HttpServletResponse response) {
        if (authorization != null) {
            request.getSession().removeAttribute(PendingSocialSignup.SESSION_KEY);
            authorization = OAuth2AuthorizationRequest.from(authorization)
                    .attributes(attributes -> attributes.put("expires", Instant.now().plusSeconds(600))).build();
        }
        sessions.saveAuthorizationRequest(authorization, request, response);
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(HttpServletRequest request, HttpServletResponse response) {
        OAuth2AuthorizationRequest authorization = sessions.removeAuthorizationRequest(request, response);
        if (authorization == null) return null;
        Instant expires = authorization.getAttribute("expires");
        Authentication current = SecurityContextHolder.getContext().getAuthentication();
        String provider = authorization.getAttribute("registration_id");
        String expectedCallback = request.getContextPath() + "/api/auth/" + provider + "/callback";
        return expectedCallback.equals(request.getRequestURI()) && expires != null && Instant.now().isBefore(expires)
                && current == null ? authorization : null;
    }
}
