package com.example.sitetoday.staffing.infrastructure;

import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("integration")
@Tag("database")
@DisplayName("용역소 스키마 제약")
class OfficeSchemaTest {
    private final EmbeddedDatabase database = new EmbeddedDatabaseBuilder().setType(EmbeddedDatabaseType.H2).generateUniqueName(true)
            .addScript("schema.sql").build();
    private final JdbcClient jdbc = JdbcClient.create(database);

    @AfterEach
    void shutDownDatabase() {
        database.shutdown();
    }

    @DisplayName("같은 계정의 두 번째 용역소 생성을 거절한다")
    @Test
    void rejectsSecondOfficeForTheSameAccount() {
        UUID memberId = insertMember("OFFICE");
        insertOffice(memberId, "원주인력");

        assertThatThrownBy(() -> insertOffice(memberId, "가람인력"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @DisplayName("용역소 역할이 아닌 계정을 거절한다")
    @Test
    void rejectsOfficeWhenAccountHasDifferentRole() {
        UUID memberId = insertMember("EMPLOYER");

        assertThatThrownBy(() -> insertOffice(memberId, "원주인력"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private UUID insertMember(String role) {
        UUID memberId = UUID.randomUUID();
        jdbc.sql("insert into members (id, role) values (?, ?)").params(memberId, role).update();
        return memberId;
    }

    private void insertOffice(UUID memberId, String name) {
        jdbc.sql("insert into offices (id, member_id, name) values (?, ?, ?)")
                .params(UUID.randomUUID(), memberId, name).update();
    }
}
