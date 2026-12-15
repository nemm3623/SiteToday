package com.example.sitetoday.staffing.presentation;

import com.example.sitetoday.support.HttpTestSupport;
import tools.jackson.databind.JsonNode;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:tc:postgresql:17-alpine:///officejobpostings")
@Tag("integration")
@Tag("http")
@DisplayName("용역소 공고 게시 HTTP")
class OfficeJobPostingHttpTests extends HttpTestSupport {
    private static final String VALID_REQUEST = """
            {"startsAt":"2026-12-01T22:00","endsAt":"2026-12-02T06:00","workDescription":"자재 정리",
             "workerCount":3,"dailyWage":120000,"siteAddress":"원주시 중앙로 1"}
            """;

    @Autowired private JdbcClient jdbc;
    @Autowired private PasswordEncoder encoder;

    private UUID member(String role, String email) {
        UUID id = UUID.randomUUID();
        jdbc.sql("insert into members (id, email, password_hash, role) values (?, ?, ?, ?)")
                .params(id, email, encoder.encode("test-password"), role).update();
        return id;
    }

    private void login(String email) throws Exception {
        loginAs(email, "test-password");
    }

    private void addOffice(UUID office, UUID account, String name) {
        jdbc.sql("insert into offices (id, member_id, name) values (?, ?, ?)").params(office, account, name).update();
    }

    @AfterEach
    void clearFixtures() {
        // The random-port server commits on its own thread. This class owns its PostgreSQL database.
        jdbc.sql("delete from job_applications").update();
        jdbc.sql("delete from job_postings").update();
        jdbc.sql("delete from labor_requests").update();
        jdbc.sql("delete from offices").update();
        jdbc.sql("delete from members").update();
    }

    @DisplayName("자기 용역소 요청만 조회하고 게시한다")
    @Test
    void officeCanReadAndPublishOnlyItsOwnRequest() throws Exception {
        String target = prepareEmployerAndOffice();
        UUID other = UUID.randomUUID();
        addOffice(other, member("OFFICE", "other@example.org"), "다른 용역소");
        String csrf = csrfToken();
        String own = jsonBody(post(target, "application/json", VALID_REQUEST, csrf), 201)
                .path("requestId").asString();
        String foreign = jsonBody(post("offices/" + other + "/labor-requests", "application/json", VALID_REQUEST, csrf), 201)
                .path("requestId").asString();
        assertError(get("office/labor-requests"), 403, "ACCESS_DENIED");

        clearSession();
        login("office@example.org");
        String collection = "office/labor-requests";
        JsonNode requests = jsonBody(get(collection), 200);
        assertThat(requests.size()).isOne();
        assertThat(requests.get(0).path("requestId").asString()).isEqualTo(own);
        assertThat(jsonBody(get(collection + "/" + own), 200).path("siteAddress").asString())
                .isEqualTo("원주시 중앙로 1");
        assertError(get(collection + "/" + foreign), 404, "LABOR_REQUEST_NOT_FOUND");

        String token = csrfToken();
        String posting = """
                {"assignmentDeadline":"2026-12-01T21:00","pickupAddress":"원주시 중앙로 2","pickupAt":"2026-12-01T21:30"}
                """;
        assertError(post(collection + "/" + foreign + "/postings", "application/json", posting, token),
                404, "LABOR_REQUEST_NOT_FOUND");
        String path = collection + "/" + own + "/postings";
        assertError(post(path, "application/json",
                "{\"assignmentDeadline\":\"2026-12-01T22:00\"}", token), 400, "INVALID_REQUEST");
        assertError(post(path, "application/json",
                "{\"assignmentDeadline\":\"2026-12-01T21:00\",\"pickupAt\":\"2026-12-01T21:30\"}", token),
                400, "INVALID_REQUEST");
        UUID postingId;
        try (ExecutorService callers = Executors.newFixedThreadPool(2)) {
            CyclicBarrier start = new CyclicBarrier(2);
            Callable<HttpResponse<String>> publish = () -> {
                start.await(10, TimeUnit.SECONDS);
                return post(path, "application/json", posting, token);
            };
            Future<HttpResponse<String>> first = callers.submit(publish);
            Future<HttpResponse<String>> second = callers.submit(publish);
            List<HttpResponse<String>> responses = List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));
            assertThat(responses).extracting(HttpResponse::statusCode).containsExactlyInAnyOrder(201, 409);
            HttpResponse<String> created = responses.stream()
                    .filter(response -> response.statusCode() == 201).findFirst().orElseThrow();
            postingId = UUID.fromString(jsonBody(created, 201).path("postingId").asString());
            assertError(responses.stream().filter(response -> response.statusCode() == 409).findFirst().orElseThrow(),
                    409, "JOB_POSTING_CONFLICT");
        }
        assertThat(jdbc.sql("select id from job_postings where labor_request_id = ?")
                .param(UUID.fromString(own)).query(UUID.class).list()).containsExactly(postingId);
    }

    @DisplayName("마감과 픽업이 같은 마이크로초면 거절하고 1마이크로초 간격은 절삭해 저장한다")
    @Test
    void validatesPostingTimesAtMicrosecondPrecision() throws Exception {
        // given
        String target = prepareEmployerAndOffice();
        String requestId = jsonBody(post(target, "application/json", VALID_REQUEST, csrfToken()), 201)
                .path("requestId").asString();
        clearSession();
        login("office@example.org");
        String path = "office/labor-requests/" + requestId + "/postings";
        String token = csrfToken();
        String posting = """
                {"assignmentDeadline":"2026-12-01T21:00:00.000000900",
                 "pickupAddress":"원주시 중앙로 2","pickupAt":"2026-12-01T21:00:00.%s"}
                """;

        // when
        var same = post(path, "application/json", posting.formatted("000000999"), token);
        var next = post(path, "application/json", posting.formatted("000001900"), token);

        // then
        assertError(same, 400, "INVALID_REQUEST");
        assertThat(next.statusCode()).isEqualTo(201);
        LocalDateTime deadline = LocalDateTime.of(2026, 12, 1, 21, 0);
        assertThat(jdbc.sql("select assignment_deadline, pickup_at from job_postings where labor_request_id = ?")
                .param(UUID.fromString(requestId))
                .query((row, index) -> List.of(row.getObject(1, LocalDateTime.class),
                        row.getObject(2, LocalDateTime.class))).single())
                .containsExactly(deadline, deadline.plusNanos(1_000));
    }

    @DisplayName("현장 주소가 없는 기존 요청은 조회만 허용한다")
    @Test
    void readsLegacyRequestButRequiresAddressToPublish() throws Exception {
        String target = prepareEmployerAndOffice();
        String requestId = jsonBody(post(target, "application/json", VALID_REQUEST, csrfToken()), 201)
                .path("requestId").asString();
        jdbc.sql("update labor_requests set site_address = null where id = ?")
                .param(UUID.fromString(requestId)).update();

        clearSession();
        login("office@example.org");
        String request = "office/labor-requests/" + requestId;
        assertThat(jsonBody(get(request), 200).path("requestId").asString()).isEqualTo(requestId);
        assertError(post(request + "/postings", "application/json",
                "{\"assignmentDeadline\":\"2026-12-01T21:00\"}", csrfToken()),
                409, "LABOR_REQUEST_ADDRESS_REQUIRED");
    }

    private String prepareEmployerAndOffice() throws Exception {
        member("EMPLOYER", "employer@example.org");
        login("employer@example.org");
        UUID office = UUID.randomUUID();
        addOffice(office, member("OFFICE", "office@example.org"), "원주인력");
        return "offices/" + office + "/labor-requests";
    }
}
