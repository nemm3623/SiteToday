package com.example.sitetoday.staffing.domain;

import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.common.exception.CommonErrorCode;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LaborRequestTest {
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 1, 22, 0);

    @Test
    void acceptsTheSmallestPositiveDurationCountAndWage() {
        LaborRequest request = laborRequest(START.plusNanos(1), 1, 1);

        assertThat(request.endsAt()).isEqualTo(START.plusNanos(1));
        assertThat(request.workerCount()).isOne();
        assertThat(request.dailyWage()).isOne();
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void rejectsEndThatDoesNotFollowStart(long offsetNanos) {
        assertThatThrownBy(() -> laborRequest(START.plusNanos(offsetNanos), 1, 1))
                .isInstanceOfSatisfying(BusinessException.class, error ->
                        assertThat(error.errorCode()).isEqualTo(CommonErrorCode.INVALID_REQUEST));
    }

    @ParameterizedTest
    @CsvSource({"0,1", "-1,1", "1,0", "1,-1"})
    void rejectsNonPositiveCountOrWage(int count, long wage) {
        assertThatThrownBy(() -> laborRequest(START.plusHours(1), count, wage))
                .isInstanceOfSatisfying(BusinessException.class, error ->
                        assertThat(error.errorCode()).isEqualTo(CommonErrorCode.INVALID_REQUEST));
    }

    private LaborRequest laborRequest(LocalDateTime end, int count, long wage) {
        return new LaborRequest(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                START, end, "자재 정리", count, wage, "원주시 중앙로 1");
    }
}
