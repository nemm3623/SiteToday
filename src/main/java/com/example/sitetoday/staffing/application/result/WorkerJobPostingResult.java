package com.example.sitetoday.staffing.application.result;

import com.example.sitetoday.staffing.domain.WorkerJobPosting;
import java.time.LocalDateTime;
import java.util.UUID;

public record WorkerJobPostingResult(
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
    public static WorkerJobPostingResult from(WorkerJobPosting posting) {
        return new WorkerJobPostingResult(posting.postingId(), posting.officeName(),
                posting.startsAt(), posting.endsAt(), posting.workDescription(), posting.workerCount(),
                posting.dailyWage(), posting.siteAddress(), posting.assignmentDeadline(),
                posting.pickupAddress(), posting.pickupAt());
    }
}
