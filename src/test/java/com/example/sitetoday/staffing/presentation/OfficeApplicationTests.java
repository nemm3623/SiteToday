package com.example.sitetoday.staffing.presentation;

import com.example.sitetoday.support.HttpTestSupport;
import java.util.List;
import java.util.UUID;
import java.net.http.HttpResponse;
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
        properties = "spring.datasource.url=jdbc:h2:mem:officeapplications")
class OfficeApplicationTests extends HttpTestSupport {
    @Autowired JdbcClient jdbc;
    @Autowired PasswordEncoder encoder;

    @Test
    void applicantCanSubmitButCannotApprove() throws Exception {
        String token = get("auth/csrf").body();
        HttpResponse<String> signup = post("members", "application/json",
                """
                {"email":"applicant@example.org","password":"applicant-pass","role":"OFFICE_APPLICANT"}
                """, token);
        assertThat(signup.statusCode()).isEqualTo(201);
        assertThat(post("auth/login", "application/x-www-form-urlencoded",
                "email=applicant@example.org&password=applicant-pass", token).statusCode()).isEqualTo(204);
        token = get("auth/csrf").body();
        String application = """
                {"officeName":"원주인력","businessNumber":"1234567890","contact":"010-1234-5678"}
                """;
        for (String invalidContact : List.of("-------", "   1   ", "123-456")) {
            String invalidApplication = application.replace("010-1234-5678", invalidContact);
            assertError(post("office-applications", "application/json", invalidApplication, token), 400, "INVALID_REQUEST");
        }
        assertThat(post("office-applications", "application/json", application, token).statusCode()).isEqualTo(201);
        assertError(post("office-applications", "application/json", application, token), 409, "APPLICATION_CONFLICT");
        UUID applicant = UUID.fromString(jsonBody(get("auth/me"), 200).path("memberId").asString());
        assertError(get("admin/office-applications"), 403, "ACCESS_DENIED");
        assertError(post("admin/office-applications/" + applicant + "/review", "application/json",
                "{\"decision\":\"APPROVED\"}", token), 403, "ACCESS_DENIED");
        assertThat(jsonBody(get("office-applications/me"), 200).path("status").asString()).isEqualTo("PENDING");
    }

    @ParameterizedTest
    @ValueSource(strings = {"APPROVED", "REJECTED"})
    void reviewChangesStatusAndOnlyApprovalCreatesOffice(String decision) throws Exception {
        UUID applicant = UUID.randomUUID();
        UUID admin = UUID.randomUUID();
        String email = admin + "@example.org";
        jdbc.sql("insert into members (id, role) values (?, 'OFFICE_APPLICANT')").param(applicant).update();
        jdbc.sql("insert into members (id, email, password_hash, role) values (?, ?, ?, 'ADMIN')")
                .params(admin, email, encoder.encode("review-pass")).update();
        jdbc.sql("insert into office_applications (member_id, office_name, business_number, contact, status) values (?, '원주인력', '1234567890', '01012345678', 'PENDING')")
                .param(applicant).update();
        assertThat(post("auth/login", "application/x-www-form-urlencoded",
                "email=" + email + "&password=review-pass", get("auth/csrf").body()).statusCode()).isEqualTo(204);
        JsonNode pending = jsonBody(get("admin/office-applications"), 200);
        assertThat(pending).anySatisfy(application ->
                assertThat(application.path("memberId").asString()).isEqualTo(applicant.toString()));
        String review = "admin/office-applications/" + applicant + "/review";
        String token = get("auth/csrf").body();
        String body = "{\"decision\":\"" + decision + "\"}";
        assertThat(post(review, "application/json", body, token).statusCode()).isEqualTo(204);
        assertError(post(review, "application/json", body, token), 409, "APPLICATION_CONFLICT");
        boolean approved = decision.equals("APPROVED");
        assertThat(jdbc.sql("select role from members where id = ?").param(applicant).query(String.class).single())
                .isEqualTo(approved ? "OFFICE" : "OFFICE_APPLICANT");
        assertThat(jdbc.sql("select count(*) from offices where member_id = ?").param(applicant).query(Integer.class).single())
                .isEqualTo(approved ? 1 : 0);
        assertThat(jdbc.sql("select status from office_applications where member_id = ?").param(applicant).query(String.class).single())
                .isEqualTo(decision);
    }
}
