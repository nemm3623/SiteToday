package com.example.sitetoday.account.infrastructure;

import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
@Tag("database")
@DisplayName("카카오 계정 마이그레이션")
class LegacyKakaoMigrationTest {
    @DisplayName("스키마를 반복 실행해도 기존 회원을 유지한다")
    @Test
    void repeatedSchemaInitializationPreservesLegacyKakaoMember() {
        try (var postgres = new PostgreSQLContainer("postgres:17-alpine")) {
            // given
            postgres.start();
            var database = new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
            Flyway.configure().dataSource(database).target("1").load().migrate();
            JdbcClient jdbc = JdbcClient.create(database);
            UUID memberId = UUID.randomUUID();
            jdbc.sql("insert into members (id, role) values (?, 'WORKER')").param(memberId).update();
            jdbc.sql("insert into kakao_accounts (kakao_id, member_id) values (987654321, ?)")
                    .param(memberId).update();

            // when
            Flyway migrations = Flyway.configure().dataSource(database).load();
            assertThat(migrations.migrate().migrationsExecuted).isEqualTo(1);
            assertThat(migrations.migrate().migrationsExecuted).isZero();

            // then
            assertThat(jdbc.sql("""
                    select member_id from social_accounts where provider = 'kakao' and subject = '987654321'
                    """).query(UUID.class).list()).containsExactly(memberId);
            assertThat(jdbc.sql("select member_id from kakao_accounts where kakao_id = 987654321")
                    .query(UUID.class).single()).isEqualTo(memberId);
        }
    }
}
