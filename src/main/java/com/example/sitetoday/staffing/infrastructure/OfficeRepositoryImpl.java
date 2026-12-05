package com.example.sitetoday.staffing.infrastructure;

import com.example.sitetoday.staffing.domain.Office;
import com.example.sitetoday.staffing.domain.OfficeRepository;
import com.example.sitetoday.staffing.domain.OfficeApplication;
import com.example.sitetoday.staffing.domain.StaffingErrorCode;
import com.example.sitetoday.common.infrastructure.JpaInsert;
import lombok.RequiredArgsConstructor;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@RequiredArgsConstructor
@Repository
class OfficeRepositoryImpl implements OfficeRepository {
    private final OfficeJpaRepository offices;

    private final JpaInsert inserts;

    public void createApproved(OfficeApplication application) {
        inserts.insert(new OfficeEntity(application), StaffingErrorCode.APPLICATION_CONFLICT);
    }

    public List<Office> findAll() {
        return offices.findAllByOrderByNameAscIdAsc().stream().map(OfficeEntity::toDomain).toList();
    }

    public boolean exists(UUID id) {
        return offices.existsById(id);
    }
}
