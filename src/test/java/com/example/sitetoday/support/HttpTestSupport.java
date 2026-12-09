package com.example.sitetoday.support;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

public abstract class HttpTestSupport {
    @LocalServerPort int port;
    @Autowired private ObjectMapper mapper;
    private final CookieManager cookies = new CookieManager();
    protected final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .cookieHandler(cookies)
            .build();

    protected void clearSession() {
        cookies.getCookieStore().removeAll();
    }

    protected JsonNode jsonBody(HttpResponse<String> response, int status) {
        assertStatus(response, status);
        assertThat(response.headers().firstValue("Content-Type").orElse("")).startsWith("application/json");
        return mapper.readTree(response.body());
    }

    protected URI uri(String path) {
        return URI.create("http://localhost:" + port + "/api/" + path);
    }

    protected HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return send(HttpRequest.newBuilder(uri(path)).GET());
    }

    protected HttpResponse<String> post(String path, String type, String body, String token)
            throws IOException, InterruptedException {
        return send(postRequest(path, type, body).header("X-CSRF-TOKEN", token));
    }

    protected HttpResponse<String> postJsonWithoutCsrf(String path, String body)
            throws IOException, InterruptedException {
        return send(postRequest(path, "application/json", body));
    }

    protected String csrfToken() throws IOException, InterruptedException {
        HttpResponse<String> response = get("auth/csrf");
        assertStatus(response, 200);
        assertThat(response.body()).isNotBlank();
        return response.body();
    }

    protected HttpResponse<String> login(String email, String password)
            throws IOException, InterruptedException {
        String form = "email=" + URLEncoder.encode(email, StandardCharsets.UTF_8)
                + "&password=" + URLEncoder.encode(password, StandardCharsets.UTF_8);
        return post("auth/login", "application/x-www-form-urlencoded", form, csrfToken());
    }

    protected void loginAs(String email, String password) throws IOException, InterruptedException {
        assertStatus(login(email, password), 204);
    }

    protected void assertStatus(HttpResponse<String> response, int status) {
        assertThat(response.statusCode())
                .as("%s %s", response.request().method(), response.request().uri().getPath())
                .isEqualTo(status);
    }

    private HttpRequest.Builder postRequest(String path, String type, String body) {
        return HttpRequest.newBuilder(uri(path)).header("Content-Type", type)
                .POST(HttpRequest.BodyPublishers.ofString(body));
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
        return client.send(request.timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString());
    }

    protected void assertError(HttpResponse<String> response, int status, String code) {
        JsonNode error = jsonBody(response, status);
        assertThat(error.path("code").asString()).isEqualTo(code);
        assertThat(error.path("message").isString()).isTrue();
        assertThat(error.path("message").asString()).isNotBlank();
    }
}
