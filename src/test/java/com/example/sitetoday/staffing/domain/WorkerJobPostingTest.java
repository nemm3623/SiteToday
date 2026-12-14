package com.example.sitetoday.staffing.domain;

import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.staffing.domain.enums.ArrivalMethod;
import com.example.sitetoday.staffing.domain.enums.StaffingErrorCode;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

@Tag("unit")
@DisplayName("근로자 공고 지원 규칙")
class WorkerJobPostingTest {
    private static final LocalDateTime DEADLINE = LocalDateTime.of(2026, 12, 10, 6, 0);

    @Nested
    @DisplayName("배정 마감")
    class Deadline {
        @Test
        @DisplayName("마감 직전의 지원을 허용한다")
        void acceptsApplicationJustBeforeDeadline() {
            // given
            WorkerJobPosting posting = posting(false);

            // when / then
            assertThatCode(() -> posting.validateApplication(ArrivalMethod.DIRECT, DEADLINE.minusNanos(1)))
                    .doesNotThrowAnyException();
        }

        @ParameterizedTest(name = "[{index}] 마감 후 {0}ns")
        @ValueSource(longs = {0, 1})
        @DisplayName("마감 정각과 직후의 지원을 거절한다")
        void rejectsApplicationAtOrAfterDeadline(long offsetNanos) {
            // given
            WorkerJobPosting posting = posting(false);

            // when / then
            assertThatExceptionOfType(BusinessException.class)
                    .isThrownBy(() -> posting.validateApplication(ArrivalMethod.DIRECT, DEADLINE.plusNanos(offsetNanos)))
                    .extracting(BusinessException::errorCode)
                    .isEqualTo(StaffingErrorCode.JOB_POSTING_APPLICATION_CLOSED);
        }
    }

    @Nested
    @DisplayName("픽업 선택")
    class Pickup {
        @Test
        @DisplayName("픽업을 제공하는 공고의 픽업 지원을 허용한다")
        void acceptsPickupWhenOffered() {
            // given
            WorkerJobPosting posting = posting(true);

            // when / then
            assertThatCode(() -> posting.validateApplication(ArrivalMethod.PICKUP, DEADLINE.minusHours(1)))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("픽업을 제공하지 않는 공고의 픽업 지원을 거절한다")
        void rejectsPickupWhenUnavailable() {
            // given
            WorkerJobPosting posting = posting(false);

            // when / then
            assertThatExceptionOfType(BusinessException.class)
                    .isThrownBy(() -> posting.validateApplication(ArrivalMethod.PICKUP, DEADLINE.minusHours(1)))
                    .extracting(BusinessException::errorCode)
                    .isEqualTo(StaffingErrorCode.JOB_POSTING_PICKUP_UNAVAILABLE);
        }
    }

    private WorkerJobPosting posting(boolean pickup) {
        return new WorkerJobPosting(UUID.randomUUID(), "원주인력", DEADLINE.plusHours(2), DEADLINE.plusHours(10),
                "자재 정리", 3, 120000, "원주시 중앙로 1", DEADLINE,
                pickup ? "원주시 중앙로 2" : null, pickup ? DEADLINE.plusHours(1) : null);
    }
}
