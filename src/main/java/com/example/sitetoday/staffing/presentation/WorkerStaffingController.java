package com.example.sitetoday.staffing.presentation;

import com.example.sitetoday.staffing.application.WorkerStaffingService;
import com.example.sitetoday.staffing.presentation.dto.ApplyToJobPostingRequest;
import com.example.sitetoday.staffing.presentation.dto.ApplyToJobPostingResponse;
import com.example.sitetoday.staffing.presentation.dto.WorkerJobPostingResponse;
import jakarta.validation.Valid;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/worker/job-postings")
class WorkerStaffingController {
    private final WorkerStaffingService service;

    @GetMapping
    List<WorkerJobPostingResponse> list(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.list(date).stream().map(WorkerJobPostingResponse::from).toList();
    }

    @GetMapping("/{postingId}")
    WorkerJobPostingResponse detail(@PathVariable UUID postingId) {
        return WorkerJobPostingResponse.from(service.detail(postingId));
    }

    @PostMapping("/{postingId}/applications")
    @ResponseStatus(HttpStatus.CREATED)
    ApplyToJobPostingResponse apply(@PathVariable UUID postingId, @Valid @RequestBody ApplyToJobPostingRequest body,
                                    Principal user) {
        return new ApplyToJobPostingResponse(
                service.apply(body.toCommand(postingId, UUID.fromString(user.getName()))).applicationId());
    }
}
