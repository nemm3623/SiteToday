package com.example.sitetoday.staffing.presentation;

import com.example.sitetoday.staffing.application.OfficeStaffingService;
import com.example.sitetoday.staffing.application.PublishJobPostingCommand;
import com.example.sitetoday.staffing.presentation.dto.PublishJobPostingRequest;
import com.example.sitetoday.staffing.presentation.dto.PublishJobPostingResponse;
import com.example.sitetoday.staffing.presentation.dto.ReceivedLaborRequestResponse;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/office/labor-requests")
class OfficeStaffingController {
    private final OfficeStaffingService service;

    @GetMapping
    List<ReceivedLaborRequestResponse> list(Principal user) {
        return service.list(UUID.fromString(user.getName())).stream().map(ReceivedLaborRequestResponse::from).toList();
    }

    @GetMapping("/{requestId}")
    ReceivedLaborRequestResponse detail(@PathVariable UUID requestId, Principal user) {
        return ReceivedLaborRequestResponse.from(service.detail(UUID.fromString(user.getName()), requestId));
    }

    @PostMapping("/{requestId}/postings")
    @ResponseStatus(HttpStatus.CREATED)
    PublishJobPostingResponse publish(@PathVariable UUID requestId, @Valid @RequestBody PublishJobPostingRequest body,
                                      Principal user) {
        PublishJobPostingCommand command = new PublishJobPostingCommand(UUID.fromString(user.getName()), requestId,
                body.assignmentDeadline(), body.pickupAddress(), body.pickupAt());
        return new PublishJobPostingResponse(service.publish(command).postingId());
    }
}
