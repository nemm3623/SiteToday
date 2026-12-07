package com.example.sitetoday.staffing.presentation.dto;

import com.example.sitetoday.staffing.application.result.WorkerJobPostingResult;
import java.time.LocalDateTime;
import java.util.UUID;

public record WorkerJobPostingResponse(
        UUID postingId,
        String officeName,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        String workDescription,
        int workerCount,
        long dailyWage,
        String siteAddress,
        LocalDateTime assignmentDeadline,
        String pickupAddress,
        LocalDateTime pickupAt
) {
    public static WorkerJobPostingResponse from(WorkerJobPostingResult posting) {
        return new WorkerJobPostingResponse(posting.postingId(), posting.officeName(),
                posting.startsAt(), posting.endsAt(), posting.workDescription(), posting.workerCount(),
                posting.dailyWage(), posting.siteAddress(), posting.assignmentDeadline(),
                posting.pickupAddress(), posting.pickupAt());
    }
}
