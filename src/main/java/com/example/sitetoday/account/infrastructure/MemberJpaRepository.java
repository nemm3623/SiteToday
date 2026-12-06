package com.example.sitetoday.account.infrastructure;

import com.example.sitetoday.account.domain.Member;
import com.example.sitetoday.account.infrastructure.entity.MemberEntity;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface MemberJpaRepository extends JpaRepository<MemberEntity, UUID> {
    Optional<MemberEntity> findByEmail(String email);
    @Modifying
    @Query("update MemberEntity m set m.role = :approved where m.id = :id and m.role = :applicant")
    int changeRole(UUID id, Member.Role applicant,
                  Member.Role approved);

    boolean existsByEmail(String email);
}
