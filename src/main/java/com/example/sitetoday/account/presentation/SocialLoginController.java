package com.example.sitetoday.account.presentation;

import com.example.sitetoday.account.application.SocialAccountService;
import com.example.sitetoday.account.application.result.SocialMemberResult;
import com.example.sitetoday.account.presentation.dto.SocialSignupRequest;
import com.example.sitetoday.account.infrastructure.oauth.PendingSocialSignup;
import com.example.sitetoday.common.exception.BusinessException;
import static com.example.sitetoday.account.domain.AccountErrorCode.socialAuthFailed;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth/{provider}")
@RequiredArgsConstructor
class SocialLoginController {
    private final SocialAccountService accounts;

    @PostMapping("/signup")
    ResponseEntity<?> signup(@PathVariable String provider, @Valid @RequestBody SocialSignupRequest signup, HttpServletRequest request, HttpServletResponse response,
                             Principal principal) {
        HttpSession session = request.getSession();
        PendingSocialSignup pending = (PendingSocialSignup) session.getAttribute(PendingSocialSignup.SESSION_KEY);
        if (principal != null || pending == null || !provider.equals(pending.identity().provider()) || pending.expires().isBefore(Instant.now()))
            throw new BusinessException(socialAuthFailed(provider));
        SocialMemberResult member = accounts.signup(pending.identity(), signup.role());
        session.removeAttribute(PendingSocialSignup.SESSION_KEY);
        authenticate(member, request, response);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("memberId", member.id()));
    }

    private void authenticate(SocialMemberResult member, HttpServletRequest request, HttpServletResponse response) {
        UsernamePasswordAuthenticationToken auth = UsernamePasswordAuthenticationToken.authenticated(member.id().toString(), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + member.role().name())));
        request.changeSessionId();
        new CsrfAuthenticationStrategy(new HttpSessionCsrfTokenRepository()).onAuthentication(auth, request, response);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context, request, response);
    }
}
