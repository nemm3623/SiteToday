package com.example.sitetoday.staffing.infrastructure;

import com.example.sitetoday.staffing.domain.LaborRequest;
import com.example.sitetoday.staffing.domain.repository.LaborRequestRepository;
import com.example.sitetoday.staffing.infrastructure.entity.LaborRequestEntity;
import lombok.RequiredArgsConstructor;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class LaborRequestRepositoryImpl implements LaborRequestRepository {
    private final LaborRequestJpaRepository requests;

    @Override
    public List<LaborRequest> findAllReceivedBy(UUID officeMemberId) {
        return requests.findAllReceivedBy(officeMemberId).stream().map(LaborRequestEntity::toDomain).toList();
    }

    @Override
    public Optional<LaborRequest> findReceivedBy(UUID requestId, UUID officeMemberId) {
        return requests.findReceivedBy(requestId, officeMemberId).map(LaborRequestEntity::toDomain);
    }

    @Override
    public UUID insert(LaborRequest request) {
        return requests.save(new LaborRequestEntity(request)).id();
    }
}
