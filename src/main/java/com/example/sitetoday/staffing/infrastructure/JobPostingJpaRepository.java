package com.example.sitetoday.staffing.infrastructure;

import com.example.sitetoday.staffing.infrastructure.entity.JobPostingEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface JobPostingJpaRepository extends JpaRepository<JobPostingEntity, UUID> {}
