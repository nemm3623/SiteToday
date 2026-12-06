package com.example.sitetoday.account.infrastructure.entity;

import com.example.sitetoday.account.domain.SocialIdentity;
import jakarta.persistence.*;

@Entity
@Table(name = "social_accounts")
public class SocialAccountEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String provider;
    private String subject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private MemberEntity member;

    protected SocialAccountEntity() {}

    public SocialAccountEntity(SocialIdentity identity, MemberEntity member) {
        provider = identity.provider();
        subject = identity.subject();
        this.member = member;
    }
}
