package com.realburn2.real2.service;

import com.realburn2.real2.dto.TrendResponse;
import com.realburn2.real2.dto.TrendResponse.Day;
import com.realburn2.real2.entity.DailyLog;
import com.realburn2.real2.repository.DailyLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.List;
import java.util.TreeMap;
import java.util.function.ToDoubleFunction;

/** 꾸준히 쓴 기록에서 흐름을 읽는다. 숫자 비교라서 AI를 부르지 않고 직접 계산한다. */
@Service
@RequiredArgsConstructor
public class TrendService {

    private static final int WEEK = 7;
    private static final int MIN_DAYS = 3;

    private final DailyLogRepository dailyLogRepository;

    public TrendResponse getTrend(String username) {
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(2 * WEEK - 1);

        // 하루에 여러 번 적었으면 마지막 기록을 그날의 값으로 본다.
        var byDate = new TreeMap<LocalDate, Day>();
        for (DailyLog log : dailyLogRepository.findByMemberUsernameAndCreatedAtGreaterThanEqualOrderById(
                username, from.atStartOfDay())) {
            LocalDate date = log.getCreatedAt().toLocalDate();
            byDate.put(date, new Day(date, log.getSleepHours(), log.getWorkHours(), log.getStressScore()));
        }
        List<Day> days = List.copyOf(byDate.values());
        return new TrendResponse(review(days, today), days);
    }

    /** 최근 7일을 그 앞 7일과 비교해 한 줄로 말한다. */
    static String review(List<Day> days, LocalDate today) {
        LocalDate weekStart = today.minusDays(WEEK - 1);
        List<Day> thisWeek = days.stream().filter(d -> !d.date().isBefore(weekStart)).toList();
        List<Day> lastWeek = days.stream().filter(d -> d.date().isBefore(weekStart)).toList();

        if (thisWeek.size() < MIN_DAYS) {
            return "일주일에 사흘 이상 적으면 흐름을 한 줄로 알려 드려요.";
        }
        double sleep = average(thisWeek, Day::sleepHours);
        double work = average(thisWeek, Day::workHours);
        double stress = average(thisWeek, Day::stressScore);

        if (sleep < 6 && stress >= 7) {
            return "잠이 평균 %.1f시간으로 짧고 스트레스는 %.1f점으로 높아요. 이번 주는 잠부터 챙겨 보세요."
                    .formatted(sleep, stress);
        }
        if (lastWeek.size() >= MIN_DAYS) {
            double change = stress - average(lastWeek, Day::stressScore);
            if (change >= 1) {
                return "지난주보다 스트레스가 %.1f점 올랐어요. 하루쯤은 일찍 마쳐 보세요.".formatted(change);
            }
            if (change <= -1) {
                return "지난주보다 스트레스가 %.1f점 내려갔어요. 지금 흐름이 좋아요.".formatted(-change);
            }
        }
        if (sleep < 6) {
            return "잠이 평균 %.1f시간이에요. 30분만 일찍 누워 보세요.".formatted(sleep);
        }
        if (work > 10) {
            return "일과 공부가 하루 평균 %.1f시간이에요. 쉬는 시간도 일정에 넣어 보세요.".formatted(work);
        }
        if (stress >= 7) {
            return "스트레스가 평균 %.1f점으로 높아요. 오늘은 좋아하는 일을 하나 해 보세요.".formatted(stress);
        }
        return "잠은 평균 %.1f시간, 스트레스는 %.1f점으로 안정된 한 주예요.".formatted(sleep, stress);
    }

    private static double average(List<Day> days, ToDoubleFunction<Day> value) {
        return days.stream().mapToDouble(value).average().orElseThrow();
    }
}
