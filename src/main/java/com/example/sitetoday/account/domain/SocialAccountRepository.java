package com.example.sitetoday.account.domain;

import java.util.Optional;
import java.util.UUID;

public interface SocialAccountRepository {
    Optional<Member> findMember(SocialIdentity identity);
    void link(SocialIdentity identity, UUID memberId);
}
