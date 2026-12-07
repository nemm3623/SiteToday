package com.example.sitetoday.staffing.infrastructure;

import com.example.sitetoday.staffing.infrastructure.entity.JobApplicationEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface JobApplicationJpaRepository extends JpaRepository<JobApplicationEntity, UUID> {}
