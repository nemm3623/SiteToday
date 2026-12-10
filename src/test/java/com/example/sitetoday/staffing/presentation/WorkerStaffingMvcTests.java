package com.example.sitetoday.staffing.presentation;

import com.example.sitetoday.staffing.application.WorkerStaffingService;
import com.example.sitetoday.staffing.application.command.ApplyToJobPostingCommand;
import com.example.sitetoday.staffing.application.result.ApplyToJobPostingResult;
import com.example.sitetoday.staffing.application.result.WorkerJobPostingResult;
import com.example.sitetoday.staffing.domain.enums.ArrivalMethod;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("integration")
@Tag("mvc")
@DisplayName("근로자 공고 MVC 계약")
class WorkerStaffingMvcTests {
    private static final String COLLECTION = "/api/worker/job-postings";
    private final WorkerStaffingService service = mock(WorkerStaffingService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new WorkerStaffingController(service)).build();

    @Test
    @DisplayName("날짜를 바인딩하고 공고 목록을 JSON으로 반환한다")
    void bindsDateAndSerializesPostingList() throws Exception {
        // given
        LocalDate date = LocalDate.of(2026, 12, 10);
        LocalDateTime start = date.atTime(8, 30);
        UUID postingId = UUID.randomUUID();
        given(service.list(date)).willReturn(List.of(new WorkerJobPostingResult(
                postingId, "원주인력", start, start.plusHours(8), "자재 정리", 3, 120000,
                "원주시 중앙로 1", start.minusHours(2), "원주시 중앙로 2", start.minusHours(1))));

        // when
        ResultActions response = mvc.perform(get(COLLECTION).param("date", date.toString()));

        // then
        response.andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].postingId").value(postingId.toString()))
                .andExpect(jsonPath("$[0].officeName").value("원주인력"))
                .andExpect(jsonPath("$[0].workDescription").value("자재 정리"))
                .andExpect(jsonPath("$[0].workerCount").value(3))
                .andExpect(jsonPath("$[0].dailyWage").value(120000))
                .andExpect(jsonPath("$[0].siteAddress").value("원주시 중앙로 1"))
                .andExpect(jsonPath("$[0].pickupAddress").value("원주시 중앙로 2"));
    }

    @Test
    @DisplayName("지원 경로와 인증 회원 및 도착 방식을 바인딩해 생성 ID를 반환한다")
    void bindsApplicationAndReturnsCreatedId() throws Exception {
        // given
        UUID posting = UUID.randomUUID();
        UUID worker = UUID.randomUUID();
        UUID application = UUID.randomUUID();
        given(service.apply(new ApplyToJobPostingCommand(posting, worker, ArrivalMethod.PICKUP)))
                .willReturn(new ApplyToJobPostingResult(application));

        // when
        ResultActions response = mvc.perform(post(COLLECTION + "/{posting}/applications", posting)
                        .principal(worker::toString).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"arrivalMethod":"PICKUP"}
                                """));

        // then
        response.andExpect(status().isCreated())
                .andExpect(jsonPath("$.applicationId").value(application.toString()));
    }

    @ParameterizedTest(name = "[{index}] 지원 본문 {0}")
    @ValueSource(strings = {"{}", "{\"arrivalMethod\":\"BUS\"}"})
    @DisplayName("도착 방식 누락과 잘못된 도착 방식을 거절한다")
    void rejectsInvalidArrivalMethod(String body) throws Exception {
        // given
        UUID worker = UUID.randomUUID();
        UUID posting = UUID.randomUUID();

        // when
        ResultActions response = mvc.perform(post(COLLECTION + "/{posting}/applications", posting)
                        .principal(worker::toString).contentType(MediaType.APPLICATION_JSON).content(body));

        // then
        response.andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
