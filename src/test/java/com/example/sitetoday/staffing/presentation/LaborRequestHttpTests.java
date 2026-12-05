package com.example.sitetoday.staffing.presentation;

import com.example.sitetoday.support.HttpTestSupport;
import tools.jackson.databind.JsonNode;
import java.net.http.HttpResponse;
import java.util.Locale;
import java.util.UUID;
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
             "workerCount":3,"dailyWage":120000}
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
                """).params(id, employer, office).query(Integer.class).single()).isOne();
        assertThat(jdbc.sql("select count(*) from labor_requests where employer_id = ?").param(employer).query(Integer.class).single()).isOne();
    }

    @Test
    void rejectsMissingCsrfToken() throws Exception {
        String path = prepareEmployerAndOffice();

        assertError(post(path, "application/json", VALID_REQUEST, ""), 403, "ACCESS_DENIED");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", """
            {"startsAt":"2026-12-01T22:00","endsAt":"2026-11-30T06:00","workDescription":"자재 정리",
             "workerCount":3,"dailyWage":120000}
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

    private String prepareEmployerAndOffice() throws Exception {
        member("EMPLOYER", "employer@example.org");
        login("employer@example.org");
        UUID office = UUID.randomUUID();
        addOffice(office, member("OFFICE", "office@example.org"), "원주인력");
        return "offices/" + office + "/labor-requests";
    }
}
