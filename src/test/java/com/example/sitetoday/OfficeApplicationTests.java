package com.example.sitetoday;

import java.util.UUID;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:officeapplications")
class OfficeApplicationTests extends HttpTestSupport {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.simple.JdbcClient jdbc;
    @org.springframework.beans.factory.annotation.Autowired org.springframework.security.crypto.password.PasswordEncoder encoder;

    @Test
    void applicantCanSubmitButCannotApprove() throws Exception {
        String token = get("auth/csrf").body();
        HttpResponse<String> signup = post("members", "application/json",
                """
                {"email":"applicant@example.org","password":"applicant-pass","role":"OFFICE_APPLICANT"}
                """, token);
        assertThat(signup.statusCode()).isEqualTo(201);
        post("auth/login", "application/x-www-form-urlencoded",
                "email=applicant@example.org&password=applicant-pass", token);
        token = get("auth/csrf").body();
        String application = """
                {"officeName":"원주인력","businessNumber":"1234567890","contact":"010-1234-5678"}
                """;
        assertThat(post("office-applications", "application/json", application, token).statusCode()).isEqualTo(201);
        assertError(post("office-applications", "application/json", application, token), 409, "APPLICATION_CONFLICT");
        assertThat(get("office-applications/me").body()).contains("PENDING");
        assertThat(get("admin/office-applications").statusCode()).isEqualTo(403);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"APPROVED", "REJECTED"})
    void reviewChangesStatusAndOnlyApprovalCreatesOffice(String decision) throws Exception {
        UUID applicant = UUID.randomUUID();
        UUID admin = UUID.randomUUID();
        String email = admin + "@example.org";
        jdbc.sql("insert into members (id, role) values (?, 'OFFICE_APPLICANT')").param(applicant).update();
        jdbc.sql("insert into members (id, email, password_hash, role) values (?, ?, ?, 'ADMIN')")
                .params(admin, email, encoder.encode("review-pass")).update();
        jdbc.sql("insert into office_applications values (?, '원주인력', '1234567890', '01012345678', 'PENDING')")
                .param(applicant).update();
        post("auth/login", "application/x-www-form-urlencoded", "email=" + email + "&password=review-pass", get("auth/csrf").body());
        assertThat(get("admin/office-applications").body()).contains(applicant.toString());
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
