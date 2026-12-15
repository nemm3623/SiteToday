package com.example.sitetoday.staffing.application;

import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.staffing.domain.enums.StaffingErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "spring.datasource.url=jdbc:tc:postgresql:17-alpine:///office_review_service")
@Tag("integration")
@Tag("database")
@DisplayName("용역소 심사 트랜잭션")
class OfficeApplicationServiceIntegrationTest {
    @Autowired private OfficeApplicationService service;
    @Autowired private JdbcClient jdbc;

    @AfterEach
    void clearFixtures() {
        jdbc.sql("delete from offices").update();
        jdbc.sql("delete from office_applications").update();
        jdbc.sql("delete from members").update();
    }

    @DisplayName("용역소 저장 실패 시 상태와 역할을 롤백한다")
    @Test
    void rollsBackStatusAndRoleWhenCreatingTheOfficeFails() {
        UUID applicant = UUID.randomUUID();
        UUID officeMember = UUID.randomUUID();
        String businessNumber = "1234567890";
        jdbc.sql("insert into members (id, role) values (?, 'OFFICE_APPLICANT')").param(applicant).update();
        jdbc.sql("insert into members (id, role) values (?, 'OFFICE')").param(officeMember).update();
        jdbc.sql("insert into offices (id, member_id, name, business_number) values (?, ?, ?, ?)")
                .params(UUID.randomUUID(), officeMember, "기존 용역소", businessNumber).update();
        service.submit(applicant, "신청 용역소", businessNumber, "01012345678");

        assertThatThrownBy(() -> service.review(applicant, OfficeApplicationService.Decision.APPROVED))
                .isInstanceOfSatisfying(BusinessException.class, error ->
                        assertThat(error.errorCode()).isEqualTo(StaffingErrorCode.APPLICATION_CONFLICT));

        assertThat(jdbc.sql("select status from office_applications where member_id = ?")
                .param(applicant).query(String.class).single()).isEqualTo("PENDING");
        assertThat(jdbc.sql("select role from members where id = ?")
                .param(applicant).query(String.class).single()).isEqualTo("OFFICE_APPLICANT");
        assertThat(jdbc.sql("select member_id from offices where business_number = ?")
                .param(businessNumber).query(UUID.class).single()).isEqualTo(officeMember);
        assertThat(jdbc.sql("select count(*) from offices where member_id = ?")
                .param(applicant).query(Integer.class).single()).isZero();
    }
}
