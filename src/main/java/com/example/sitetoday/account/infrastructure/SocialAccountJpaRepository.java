package com.example.sitetoday.account.infrastructure;

import com.example.sitetoday.account.infrastructure.entity.MemberEntity;
import com.example.sitetoday.account.infrastructure.entity.SocialAccountEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface SocialAccountJpaRepository extends JpaRepository<SocialAccountEntity, Long> {
    @Query("""
            select account.member from SocialAccountEntity account
            where account.provider = :provider and account.subject = :subject
            """)
    Optional<MemberEntity> findMember(String provider, String subject);
}
