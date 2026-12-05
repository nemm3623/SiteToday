package com.example.sitetoday.staffing.presentation;

import com.example.sitetoday.staffing.application.OfficeApplicationService;
import com.example.sitetoday.staffing.domain.OfficeApplication;
import com.example.sitetoday.staffing.presentation.dto.SubmitOfficeApplicationRequest;
import com.example.sitetoday.staffing.presentation.dto.ReviewOfficeApplicationRequest;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
class OfficeApplicationController {
    private final OfficeApplicationService service;

    @PostMapping("/office-applications")
    @ResponseStatus(HttpStatus.CREATED)
    void submit(Principal principal, @Valid @RequestBody SubmitOfficeApplicationRequest request) {
        service.submit(UUID.fromString(principal.getName()), request.officeName(), request.businessNumber(), request.contact());
    }

    @GetMapping("/office-applications/me")
    OfficeApplication mine(Principal principal) {
        return service.lookup(UUID.fromString(principal.getName()));
    }

    @GetMapping("/admin/office-applications")
    List<OfficeApplication> pending() {
        return service.pending();
    }

    @PostMapping("/admin/office-applications/{memberId}/review")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void review(@PathVariable UUID memberId, @Valid @RequestBody ReviewOfficeApplicationRequest review) {
        service.review(memberId, review.decision());
    }
}
