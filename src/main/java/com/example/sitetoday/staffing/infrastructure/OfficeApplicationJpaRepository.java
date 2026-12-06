package com.example.sitetoday.staffing.infrastructure;

import com.example.sitetoday.staffing.infrastructure.entity.OfficeApplicationEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;

interface OfficeApplicationJpaRepository extends JpaRepository<OfficeApplicationEntity, UUID> {
    List<OfficeApplicationEntity> findByStatusOrderByOfficeNameAscMemberIdAsc(String status);

    @Modifying
    @Query("update OfficeApplicationEntity a set a.status = :decision where a.memberId = :memberId and a.status = 'PENDING'")
    int reviewPending(UUID memberId, String decision);
}
