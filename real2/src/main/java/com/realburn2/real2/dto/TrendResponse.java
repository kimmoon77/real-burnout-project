package com.realburn2.real2.dto;

import java.time.LocalDate;
import java.util.List;

/** 최근 2주의 하루별 숫자와 한 줄 평가 */
public record TrendResponse(String review, List<Day> days) {

    public record Day(LocalDate date, double sleepHours, double workHours, int stressScore) {
    }
}
