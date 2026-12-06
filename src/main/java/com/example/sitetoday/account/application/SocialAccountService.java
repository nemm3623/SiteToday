package com.example.sitetoday.account.application;

import com.example.sitetoday.account.application.result.SocialMemberResult;
import com.example.sitetoday.account.domain.SocialIdentity;
import com.example.sitetoday.account.domain.Member.Role;
import com.example.sitetoday.common.exception.BusinessException;
import static com.example.sitetoday.account.domain.AccountErrorCode.*;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import com.example.sitetoday.account.domain.SocialAccountRepository;
import com.example.sitetoday.account.domain.Member;
import com.example.sitetoday.account.domain.MemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SocialAccountService {
    private final MemberRepository members;
    private final SocialAccountRepository accounts;

    public Optional<SocialMemberResult> find(SocialIdentity identity) {
        return accounts.findMember(identity).map(member -> new SocialMemberResult(member.id(), member.role()));
    }

    @Transactional
    public SocialMemberResult signup(SocialIdentity identity, Role role) {
        if (!role.permitsSignup()) throw new BusinessException(OFFICE_REGISTRATION_RESTRICTED);
        UUID id = UUID.randomUUID();
        members.save(new Member(id, null, null, role));
        accounts.link(identity, id);
        return new SocialMemberResult(id, role);
    }

}
