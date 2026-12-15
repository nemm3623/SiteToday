package com.example.sitetoday.account.presentation;

import com.example.sitetoday.account.domain.Member;
import com.example.sitetoday.account.domain.Member.Role;
import com.example.sitetoday.account.domain.MemberRepository;
import com.example.sitetoday.support.HttpTestSupport;
import java.util.UUID;
import tools.jackson.databind.JsonNode;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:tc:postgresql:17-alpine:///accounttest")
@Tag("integration")
@Tag("http")
@DisplayName("이메일 계정 HTTP")
class AccountHttpTests extends HttpTestSupport {
    @Nested
    @DisplayName("이메일 로그인")
    class Login {
        @DisplayName("기존 계정으로 로그인한다")
        @Test
        void logsInWithAnExistingMember(@Autowired MemberRepository members, @Autowired PasswordEncoder encoder) throws Exception {
            // given
            UUID id = UUID.randomUUID();
            members.save(new Member(id, "existing@example.org", encoder.encode("existing-password"), Role.EMPLOYER));

            // when
            HttpResponse<String> login = login("existing@example.org", "existing-password");
            // then
            assertStatus(login, 204);
            JsonNode member = jsonBody(get("auth/me"), 200);
            assertThat(member.path("memberId").asString()).isEqualTo(id.toString());
            assertThat(member.path("role").asString()).isEqualTo("EMPLOYER");
        }
    }

    @Nested
    @DisplayName("이메일 가입")
    class Registration {
        @DisplayName("가입 후 로그인하면 인증 세션이 생성된다")
        @Test
        void signupAndLoginEstablishAnAuthenticatedSession() throws Exception {
            // given
            String token = csrfToken();
            assertError(postJsonWithoutCsrf("members", "{}"), 403, "ACCESS_DENIED");
            assertError(post("members", "application/json", "{}", token), 400, "INVALID_REQUEST");
            assertError(post("members", "application/json", "{", token), 400, "INVALID_REQUEST");
            String account = """
                    {"email":"worker@example.org","password":"long-passphrase","role":"WORKER"}
                    """;
            assertError(post("members", "application/json", account.replace("WORKER", "OFFICE"), token), 403, "OFFICE_REGISTRATION_RESTRICTED");
            // when
            HttpResponse<String> signup = post("members", "application/json", account, token);

            // then
            assertStatus(signup, 201);
            assertError(post("members", "application/json", account, token), 409, "EMAIL_ALREADY_REGISTERED");
            assertError(get("auth/me"), 401, "AUTHENTICATION_REQUIRED");
            assertError(login("worker@example.org", "incorrect"), 401, "INVALID_CREDENTIALS");
            loginAs("worker@example.org", "long-passphrase");
            JsonNode member = jsonBody(get("auth/me"), 200);
            assertThat(member.path("role").asString()).isEqualTo("WORKER");
            assertThat(member.has("password")).isFalse();
            assertThat(member.has("passwordHash")).isFalse();
            assertThat(member.toString()).doesNotContain("long-passphrase");
        }
    }

}
