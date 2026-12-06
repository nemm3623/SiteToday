package com.example.sitetoday.staffing.application.result;

import com.example.sitetoday.staffing.domain.LaborRequest;
import java.time.LocalDateTime;
import java.util.UUID;

public record ReceivedLaborRequestResult(UUID requestId, LocalDateTime startsAt, LocalDateTime endsAt,
                                         String workDescription, int workerCount, long dailyWage, String siteAddress) {
    public static ReceivedLaborRequestResult from(LaborRequest request) {
        return new ReceivedLaborRequestResult(request.id(), request.startsAt(), request.endsAt(),
                request.workDescription(), request.workerCount(), request.dailyWage(), request.siteAddress());
    }
}
