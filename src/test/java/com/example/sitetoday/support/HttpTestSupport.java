package com.example.sitetoday.support;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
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
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(response.headers().firstValue("Content-Type").orElse("")).startsWith("application/json");
        return mapper.readTree(response.body());
    }

    protected URI uri(String path) {
        return URI.create("http://localhost:" + port + "/api/" + path);
    }

    protected HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return client.send(HttpRequest.newBuilder(uri(path)).timeout(Duration.ofSeconds(10)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<String> post(String path, String type, String body, String token) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri(path)).timeout(Duration.ofSeconds(10)).header("Content-Type", type)
                .header("X-CSRF-TOKEN", token).POST(HttpRequest.BodyPublishers.ofString(body)).build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    protected void assertError(HttpResponse<String> response, int status, String code) {
        JsonNode error = jsonBody(response, status);
        assertThat(error.path("code").asString()).isEqualTo(code);
        assertThat(error.path("message").isString()).isTrue();
        assertThat(error.path("message").asString()).isNotBlank();
    }
}
