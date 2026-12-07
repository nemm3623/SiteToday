package com.example.sitetoday.staffing.infrastructure;

import com.example.sitetoday.staffing.infrastructure.entity.JobPostingEntity;
import com.example.sitetoday.staffing.domain.WorkerJobPosting;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface JobPostingJpaRepository extends JpaRepository<JobPostingEntity, UUID> {
    String WORKER_POSTING_QUERY = """
            select new com.example.sitetoday.staffing.domain.WorkerJobPosting(
                p.id, o.name, r.startsAt, r.endsAt, r.workDescription, r.workerCount, r.dailyWage,
                r.siteAddress, p.assignmentDeadline, p.pickupAddress, p.pickupAt)
            from JobPostingEntity p
            join LaborRequestEntity r on r.id = p.laborRequestId
            join OfficeEntity o on o.id = r.officeId
            """;

    @Query(WORKER_POSTING_QUERY + """
            where r.startsAt >= :from and r.startsAt < :until
            order by r.startsAt, p.id
            """)
    List<WorkerJobPosting> findWorkerPostings(@Param("from") LocalDateTime from, @Param("until") LocalDateTime until);

    @Query(WORKER_POSTING_QUERY + "where p.id = :postingId")
    Optional<WorkerJobPosting> findWorkerPosting(@Param("postingId") UUID postingId);
}
