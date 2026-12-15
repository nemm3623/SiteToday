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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:tc:postgresql:17-alpine:///kakaologin")
@Tag("integration")
@Tag("http")
@DisplayName("카카오 로그인 HTTP")
class KakaoLoginTests extends HttpTestSupport {
    private static HttpServer provider;

    @DynamicPropertySource
    static void providerSettings(DynamicPropertyRegistry settings) throws IOException {
        provider = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        provider.createContext("/token", exchange -> {
            String form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String code = java.util.Arrays.stream(form.split("&"))
                    .filter(field -> field.startsWith("code="))
                    .findFirst().orElse("");
            String token = switch (code) {
                case "code=first" -> "first";
                case "code=link-code" -> "linked";
                case "code=office-role" -> "office-role";
                case "code=other-provider" -> "other-provider";
                default -> null;
            };
            if (token == null) {
                respond(exchange, 400, "{\"error\":\"invalid_grant\"}");
                return;
            }
            respond(exchange, 200, "{\"access_token\":\"" + token + "\",\"token_type\":\"Bearer\",\"expires_in\":3600}");
        });
        provider.createContext("/me", exchange -> {
            String bearer = exchange.getRequestHeaders().getFirst("Authorization");
            if ("Bearer first".equals(bearer)) {
                respond(exchange, 200, "{\"id\":812}");
            } else if ("Bearer linked".equals(bearer)) {
                respond(exchange, 200, "{\"id\":951,\"kakao_account\":{\"email\":\"link@example.org\"}}");
            } else if ("Bearer office-role".equals(bearer)) {
                respond(exchange, 200, "{\"id\":813}");
            } else if ("Bearer other-provider".equals(bearer)) {
                respond(exchange, 200, "{\"id\":814}");
            } else {
                respond(exchange, 401, "{\"error\":\"invalid_token\"}");
            }
        });
        provider.start();
        String base = "http://127.0.0.1:" + provider.getAddress().getPort();
        settings.add("kakao.client-id", () -> "test-client");
        settings.add("kakao.client-secret", () -> "test-secret");
        settings.add("kakao.redirect-uri", () -> "{baseUrl}/api/auth/kakao/callback");
        settings.add("kakao.token-uri", () -> base + "/token");
        settings.add("kakao.user-info-uri", () -> base + "/me");
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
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

    @Nested
    @DisplayName("카카오 가입과 재로그인")
    class Signup {
        @DisplayName("같은 카카오 계정으로 재로그인한다")
        @Test
        void signupAndReturnWithSameProviderIdentity() throws Exception {
            // given
            beginSignup("first");
            assertStatus(post("auth/kakao/signup", "application/json", "{\"role\":\"OFFICE_APPLICANT\"}", csrfToken()), 201);
            UUID member = currentMemberId("OFFICE_APPLICANT");
            clearSession();

            // when
            HttpResponse<String> callback = get("auth/kakao/callback?code=first&state=" + start());

            // then
            assertStatus(callback, 204);
            assertThat(currentMemberId("OFFICE_APPLICANT")).isEqualTo(member);
        }

        @DisplayName("카카오 가입 요청의 용역소 역할을 거절한다")
        @Test
        void rejectsSignupDirectlyAsOffice() throws Exception {
            // given
            beginSignup("office-role");

            // when / then
            assertStatus(post("auth/kakao/signup", "application/json", "{\"role\":\"OFFICE\"}", csrfToken()), 403);
        }

        @DisplayName("이메일 계정과 카카오 계정은 별도 회원으로 가입한다")
        @Test
        void emailAndSocialSignupCreateIndependentMemberIds() throws Exception {
            String token = csrfToken();
            assertThat(post("members", "application/json",
                    """
                    {"email":"link@example.org","password":"existing-pass","role":"EMPLOYER"}
                    """, token).statusCode()).isEqualTo(201);
            loginAs("link@example.org", "existing-pass");
            UUID original = currentMemberId("EMPLOYER");
            clearSession();
            JsonNode waiting = jsonBody(get("auth/kakao/callback?code=link-code&state=" + start()), 200);
            assertThat(waiting.path("status").asString()).isEqualTo("SIGNUP_REQUIRED");
            assertThat(post("auth/kakao/signup", "application/json", "{\"role\":\"EMPLOYER\"}", csrfToken()).statusCode()).isEqualTo(201);
            UUID social = currentMemberId("EMPLOYER");
            assertThat(social).isNotEqualTo(original);
            clearSession();
            assertThat(get("auth/kakao/callback?code=link-code&state=" + start()).statusCode()).isEqualTo(204);
            assertThat(currentMemberId("EMPLOYER")).isEqualTo(social);
        }
    }

    @Nested
    @DisplayName("콜백 거절")
    class RejectedCallback {
        @DisplayName("세션을 잃은 카카오 콜백을 거절한다")
        @Test
        void rejectsCallbackAfterSessionIsLost() throws Exception {
            // given
            String callback = "auth/kakao/callback?code=first&state=" + start();
            clearSession();

            // when / then
            assertStatus(get(callback), 401);
            assertStatus(get("auth/me"), 401);
        }

        @DisplayName("등록되지 않은 카카오 인가 코드를 거절한다")
        @Test
        void rejectsUnknownAuthorizationCode() throws Exception {
            // given
            String state = start();

            // when / then
            assertError(get("auth/kakao/callback?code=unknown&state=" + state), 401, "KAKAO_AUTH_FAILED");
        }

        @DisplayName("로그인 상태가 바뀐 세션의 콜백을 거절한다")
        @Test
        void rejectsCallbackIfSessionLoggedInAfterStartingAnonymousLogin() throws Exception {
            String state = start();
            String csrf = csrfToken();
            assertThat(post("members", "application/json",
                    """
                    {"email":"changed@example.org","password":"existing-pass","role":"WORKER"}
                    """, csrf).statusCode()).isEqualTo(201);
            loginAs("changed@example.org", "existing-pass");
            UUID original = currentMemberId("WORKER");
            assertError(get("auth/kakao/callback?code=first&state=" + state), 401, "KAKAO_AUTH_FAILED");
            assertThat(currentMemberId("WORKER")).isEqualTo(original);
        }

        @DisplayName("카카오에서 동의를 거절하면 로그인하지 않는다")
        @Test
        void rejectsCallbackWhenProviderDeniesAccess() throws Exception {
            // given
            String state = start();

            // when / then
            assertError(get("auth/kakao/callback?state=" + state + "&error=access_denied"), 401, "KAKAO_AUTH_FAILED");
            assertError(get("auth/me"), 401, "AUTHENTICATION_REQUIRED");
        }
    }

    @Nested
    @DisplayName("제공자와 계정 연결")
    class UnrelatedAccount {
        @DisplayName("다른 제공자로의 가입을 거절한다")
        @Test
        void rejectsSignupForAnotherProvider() throws Exception {
            // given
            beginSignup("other-provider");

            // when / then
            assertError(post("auth/other/signup", "application/json", "{\"role\":\"WORKER\"}", csrfToken()),
                    401, "SOCIAL_AUTH_FAILED");
            assertError(get("auth/me"), 401, "AUTHENTICATION_REQUIRED");
        }

        @DisplayName("이메일 계정 연결 경로를 제공하지 않는다")
        @Test
        void rejectsAccountLinkRequest() throws Exception {
            // given
            String email = "link-endpoint@example.org";
            assertStatus(post("members", "application/json",
                    """
                    {"email":"link-endpoint@example.org","password":"existing-pass","role":"EMPLOYER"}
                    """, csrfToken()), 201);
            loginAs(email, "existing-pass");

            // when / then
            assertStatus(post("auth/kakao/link", "application/json", "", csrfToken()), 404);
        }
    }

    private void beginSignup(String code) throws Exception {
        JsonNode waiting = jsonBody(get("auth/kakao/callback?code=" + code + "&state=" + start()), 200);
        assertThat(waiting.path("status").asString()).isEqualTo("SIGNUP_REQUIRED");
    }

    private UUID currentMemberId(String role) throws Exception {
        JsonNode member = jsonBody(get("auth/me"), 200);
        assertThat(member.path("role").asString()).isEqualTo(role);
        return UUID.fromString(member.path("memberId").asString());
    }
}
