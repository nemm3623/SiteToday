package com.example.sitetoday.staffing.presentation;

import com.example.sitetoday.support.HttpTestSupport;
import tools.jackson.databind.JsonNode;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:laborrequests")
class LaborRequestHttpTests extends HttpTestSupport {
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
        assertThat(post("auth/login", "application/x-www-form-urlencoded",
                "email=" + email + "&password=test-password", get("auth/csrf").body()).statusCode()).isEqualTo(204);
    }

    private void addOffice(UUID office, UUID account, String name) {
        jdbc.sql("insert into offices (id, member_id, name) values (?, ?, ?)").params(office, account, name).update();
    }

    @AfterEach
    void clearFixtures() {
        // The random-port server commits on its own thread. This class owns its H2 database.
        jdbc.sql("delete from job_applications").update();
        jdbc.sql("delete from job_postings").update();
        jdbc.sql("delete from labor_requests").update();
        jdbc.sql("delete from offices").update();
        jdbc.sql("delete from members").update();
    }

    @Test
    void employerSelectsListedOfficeAndRegistersTerms() throws Exception {
        UUID employer = member("EMPLOYER", "employer@example.org");
        login("employer@example.org");
        UUID office = UUID.randomUUID();
        addOffice(UUID.randomUUID(), member("OFFICE", "another@example.org"), "가람인력");
        addOffice(office, member("OFFICE", "office@example.org"), "원주인력");
        JsonNode listing = jsonBody(get("offices"), 200);
        assertThat(listing.size()).isEqualTo(2);
        JsonNode selected = listing.get(1);
        assertThat(selected.get("name").asString()).isEqualTo("원주인력");
        assertThat(selected.get("officeId").asString()).isEqualTo(office.toString());
        String path = "offices/" + selected.get("officeId").asString() + "/labor-requests";
        String token = get("auth/csrf").body();
        HttpResponse<String> response = post(path, "application/json", VALID_REQUEST, token);
        UUID id = UUID.fromString(jsonBody(response, 201).get("requestId").asString());
        assertThat(jdbc.sql("""
                select count(*) from labor_requests where id = ? and employer_id = ? and office_id = ?
                  and starts_at = timestamp '2026-12-01 22:00:00' and ends_at = timestamp '2026-12-02 06:00:00'
                  and work_description = '자재 정리' and worker_count = 3 and daily_wage = 120000
                  and site_address = '원주시 중앙로 1'
                """).params(id, employer, office).query(Integer.class).single()).isOne();
        assertThat(jdbc.sql("select count(*) from labor_requests where employer_id = ?").param(employer).query(Integer.class).single()).isOne();
    }

    @Test
    void officeCanReadAndPublishOnlyItsOwnRequest() throws Exception {
        String target = prepareEmployerAndOffice();
        UUID other = UUID.randomUUID();
        addOffice(other, member("OFFICE", "other@example.org"), "다른 용역소");
        String csrf = get("auth/csrf").body();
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

        String token = get("auth/csrf").body();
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

    @Test
    void readsLegacyRequestButRequiresAddressToPublish() throws Exception {
        String target = prepareEmployerAndOffice();
        String requestId = jsonBody(post(target, "application/json", VALID_REQUEST, get("auth/csrf").body()), 201)
                .path("requestId").asString();
        jdbc.sql("update labor_requests set site_address = null where id = ?")
                .param(UUID.fromString(requestId)).update();

        clearSession();
        login("office@example.org");
        String request = "office/labor-requests/" + requestId;
        assertThat(jsonBody(get(request), 200).path("requestId").asString()).isEqualTo(requestId);
        assertError(post(request + "/postings", "application/json",
                "{\"assignmentDeadline\":\"2026-12-01T21:00\"}", get("auth/csrf").body()),
                409, "LABOR_REQUEST_ADDRESS_REQUIRED");
    }

    @Test
    void rejectsMissingCsrfToken() throws Exception {
        String path = prepareEmployerAndOffice();

        assertError(post(path, "application/json", VALID_REQUEST, ""), 403, "ACCESS_DENIED");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", """
            {"startsAt":"2026-12-01T22:00","endsAt":"2026-12-02T06:00","workDescription":"자재 정리",
             "workerCount":3,"dailyWage":120000}
            """, """
            {"startsAt":"2026-12-01T22:00","endsAt":"2026-11-30T06:00","workDescription":"자재 정리",
             "workerCount":3,"dailyWage":120000,"siteAddress":"원주시 중앙로 1"}
            """})
    void rejectsInvalidTerms(String body) throws Exception {
        String path = prepareEmployerAndOffice();

        assertError(post(path, "application/json", body, get("auth/csrf").body()), 400, "INVALID_REQUEST");
    }

    @Test
    void rejectsUnknownOffice() throws Exception {
        member("EMPLOYER", "employer@example.org");
        login("employer@example.org");
        String path = "offices/" + UUID.randomUUID() + "/labor-requests";

        assertError(post(path, "application/json", VALID_REQUEST, get("auth/csrf").body()),
                404, "OFFICE_NOT_FOUND");
    }

    @Test
    void rejectsUnauthenticatedRequests() throws Exception {
        String path = "offices/" + UUID.randomUUID() + "/labor-requests";

        assertError(get("offices"), 401, "AUTHENTICATION_REQUIRED");
        assertError(post(path, "application/json", VALID_REQUEST, get("auth/csrf").body()),
                401, "AUTHENTICATION_REQUIRED");
    }

    @ParameterizedTest
    @ValueSource(strings = {"WORKER", "OFFICE", "OFFICE_APPLICANT", "ADMIN"})
    void rejectsAuthenticatedMembersWithOtherRoles(String role) throws Exception {
        String path = "offices/" + UUID.randomUUID() + "/labor-requests";
        String email = role.toLowerCase(Locale.ROOT) + "-denied@example.org";
        member(role, email);
        login(email);

        assertError(get("offices"), 403, "ACCESS_DENIED");
        assertError(post(path, "application/json", VALID_REQUEST, get("auth/csrf").body()),
                403, "ACCESS_DENIED");
    }

    @Test
    void workerBrowsesAndAppliesToOverlappingPostings() throws Exception {
        UUID worker = member("WORKER", "worker@example.org");
        UUID employer = member("EMPLOYER", "employer@example.org");
        UUID office = UUID.randomUUID();
        addOffice(office, member("OFFICE", "office@example.org"), "원주인력");
        LocalDateTime startsAt = LocalDateTime.of(2099, 1, 2, 8, 0);
        UUID direct = seedPosting(office, employer, startsAt, startsAt.minusHours(2), false);
        UUID pickup = seedPosting(office, employer, startsAt.plusMinutes(30), startsAt.minusHours(2), true);
        seedPosting(office, employer, startsAt.plusDays(1), startsAt, false);
        UUID closed = seedPosting(office, employer, startsAt, LocalDateTime.of(2000, 1, 1, 0, 0), false);

        String collection = "worker/job-postings";
        assertError(get(collection + "?date=2099-01-02"), 401, "AUTHENTICATION_REQUIRED");
        login("employer@example.org");
        assertError(get(collection + "?date=2099-01-02"), 403, "ACCESS_DENIED");
        clearSession();
        login("worker@example.org");
        JsonNode list = jsonBody(get(collection + "?date=2099-01-02"), 200);
        assertThat(list.size()).isEqualTo(3);
        assertThat(list.get(2).path("postingId").asString()).isEqualTo(pickup.toString());
        JsonNode detail = jsonBody(get(collection + "/" + pickup), 200);
        assertThat(detail.path("siteAddress").asString()).isEqualTo("원주시 중앙로 1");
        assertThat(detail.path("pickupAddress").asString()).isEqualTo("원주시 중앙로 2");
        assertError(get(collection + "/" + UUID.randomUUID()), 404, "JOB_POSTING_NOT_FOUND");

        String token = get("auth/csrf").body();
        String pickupBody = "{\"arrivalMethod\":\"PICKUP\"}";
        String directBody = "{\"arrivalMethod\":\"DIRECT\"}";
        String directPath = collection + "/" + direct + "/applications";
        assertError(post(directPath, "application/json", pickupBody, token), 409, "JOB_POSTING_PICKUP_UNAVAILABLE");
        assertError(post(collection + "/" + closed + "/applications", "application/json", directBody, token),
                409, "JOB_POSTING_APPLICATION_CLOSED");

        try (ExecutorService callers = Executors.newFixedThreadPool(2)) {
            CyclicBarrier start = new CyclicBarrier(2);
            Callable<HttpResponse<String>> apply = () -> {
                start.await(10, TimeUnit.SECONDS);
                return post(directPath, "application/json", directBody, token);
            };
            Future<HttpResponse<String>> first = callers.submit(apply);
            Future<HttpResponse<String>> second = callers.submit(apply);
            List<HttpResponse<String>> responses = List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));
            assertThat(responses).extracting(HttpResponse::statusCode).containsExactlyInAnyOrder(201, 409);
            for (HttpResponse<String> response : responses) {
                if (response.statusCode() == 409) {
                    assertError(response, 409, "JOB_APPLICATION_CONFLICT");
                } else {
                    assertThat(jsonBody(response, 201).path("applicationId").asString()).isNotBlank();
                }
            }
        }
        jsonBody(post(collection + "/" + pickup + "/applications", "application/json", pickupBody, token), 201);
        assertThat(jdbc.sql("""
                select arrival_method from job_applications where worker_id = ?
                """).param(worker).query(String.class).list()).containsExactlyInAnyOrder("DIRECT", "PICKUP");
    }

    private UUID seedPosting(UUID office, UUID employer, LocalDateTime startsAt, LocalDateTime deadline,
                             boolean pickup) {
        UUID request = UUID.randomUUID();
        jdbc.sql("""
                insert into labor_requests (id, office_id, employer_id, starts_at, ends_at, work_description,
                                            worker_count, daily_wage, site_address)
                values (?, ?, ?, ?, ?, '자재 정리', 3, 120000, '원주시 중앙로 1')
                """).params(request, office, employer, startsAt, startsAt.plusHours(8)).update();
        UUID posting = UUID.randomUUID();
        jdbc.sql("""
                insert into job_postings (id, labor_request_id, assignment_deadline, pickup_address, pickup_at)
                values (?, ?, ?, ?, ?)
                """).params(posting, request, deadline, pickup ? "원주시 중앙로 2" : null,
                pickup ? startsAt.minusHours(1) : null).update();
        return posting;
    }

    private String prepareEmployerAndOffice() throws Exception {
        member("EMPLOYER", "employer@example.org");
        login("employer@example.org");
        UUID office = UUID.randomUUID();
        addOffice(office, member("OFFICE", "office@example.org"), "원주인력");
        return "offices/" + office + "/labor-requests";
    }
}
