package com.example.sitetoday.staffing.presentation;

import com.example.sitetoday.support.HttpTestSupport;
import java.util.List;
import java.util.UUID;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import tools.jackson.databind.JsonNode;
import org.springframework.boot.test.context.SpringBootTest;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:tc:postgresql:17-alpine:///officeapplications")
@Tag("integration")
@Tag("http")
@DisplayName("용역소 신청 HTTP")
class OfficeApplicationTests extends HttpTestSupport {
    @Autowired JdbcClient jdbc;
    @Autowired PasswordEncoder encoder;

    @AfterEach
    void clearFixtures() {
        jdbc.sql("delete from offices").update();
        jdbc.sql("delete from office_applications").update();
        jdbc.sql("delete from members").update();
    }

    @Nested
    @DisplayName("신청 제출")
    class Submission {
        @DisplayName("신청자는 제출할 수 있고 심사 권한이 없다")
        @Test
        void applicantCanSubmitButCannotApprove() throws Exception {
            // given
            String token = csrfToken();
            HttpResponse<String> signup = post("members", "application/json",
                    """
                    {"email":"applicant@example.org","password":"applicant-pass","role":"OFFICE_APPLICANT"}
                    """, token);
            assertStatus(signup, 201);
            loginAs("applicant@example.org", "applicant-pass");
            token = csrfToken();
            String application = """
                    {"officeName":"원주인력","businessNumber":"1234567890","contact":"010-1234-5678"}
                    """;
            for (String invalidContact : List.of("-------", "   1   ", "123-456")) {
                String invalidApplication = application.replace("010-1234-5678", invalidContact);
                assertError(post("office-applications", "application/json", invalidApplication, token), 400, "INVALID_REQUEST");
            }
            // when
            HttpResponse<String> submitted = post("office-applications", "application/json", application, token);

            // then
            assertStatus(submitted, 201);
            assertError(post("office-applications", "application/json", application, token), 409, "APPLICATION_CONFLICT");
            UUID applicant = UUID.fromString(jsonBody(get("auth/me"), 200).path("memberId").asString());
            assertError(get("admin/office-applications"), 403, "ACCESS_DENIED");
            assertError(post("admin/office-applications/" + applicant + "/review", "application/json",
                    "{\"decision\":\"APPROVED\"}", token), 403, "ACCESS_DENIED");
            assertThat(jsonBody(get("office-applications/me"), 200).path("status").asString()).isEqualTo("PENDING");
        }
    }

    @Nested
    @DisplayName("신청 심사")
    class Review {
        @ParameterizedTest(name = "[{index}] 심사 결과 {0}")
        @ValueSource(strings = {"APPROVED", "REJECTED"})
        @DisplayName("심사 결과를 저장한다")
        void storesReviewDecision(String decision) throws Exception {
            // given
            UUID applicant = createApplicantWithPendingApplication();
            loginAsAdmin();
            JsonNode pending = jsonBody(get("admin/office-applications"), 200);
            assertThat(pending).anySatisfy(application ->
                    assertThat(application.path("memberId").asString()).isEqualTo(applicant.toString()));

            // when
            assertStatus(post(reviewPath(applicant), "application/json", decisionBody(decision), csrfToken()), 204);

            // then
            boolean approved = decision.equals("APPROVED");
            assertThat(jdbc.sql("select role from members where id = ?").param(applicant).query(String.class).single())
                    .isEqualTo(approved ? "OFFICE" : "OFFICE_APPLICANT");
            assertThat(jdbc.sql("select count(*) from offices where member_id = ?").param(applicant).query(Integer.class).single())
                    .isEqualTo(approved ? 1 : 0);
            assertThat(jdbc.sql("select status from office_applications where member_id = ?").param(applicant).query(String.class).single())
                    .isEqualTo(decision);
        }

        @ParameterizedTest(name = "[{index}] 이미 심사한 결과 {0}")
        @ValueSource(strings = {"APPROVED", "REJECTED"})
        @DisplayName("이미 심사한 신청의 재심사를 거절한다")
        void rejectsReviewForAlreadyReviewedApplication(String decision) throws Exception {
            // given
            UUID applicant = createApplicantWithPendingApplication();
            loginAsAdmin();
            String path = reviewPath(applicant);
            String token = csrfToken();
            assertStatus(post(path, "application/json", decisionBody(decision), token), 204);

            // when / then
            assertError(post(path, "application/json", decisionBody(decision), token), 409, "APPLICATION_CONFLICT");
            assertThat(jdbc.sql("select status from office_applications where member_id = ?").param(applicant).query(String.class).single())
                    .isEqualTo(decision);
        }
    }

    private UUID createApplicantWithPendingApplication() {
        UUID applicant = UUID.randomUUID();
        jdbc.sql("insert into members (id, role) values (?, 'OFFICE_APPLICANT')").param(applicant).update();
        jdbc.sql("""
                insert into office_applications (member_id, office_name, business_number, contact, status)
                values (?, '원주인력', '1234567890', '01012345678', 'PENDING')
                """).param(applicant).update();
        return applicant;
    }

    private void loginAsAdmin() throws Exception {
        UUID admin = UUID.randomUUID();
        String email = admin + "@example.org";
        jdbc.sql("insert into members (id, email, password_hash, role) values (?, ?, ?, 'ADMIN')")
                .params(admin, email, encoder.encode("review-pass")).update();
        loginAs(email, "review-pass");
    }

    private String reviewPath(UUID applicant) {
        return "admin/office-applications/" + applicant + "/review";
    }

    private String decisionBody(String decision) {
        return "{\"decision\":\"" + decision + "\"}";
    }
}
