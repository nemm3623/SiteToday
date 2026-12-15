package com.example.sitetoday.staffing.presentation;

import com.example.sitetoday.support.HttpTestSupport;
import tools.jackson.databind.JsonNode;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:tc:postgresql:17-alpine:///laborrequests")
@Tag("integration")
@Tag("http")
@DisplayName("고용주 인력 요청 HTTP")
class LaborRequestHttpTests extends HttpTestSupport {
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 1, 22, 0);
    private static final LocalDateTime END = START.plusHours(8);
    private static final String DESCRIPTION = "자재 정리";
    private static final int WORKER_COUNT = 3;
    private static final long DAILY_WAGE = 120000;
    private static final String SITE_ADDRESS = "원주시 중앙로 1";
    private static final String VALID_REQUEST = """
            {"startsAt":"%s","endsAt":"%s","workDescription":"%s",
             "workerCount":%d,"dailyWage":%d,"siteAddress":"%s"}
            """.formatted(START, END, DESCRIPTION, WORKER_COUNT, DAILY_WAGE, SITE_ADDRESS);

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
        jdbc.sql("delete from labor_requests").update();
        jdbc.sql("delete from offices").update();
        jdbc.sql("delete from members").update();
    }

    @Nested
    @DisplayName("인력 요청 등록")
    class Registration {
        @DisplayName("선택한 용역소에 인력 요청을 등록한다")
        @Test
        void employerSelectsListedOfficeAndRegistersTerms() throws Exception {
            // given
            UUID employer = member("EMPLOYER", "employer@example.org");
            login("employer@example.org");
            UUID office = UUID.randomUUID();
            addOffice(UUID.randomUUID(), member("OFFICE", "another@example.org"), "가람인력");
            addOffice(office, member("OFFICE", "office@example.org"), "원주인력");
            // when
            JsonNode listing = jsonBody(get("offices"), 200);
            assertThat(listing.size()).isEqualTo(2);
            JsonNode selected = listing.get(1);
            assertThat(selected.get("name").asString()).isEqualTo("원주인력");
            assertThat(selected.get("officeId").asString()).isEqualTo(office.toString());
            String path = "offices/" + selected.get("officeId").asString() + "/labor-requests";
            String token = csrfToken();
            HttpResponse<String> response = post(path, "application/json", VALID_REQUEST, token);
            UUID id = UUID.fromString(jsonBody(response, 201).get("requestId").asString());
            // then
            assertThat(jdbc.sql("""
                    select id, employer_id, office_id, starts_at, ends_at, work_description, worker_count, daily_wage, site_address
                    from labor_requests where employer_id = ?
                    """).param(employer).query((row, number) -> new SavedLaborRequest(
                    row.getObject("id", UUID.class), row.getObject("employer_id", UUID.class),
                    row.getObject("office_id", UUID.class), row.getObject("starts_at", LocalDateTime.class),
                    row.getObject("ends_at", LocalDateTime.class), row.getString("work_description"),
                    row.getInt("worker_count"), row.getLong("daily_wage"), row.getString("site_address"))).list())
                    .containsExactly(new SavedLaborRequest(
                            id, employer, office, START, END, DESCRIPTION, WORKER_COUNT, DAILY_WAGE, SITE_ADDRESS));
        }

        @DisplayName("CSRF 헤더 누락을 거절한다")
        @Test
        void rejectsMissingCsrfToken() throws Exception {
            String path = prepareEmployerAndOffice();

            assertError(postJsonWithoutCsrf(path, VALID_REQUEST), 403, "ACCESS_DENIED");
        }

        @DisplayName("잘못된 근무 조건을 거절한다")
        @ParameterizedTest(name = "[{index}] {arguments}")
        @ValueSource(strings = {"{}", """
                {"startsAt":"2026-12-01T22:00:00.000000100","endsAt":"2026-12-01T22:00:00.000000200",
                 "workDescription":"자재 정리","workerCount":3,"dailyWage":120000,"siteAddress":"원주시 중앙로 1"}
                """, """
                {"startsAt":"2026-12-01T22:00","endsAt":"2026-12-02T06:00","workDescription":"자재 정리",
                 "workerCount":3,"dailyWage":120000}
                """, """
                {"startsAt":"2026-12-01T22:00","endsAt":"2026-11-30T06:00","workDescription":"자재 정리",
                 "workerCount":3,"dailyWage":120000,"siteAddress":"원주시 중앙로 1"}
                """})
        void rejectsInvalidTerms(String body) throws Exception {
            String path = prepareEmployerAndOffice();

            assertError(post(path, "application/json", body, csrfToken()), 400, "INVALID_REQUEST");
        }

        @DisplayName("등록되지 않은 용역소를 거절한다")
        @Test
        void rejectsUnknownOffice() throws Exception {
            member("EMPLOYER", "employer@example.org");
            login("employer@example.org");
            String path = "offices/" + UUID.randomUUID() + "/labor-requests";

            assertError(post(path, "application/json", VALID_REQUEST, csrfToken()),
                    404, "OFFICE_NOT_FOUND");
        }
    }

    @Nested
    @DisplayName("인력 요청 접근 제어")
    class Access {
        @DisplayName("비인증 요청을 거절한다")
        @Test
        void rejectsUnauthenticatedRequests() throws Exception {
            String path = "offices/" + UUID.randomUUID() + "/labor-requests";

            assertError(get("offices"), 401, "AUTHENTICATION_REQUIRED");
            assertError(post(path, "application/json", VALID_REQUEST, csrfToken()),
                    401, "AUTHENTICATION_REQUIRED");
        }

        @DisplayName("고용주 외 역할을 거절한다")
        @ParameterizedTest(name = "[{index}] {arguments}")
        @ValueSource(strings = {"WORKER", "OFFICE", "OFFICE_APPLICANT", "ADMIN"})
        void rejectsAuthenticatedMembersWithOtherRoles(String role) throws Exception {
            String path = "offices/" + UUID.randomUUID() + "/labor-requests";
            String email = role.toLowerCase(Locale.ROOT) + "-denied@example.org";
            member(role, email);
            login(email);

            assertError(get("offices"), 403, "ACCESS_DENIED");
            assertError(post(path, "application/json", VALID_REQUEST, csrfToken()),
                    403, "ACCESS_DENIED");
        }
    }

    private String prepareEmployerAndOffice() throws Exception {
        member("EMPLOYER", "employer@example.org");
        login("employer@example.org");
        UUID office = UUID.randomUUID();
        addOffice(office, member("OFFICE", "office@example.org"), "원주인력");
        return "offices/" + office + "/labor-requests";
    }
}
