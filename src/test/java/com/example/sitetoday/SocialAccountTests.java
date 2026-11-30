package com.example.sitetoday;

import com.example.sitetoday.account.application.SocialMemberResult;
import com.example.sitetoday.account.application.SocialAccountService;
import com.example.sitetoday.account.domain.Member.Role;
import com.example.sitetoday.account.domain.SocialIdentity;
import com.example.sitetoday.common.exception.BusinessException;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:socialaccounts")
class SocialAccountTests {
    @Autowired SocialAccountService accounts;

    @Test
    void createsIndependentMembersForDifferentProviders() {
        SocialIdentity first = new SocialIdentity("kakao", "123");
        SocialIdentity second = new SocialIdentity("test-provider", "123");
        SocialMemberResult owner = accounts.signup(first, Role.WORKER);
        assertThat(accounts.find(second)).isEmpty();
        SocialMemberResult other = accounts.signup(second, Role.WORKER);
        assertThat(other.id()).isNotEqualTo(owner.id());
        assertThat(accounts.find(second)).contains(other);
        assertThatThrownBy(() -> accounts.signup(first, Role.WORKER)).isInstanceOf(BusinessException.class);
        assertThat(accounts.find(first)).contains(owner);
    }

    @Test
    void repeatedSchemaInitializationPreservesLegacyKakaoMember(@Autowired JdbcClient jdbc, @Autowired DataSource source) {
        UUID id = UUID.randomUUID();
        jdbc.sql("insert into members (id, role) values (?, 'WORKER')").param(id).update();
        jdbc.sql("insert into kakao_accounts (kakao_id, member_id) values (987654321, ?)").param(id).update();
        ResourceDatabasePopulator schema = new ResourceDatabasePopulator(new ClassPathResource("schema.sql"));
        schema.execute(source);
        schema.execute(source);
        assertThat(accounts.find(new SocialIdentity("kakao", "987654321"))).hasValueSatisfying(member ->
                assertThat(member.id()).isEqualTo(id));
    }
}
