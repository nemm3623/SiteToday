package com.example.sitetoday.account.infrastructure;

import com.example.sitetoday.account.domain.AccountErrorCode;
import com.example.sitetoday.account.domain.Member;
import com.example.sitetoday.account.domain.SocialAccountRepository;
import com.example.sitetoday.account.domain.SocialIdentity;
import com.example.sitetoday.account.infrastructure.entity.MemberEntity;
import com.example.sitetoday.account.infrastructure.entity.SocialAccountEntity;
import com.example.sitetoday.common.exception.BusinessException;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class SocialAccountRepositoryImpl implements SocialAccountRepository {
    private final SocialAccountJpaRepository accounts;
    private final MemberJpaRepository members;

    @Override
    public Optional<Member> findMember(SocialIdentity identity) {
        return accounts.findMember(identity.provider(), identity.subject()).map(MemberEntity::toDomain);
    }

    @Override
    public void link(SocialIdentity identity, UUID memberId) {
        MemberEntity member = members.getReferenceById(memberId);
        try {
            accounts.saveAndFlush(new SocialAccountEntity(identity, member));
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && violation.getKind() == ConstraintViolationException.ConstraintKind.UNIQUE) {
                throw new BusinessException(AccountErrorCode.socialAccountConflict(identity.provider()), exception);
            }
            throw exception;
        }
    }
}
