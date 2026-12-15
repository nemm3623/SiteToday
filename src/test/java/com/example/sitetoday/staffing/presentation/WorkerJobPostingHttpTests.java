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
        properties = "spring.datasource.url=jdbc:tc:postgresql:17-alpine:///workerjobpostings")
@Tag("integration")
@Tag("http")
@DisplayName("근로자 공고 조회·지원 HTTP")
class WorkerJobPostingHttpTests extends HttpTestSupport {
    private static final String COLLECTION = "worker/job-postings";
    private static final String DIRECT = """
            {"arrivalMethod":"DIRECT"}
            """;
    private static final String PICKUP = """
            {"arrivalMethod":"PICKUP"}
            """;
    private static final LocalDateTime START = LocalDateTime.of(2099, 1, 2, 8, 0);
    private static final LocalDateTime DEADLINE = START.minusHours(2);
    private static final LocalDateTime EXPIRED_DEADLINE = LocalDateTime.of(2000, 1, 1, 0, 0);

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

    @Test
    @DisplayName("시작일로 목록을 조회하고 마감된 공고도 표시한다")
    void listsPostingsByStartDateIncludingClosedPostings() throws Exception {
        // given
        UUID employer = member("EMPLOYER", "employer@example.org");
        UUID office = createOffice();
        UUID closed = seedPosting(office, employer, START.minusHours(1), EXPIRED_DEADLINE, false);
        UUID direct = seedPosting(office, employer, START, DEADLINE, false);
        UUID pickup = seedPosting(office, employer, START.plusMinutes(30), DEADLINE, true);
        seedPosting(office, employer, START.plusDays(1), DEADLINE, false);
        loginWorker();

        // when
        JsonNode list = jsonBody(get(COLLECTION + "?date=2099-01-02"), 200);

        // then
        assertThat(list).extracting(posting -> posting.path("postingId").asString())
                .containsExactly(closed.toString(), direct.toString(), pickup.toString());
    }

    @Test
    @DisplayName("공고 상세에서 현장 주소와 픽업 주소를 제공한다")
    void readsPostingDetailsIncludingPickupAddress() throws Exception {
        // given
        UUID posting = createPosting(DEADLINE, true);
        loginWorker();

        // when
        JsonNode detail = jsonBody(get(COLLECTION + "/" + posting), 200);

        // then
        assertThat(detail.path("siteAddress").asString()).isEqualTo("원주시 중앙로 1");
        assertThat(detail.path("pickupAddress").asString()).isEqualTo("원주시 중앙로 2");
    }

    @Test
    @DisplayName("없는 공고 조회에 404를 반환한다")
    void rejectsUnknownPosting() throws Exception {
        // given
        loginWorker();

        // when / then
        assertError(get(COLLECTION + "/" + UUID.randomUUID()), 404, "JOB_POSTING_NOT_FOUND");
    }

    @Test
    @DisplayName("로그인하지 않은 사용자의 공고 조회를 거절한다")
    void rejectsAnonymousBrowse() throws Exception {
        // given
        String path = COLLECTION + "?date=2099-01-02";

        // when / then
        assertError(get(path), 401, "AUTHENTICATION_REQUIRED");
    }

    @Test
    @DisplayName("고용주의 공고 조회와 지원을 거절한다")
    void rejectsEmployerBrowseAndApplication() throws Exception {
        // given
        UUID posting = createPosting(DEADLINE, false);
        login("employer@example.org");

        // when / then
        assertError(get(COLLECTION + "?date=2099-01-02"), 403, "ACCESS_DENIED");
        assertError(post(applicationPath(posting), "application/json", DIRECT, csrfToken()), 403, "ACCESS_DENIED");
    }

    @Test
    @DisplayName("CSRF 헤더가 없는 지원을 거절한다")
    void rejectsApplicationWithoutCsrfHeader() throws Exception {
        // given
        UUID posting = createPosting(DEADLINE, false);
        loginWorker();

        // when / then
        assertError(postJsonWithoutCsrf(applicationPath(posting), DIRECT), 403, "ACCESS_DENIED");
    }

    @Test
    @DisplayName("마감된 공고 지원을 거절한다")
    void rejectsApplicationAfterDeadline() throws Exception {
        // given
        UUID posting = createPosting(EXPIRED_DEADLINE, false);
        loginWorker();

        // when / then
        assertError(post(applicationPath(posting), "application/json", DIRECT, csrfToken()),
                409, "JOB_POSTING_APPLICATION_CLOSED");
    }

    @Test
    @DisplayName("픽업 미제공 공고의 픽업 지원을 거절한다")
    void rejectsPickupWhenPostingDoesNotOfferIt() throws Exception {
        // given
        UUID posting = createPosting(DEADLINE, false);
        loginWorker();

        // when / then
        assertError(post(applicationPath(posting), "application/json", PICKUP, csrfToken()),
                409, "JOB_POSTING_PICKUP_UNAVAILABLE");
    }

    @Test
    @DisplayName("시간이 겹치는 별도 공고에 직행과 픽업으로 지원할 수 있다")
    void acceptsApplicationsToOverlappingPostings() throws Exception {
        // given
        UUID employer = member("EMPLOYER", "employer@example.org");
        UUID office = createOffice();
        UUID direct = seedPosting(office, employer, START, DEADLINE, false);
        UUID pickup = seedPosting(office, employer, START.plusMinutes(30), DEADLINE, true);
        UUID worker = loginWorker();
        String token = csrfToken();

        // when
        UUID directId = applicationId(post(applicationPath(direct), "application/json", DIRECT, token));
        UUID pickupId = applicationId(post(applicationPath(pickup), "application/json", PICKUP, token));

        // then
        assertThat(savedApplications(worker)).containsExactlyInAnyOrder(
                new SavedJobApplication(directId, direct, "DIRECT"),
                new SavedJobApplication(pickupId, pickup, "PICKUP"));
    }

    @Test
    @DisplayName("같은 공고에 동시 지원하면 한 건만 저장한다")
    void savesOnlyOneConcurrentApplication() throws Exception {
        // given
        UUID posting = createPosting(DEADLINE, false);
        UUID worker = loginWorker();
        String token = csrfToken();
        CyclicBarrier start = new CyclicBarrier(2);
        Callable<HttpResponse<String>> apply = () -> {
            start.await(10, TimeUnit.SECONDS);
            return post(applicationPath(posting), "application/json", DIRECT, token);
        };

        try (ExecutorService callers = Executors.newFixedThreadPool(2)) {
            // when
            Future<HttpResponse<String>> first = callers.submit(apply);
            Future<HttpResponse<String>> second = callers.submit(apply);
            List<HttpResponse<String>> responses = List.of(
                    first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));

            // then
            assertThat(responses).extracting(HttpResponse::statusCode).containsExactlyInAnyOrder(201, 409);
            UUID createdId = applicationId(responses.stream()
                    .filter(response -> response.statusCode() == 201).findFirst().orElseThrow());
            assertError(responses.stream()
                    .filter(response -> response.statusCode() == 409).findFirst().orElseThrow(),
                    409, "JOB_APPLICATION_CONFLICT");
            assertThat(savedApplications(worker)).containsExactly(new SavedJobApplication(createdId, posting, "DIRECT"));
        }
    }

    private List<SavedJobApplication> savedApplications(UUID worker) {
        return jdbc.sql("select id, posting_id, arrival_method from job_applications where worker_id = ?")
                .param(worker)
                .query((rs, row) -> new SavedJobApplication(rs.getObject("id", UUID.class),
                        rs.getObject("posting_id", UUID.class), rs.getString("arrival_method")))
                .list();
    }

    private UUID applicationId(HttpResponse<String> response) {
        return UUID.fromString(jsonBody(response, 201).path("applicationId").asString());
    }

    private String applicationPath(UUID posting) {
        return COLLECTION + "/" + posting + "/applications";
    }

    private UUID loginWorker() throws Exception {
        UUID worker = member("WORKER", "worker@example.org");
        login("worker@example.org");
        return worker;
    }

    private UUID createPosting(LocalDateTime deadline, boolean pickup) {
        return seedPosting(createOffice(), member("EMPLOYER", "employer@example.org"), START, deadline, pickup);
    }

    private UUID createOffice() {
        UUID office = UUID.randomUUID();
        addOffice(office, member("OFFICE", "office@example.org"), "원주인력");
        return office;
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

}
