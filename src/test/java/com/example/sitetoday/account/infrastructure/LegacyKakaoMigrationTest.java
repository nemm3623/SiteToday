package com.example.sitetoday.account.infrastructure;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
@Tag("database")
@DisplayName("카카오 계정 마이그레이션")
class LegacyKakaoMigrationTest {
    @DisplayName("스키마를 반복 실행해도 기존 회원을 유지한다")
    @Test
    void repeatedSchemaInitializationPreservesLegacyKakaoMember() {
        EmbeddedDatabase database = new EmbeddedDatabaseBuilder().setType(EmbeddedDatabaseType.H2).generateUniqueName(true)
                .addScript("schema.sql").build();
        try {
            JdbcClient jdbc = JdbcClient.create(database);
            UUID memberId = UUID.randomUUID();
            jdbc.sql("insert into members (id, role) values (?, 'WORKER')").param(memberId).update();
            jdbc.sql("insert into kakao_accounts (kakao_id, member_id) values (987654321, ?)")
                    .param(memberId).update();

            ResourceDatabasePopulator schema = new ResourceDatabasePopulator(new ClassPathResource("schema.sql"));
            schema.execute(database);
            schema.execute(database);

            assertThat(jdbc.sql("""
                    select member_id from social_accounts where provider = 'kakao' and subject = '987654321'
                    """).query(UUID.class).list()).containsExactly(memberId);
            assertThat(jdbc.sql("select member_id from kakao_accounts where kakao_id = 987654321")
                    .query(UUID.class).single()).isEqualTo(memberId);
        } finally {
            database.shutdown();
        }
    }
}
