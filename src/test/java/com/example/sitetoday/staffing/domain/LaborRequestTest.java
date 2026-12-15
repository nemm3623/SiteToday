package com.example.sitetoday.staffing.domain;

import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.common.exception.CommonErrorCode;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("unit")
@DisplayName("인력 요청 도메인")
class LaborRequestTest {
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 1, 22, 0);

    @DisplayName("양의 최소 근무 시간과 인원 및 일당을 허용한다")
    @Test
    void acceptsTheSmallestPositiveDurationCountAndWage() {
        LaborRequest request = laborRequest(START.plusNanos(1_000), 1, 1);

        assertThat(request.endsAt()).isEqualTo(START.plusNanos(1_000));
        assertThat(request.workerCount()).isOne();
        assertThat(request.dailyWage()).isOne();
    }

    @DisplayName("시작과 종료의 마이크로초 미만을 버린다")
    @Test
    void truncatesBothTimesBeforeStorage() {
        // given
        LocalDateTime start = START.plusNanos(999);
        LocalDateTime end = START.plusNanos(1_999);

        // when
        LaborRequest request = new LaborRequest(null, UUID.randomUUID(), UUID.randomUUID(),
                start, end, "자재 정리", 1, 1, "원주시 중앙로 1");

        // then
        assertThat(request.startsAt()).isEqualTo(START);
        assertThat(request.endsAt()).isEqualTo(START.plusNanos(1_000));
    }

    @DisplayName("시작 이후에 종료되지 않는 요청을 거절한다")
    @ParameterizedTest(name = "[{index}] {arguments}")
    @ValueSource(longs = {0, -1, 999})
    void rejectsEndThatDoesNotFollowStart(long offsetNanos) {
        assertThatThrownBy(() -> laborRequest(START.plusNanos(offsetNanos), 1, 1))
                .isInstanceOfSatisfying(BusinessException.class, error ->
                        assertThat(error.errorCode()).isEqualTo(CommonErrorCode.INVALID_REQUEST));
    }

    @DisplayName("양수가 아닌 인원 또는 일당을 거절한다")
    @ParameterizedTest(name = "[{index}] {arguments}")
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
