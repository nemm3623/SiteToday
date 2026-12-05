package com.example.sitetoday.account.domain;

import java.util.UUID;
import java.util.Optional;

public interface MemberRepository {
    boolean approveOfficeApplicant(UUID memberId);
    void save(Member member);
    Optional<Member> findByEmail(String email);
}
