package com.example.sitetoday.account.presentation;

import com.example.sitetoday.account.domain.Member;
import com.example.sitetoday.account.domain.Member.Role;
import com.example.sitetoday.account.domain.MemberRepository;
import com.example.sitetoday.support.HttpTestSupport;
import java.util.UUID;
import tools.jackson.databind.JsonNode;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:accounttest")
class AccountHttpTests extends HttpTestSupport {
    @Test
    void logsInWithAnExistingMember(@Autowired MemberRepository members, @Autowired PasswordEncoder encoder) throws Exception {
        UUID id = UUID.randomUUID();
        members.save(new Member(id, "existing@example.org", encoder.encode("existing-password"), Role.EMPLOYER));

        HttpResponse<String> login = post("auth/login", "application/x-www-form-urlencoded",
                "email=existing%40example.org&password=existing-password", get("auth/csrf").body());
        assertThat(login.statusCode()).isEqualTo(204);
        JsonNode member = jsonBody(get("auth/me"), 200);
        assertThat(member.path("memberId").asString()).isEqualTo(id.toString());
        assertThat(member.path("role").asString()).isEqualTo("EMPLOYER");
    }

    @Test
    void signupAndLoginEstablishAnAuthenticatedSession() throws Exception {
        HttpResponse<String> csrf = get("auth/csrf");
        assertThat(csrf.statusCode()).isEqualTo(200);
        String token = csrf.body();
        assertError(post("members", "application/json", "{}", ""), 403, "ACCESS_DENIED");
        assertError(post("members", "application/json", "{}", token), 400, "INVALID_REQUEST");
        assertError(post("members", "application/json", "{", token), 400, "INVALID_REQUEST");
        String account = """
                {"email":"worker@example.org","password":"long-passphrase","role":"WORKER"}
                """;
        assertError(post("members", "application/json", account.replace("WORKER", "OFFICE"), token), 403, "OFFICE_REGISTRATION_RESTRICTED");
        assertThat(post("members", "application/json", account, token).statusCode()).isEqualTo(201);
        assertError(post("members", "application/json", account, token), 409, "EMAIL_ALREADY_REGISTERED");
        assertError(get("auth/me"), 401, "AUTHENTICATION_REQUIRED");
        String credentials = "email=worker%40example.org&password=";
        String form = "application/x-www-form-urlencoded";
        assertError(post("auth/login", form, credentials + "incorrect", token), 401, "INVALID_CREDENTIALS");
        assertThat(post("auth/login", form, credentials + "long-passphrase", token).statusCode()).isEqualTo(204);
        JsonNode member = jsonBody(get("auth/me"), 200);
        assertThat(member.path("role").asString()).isEqualTo("WORKER");
        assertThat(member.has("password")).isFalse();
        assertThat(member.has("passwordHash")).isFalse();
        assertThat(member.toString()).doesNotContain("long-passphrase");
    }
}
