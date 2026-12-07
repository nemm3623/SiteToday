package com.example.sitetoday.staffing.presentation.dto;

import com.example.sitetoday.staffing.application.result.ReceivedLaborRequestResult;
import java.time.LocalDateTime;
import java.util.UUID;

public record ReceivedLaborRequestResponse(UUID requestId, LocalDateTime startsAt, LocalDateTime endsAt,
                                           String workDescription, int workerCount, long dailyWage, String siteAddress) {
    public static ReceivedLaborRequestResponse from(ReceivedLaborRequestResult result) {
        return new ReceivedLaborRequestResponse(result.requestId(), result.startsAt(), result.endsAt(),
                result.workDescription(), result.workerCount(), result.dailyWage(), result.siteAddress());
    }
}
