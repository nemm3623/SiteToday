package com.example.sitetoday.staffing.infrastructure;

import com.example.sitetoday.staffing.infrastructure.entity.LaborRequestEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface LaborRequestJpaRepository extends JpaRepository<LaborRequestEntity, UUID> {
    @Query("""
            select request
            from LaborRequestEntity request
            where request.officeId in (
                select office.id from OfficeEntity office where office.memberId = :officeMemberId
            )
            order by request.startsAt, request.id
            """)
    List<LaborRequestEntity> findAllReceivedBy(@Param("officeMemberId") UUID officeMemberId);

    @Query("""
            select request
            from LaborRequestEntity request
            where request.id = :requestId
              and request.officeId in (
                  select office.id from OfficeEntity office where office.memberId = :officeMemberId
              )
            """)
    Optional<LaborRequestEntity> findReceivedBy(@Param("requestId") UUID requestId,
                                                @Param("officeMemberId") UUID officeMemberId);
}
