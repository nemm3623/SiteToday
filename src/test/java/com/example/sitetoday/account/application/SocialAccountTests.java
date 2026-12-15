package com.example.sitetoday.account.application;

import com.example.sitetoday.account.domain.Member.Role;
import com.example.sitetoday.account.domain.SocialIdentity;
import com.example.sitetoday.common.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static com.example.sitetoday.account.domain.AccountErrorCode.KAKAO_ACCOUNT_CONFLICT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "spring.datasource.url=jdbc:tc:postgresql:17-alpine:///socialaccounts")
@Tag("integration")
@Tag("database")
@DisplayName("소셜 계정 생성")
class SocialAccountTests {
    @Autowired SocialAccountService accounts;

    @DisplayName("제공자가 다르면 별도 회원을 생성한다")
    @Test
    void createsIndependentMembersForDifferentProviders() {
        SocialIdentity first = new SocialIdentity("kakao", "123");
        SocialIdentity second = new SocialIdentity("test-provider", "123");
        SocialMemberResult owner = accounts.signup(first, Role.WORKER);
        assertThat(accounts.find(second)).isEmpty();
        SocialMemberResult other = accounts.signup(second, Role.WORKER);
        assertThat(other.id()).isNotEqualTo(owner.id());
        assertThat(accounts.find(second)).contains(other);
        assertThatThrownBy(() -> accounts.signup(first, Role.WORKER)).isInstanceOfSatisfying(BusinessException.class, error ->
                assertThat(error.errorCode()).isEqualTo(KAKAO_ACCOUNT_CONFLICT));
        assertThat(accounts.find(first)).contains(owner);
    }

}
