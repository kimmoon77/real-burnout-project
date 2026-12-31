package com.realburn2.real2.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.realburn2.real2.dto.TrendResponse.Day;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

class TrendServiceTests {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 31);

    /** 오늘부터 daysAgo일 전을 시작으로 사흘을 같은 값으로 채운다. */
    private static List<Day> threeDays(int daysAgo, double sleep, double work, int stress) {
        var days = new ArrayList<Day>();
        for (int i = 0; i < 3; i++) {
            days.add(new Day(TODAY.minusDays(daysAgo - i), sleep, work, stress));
        }
        return days;
    }

    private static String review(List<Day> lastWeek, List<Day> thisWeek) {
        var days = new ArrayList<>(lastWeek);
        days.addAll(thisWeek);
        return TrendService.review(days, TODAY);
    }

    @Test
    void 기록이_사흘보다_적으면_평가하지_않는다() {
        assertThat(review(threeDays(12, 7, 8, 5), List.of())).contains("사흘 이상");
    }

    @Test
    void 잠이_짧고_스트레스가_높으면_잠을_권한다() {
        assertThat(review(List.of(), threeDays(6, 5, 11, 8))).contains("5.0시간", "8.0점", "잠부터");
    }

    @Test
    void 지난주와_스트레스를_비교한다() {
        assertThat(review(threeDays(9, 7, 8, 4), threeDays(6, 7, 8, 6))).contains("2.0점 올랐어요");
        assertThat(review(threeDays(9, 7, 8, 7), threeDays(6, 7, 8, 5))).contains("2.0점 내려갔어요");
    }

    @Test
    void 큰_변화가_없으면_안정됐다고_말한다() {
        assertThat(review(threeDays(9, 7, 8, 4), threeDays(6, 7, 8, 4))).contains("안정된 한 주");
    }
}
