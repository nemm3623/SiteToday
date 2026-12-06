package com.example.sitetoday.staffing.infrastructure;

import com.example.sitetoday.staffing.domain.LaborRequest;
import com.example.sitetoday.staffing.domain.LaborRequestRepository;
import com.example.sitetoday.staffing.infrastructure.entity.LaborRequestEntity;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class LaborRequestRepositoryImpl implements LaborRequestRepository {
    private final EntityManager entities;

    LaborRequestRepositoryImpl(EntityManager entities) {
        this.entities = entities;
    }

    private static final String RECEIVED = """
            select request from LaborRequestEntity request
            where request.officeId in (select office.id from OfficeEntity office where office.memberId = :memberId)
            """;

    public List<LaborRequest> findAllReceivedBy(UUID officeMemberId) {
        return entities.createQuery(RECEIVED + " order by request.startsAt, request.id", LaborRequestEntity.class)
                .setParameter("memberId", officeMemberId)
                .getResultList().stream().map(LaborRequestEntity::toDomain).toList();
    }

    public Optional<LaborRequest> findReceivedBy(UUID requestId, UUID officeMemberId) {
        return entities.createQuery(RECEIVED + " and request.id = :requestId", LaborRequestEntity.class)
                .setParameter("memberId", officeMemberId)
                .setParameter("requestId", requestId)
                .getResultStream().findFirst().map(LaborRequestEntity::toDomain);
    }

    public void save(LaborRequest request) {
        entities.persist(new LaborRequestEntity(request));
    }
}
