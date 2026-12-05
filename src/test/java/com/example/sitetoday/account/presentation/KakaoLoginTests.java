package com.example.sitetoday.account.presentation;

import com.example.sitetoday.support.HttpTestSupport;
import org.springframework.web.util.UriComponents;
import java.io.OutputStream;
import java.time.Duration;
import java.util.UUID;
import tools.jackson.databind.JsonNode;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import org.junit.jupiter.api.AfterAll;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.util.UriComponentsBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:kakaologin")
class KakaoLoginTests extends HttpTestSupport {
    private static HttpServer provider;

    @DynamicPropertySource
    static void providerSettings(DynamicPropertyRegistry settings) throws IOException {
        provider = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        provider.createContext("/token", exchange -> {
            String form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String token = form.contains("code=link-code") ? "linked" : "first";
            respond(exchange, "{\"access_token\":\"" + token + "\",\"token_type\":\"Bearer\",\"expires_in\":3600}");
        });
        provider.createContext("/me", exchange -> {
            String bearer = exchange.getRequestHeaders().getFirst("Authorization");
            respond(exchange, "Bearer linked".equals(bearer) ? "{\"id\":951,\"kakao_account\":{\"email\":\"link@example.org\"}}" : "{\"id\":812}");
        });
        provider.start();
        String base = "http://127.0.0.1:" + provider.getAddress().getPort();
        settings.add("kakao.client-id", () -> "test-client");
        settings.add("kakao.client-secret", () -> "test-secret");
        settings.add("kakao.redirect-uri", () -> "{baseUrl}/api/auth/kakao/callback");
        settings.add("kakao.token-uri", () -> base + "/token");
        settings.add("kakao.user-info-uri", () -> base + "/me");
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    @AfterAll
    static void stopProvider() {
        provider.stop(0);
    }

    String start() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri("").resolve("/oauth2/authorization/kakao"))
                .timeout(Duration.ofSeconds(10)).GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(302);
        UriComponents location = UriComponentsBuilder.fromUriString(response.headers().firstValue("Location").orElseThrow()).build();
        assertThat(location.getQueryParams().getFirst("client_id")).isEqualTo("test-client");
        return location.getQueryParams().getFirst("state");
    }

    @Test
    void signupAndReturnWithSameProviderIdentity() throws Exception {
        String callback = "auth/kakao/callback?code=first&state=" + start();
        assertThat(jsonBody(get(callback), 200).path("status").asString()).isEqualTo("SIGNUP_REQUIRED");
        assertError(post("auth/other/signup", "application/json", "{\"role\":\"WORKER\"}", get("auth/csrf").body()),
                401, "SOCIAL_AUTH_FAILED");
        assertError(get("auth/me"), 401, "AUTHENTICATION_REQUIRED");
        assertThat(post("auth/kakao/signup", "application/json", "{\"role\":\"OFFICE\"}", get("auth/csrf").body()).statusCode()).isEqualTo(403);
        assertThat(post("auth/kakao/signup", "application/json", "{\"role\":\"OFFICE_APPLICANT\"}", get("auth/csrf").body()).statusCode()).isEqualTo(201);
        UUID member = currentMemberId("OFFICE_APPLICANT");
        clearSession();
        assertThat(get("auth/me").statusCode()).isEqualTo(401);
        assertThat(get(callback).statusCode()).isEqualTo(401);
        assertThat(get("auth/kakao/callback?code=first&state=" + start()).statusCode()).isEqualTo(204);
        assertThat(currentMemberId("OFFICE_APPLICANT")).isEqualTo(member);
    }

    @Test
    void rejectsCallbackIfSessionLoggedInAfterStartingAnonymousLogin() throws Exception {
        String state = start();
        String csrf = get("auth/csrf").body();
        assertThat(post("members", "application/json",
                """
                {"email":"changed@example.org","password":"existing-pass","role":"WORKER"}
                """, csrf).statusCode()).isEqualTo(201);
        assertThat(post("auth/login", "application/x-www-form-urlencoded",
                "email=changed@example.org&password=existing-pass", csrf).statusCode()).isEqualTo(204);
        UUID original = currentMemberId("WORKER");
        assertError(get("auth/kakao/callback?code=first&state=" + state), 401, "KAKAO_AUTH_FAILED");
        assertThat(currentMemberId("WORKER")).isEqualTo(original);
    }

    @Test
    void emailAndSocialSignupCreateIndependentMemberIds() throws Exception {
        String token = get("auth/csrf").body();
        assertThat(post("members", "application/json",
                """
                {"email":"link@example.org","password":"existing-pass","role":"EMPLOYER"}
                """, token).statusCode()).isEqualTo(201);
        assertThat(post("auth/login", "application/x-www-form-urlencoded",
                "email=link@example.org&password=existing-pass", token).statusCode()).isEqualTo(204);
        UUID original = currentMemberId("EMPLOYER");
        assertThat(post("auth/kakao/link", "application/json", "", get("auth/csrf").body()).statusCode()).isEqualTo(404);
        clearSession();
        String state = start();
        assertError(get("auth/kakao/callback?state=" + state + "&error=access_denied"), 401, "KAKAO_AUTH_FAILED");
        assertError(get("auth/me"), 401, "AUTHENTICATION_REQUIRED");
        JsonNode waiting = jsonBody(get("auth/kakao/callback?code=link-code&state=" + start()), 200);
        assertThat(waiting.path("status").asString()).isEqualTo("SIGNUP_REQUIRED");
        assertThat(post("auth/kakao/signup", "application/json", "{\"role\":\"EMPLOYER\"}", get("auth/csrf").body()).statusCode()).isEqualTo(201);
        UUID social = currentMemberId("EMPLOYER");
        assertThat(social).isNotEqualTo(original);
        clearSession();
        assertThat(get("auth/kakao/callback?code=link-code&state=" + start()).statusCode()).isEqualTo(204);
        assertThat(currentMemberId("EMPLOYER")).isEqualTo(social);
    }

    private UUID currentMemberId(String role) throws Exception {
        JsonNode member = jsonBody(get("auth/me"), 200);
        assertThat(member.path("role").asString()).isEqualTo(role);
        return UUID.fromString(member.path("memberId").asString());
    }
}
