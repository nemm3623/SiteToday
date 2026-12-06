package com.example.sitetoday.account.infrastructure;

import com.example.sitetoday.account.infrastructure.entity.MemberEntity;
import java.util.UUID;
import com.example.sitetoday.account.domain.AccountErrorCode;
import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.account.domain.Member;
import com.example.sitetoday.account.domain.MemberRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@RequiredArgsConstructor
@Repository
class MemberRepositoryImpl implements MemberRepository {
    private final MemberJpaRepository repository;

    @Override
    public boolean approveOfficeApplicant(UUID memberId) {
        return repository.changeRole(memberId, Member.Role.OFFICE_APPLICANT, Member.Role.OFFICE) == 1;
    }

    @Override
    public void save(Member member) {
        try {
            repository.saveAndFlush(new MemberEntity(member));
        } catch (DataIntegrityViolationException exception) {
            if (member.email() != null && repository.existsByEmail(member.email())) {
                throw new BusinessException(AccountErrorCode.EMAIL_ALREADY_REGISTERED, exception);
            }
            throw exception;
        }
    }

    @Override
    public Optional<Member> findByEmail(String email) {
        return repository.findByEmail(email).map(MemberEntity::toDomain);
    }
}
