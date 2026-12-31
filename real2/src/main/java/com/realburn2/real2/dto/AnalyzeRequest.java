package com.realburn2.real2.dto;

import jakarta.validation.constraints.*;

/** 화면에서 받는 하루 기록 */
public record AnalyzeRequest(
        @NotNull(message = "수면 시간을 입력해 주세요.")
        @DecimalMin(value = "0", message = "수면 시간은 0~24시간으로 입력해 주세요.")
        @DecimalMax(value = "24", message = "수면 시간은 0~24시간으로 입력해 주세요.")
        Double sleepHours,

        @NotNull(message = "업무 시간을 입력해 주세요.")
        @DecimalMin(value = "0", message = "업무 시간은 0~24시간으로 입력해 주세요.")
        @DecimalMax(value = "24", message = "업무 시간은 0~24시간으로 입력해 주세요.")
        Double workHours,

        @NotNull(message = "스트레스 점수를 입력해 주세요.")
        @Min(value = 1, message = "스트레스 점수는 1~10으로 입력해 주세요.")
        @Max(value = 10, message = "스트레스 점수는 1~10으로 입력해 주세요.")
        Integer stressScore,

        @NotBlank(message = "일기를 입력해 주세요.")
        @Size(max = 2000, message = "일기는 2,000자까지 쓸 수 있습니다.")
        String diaryText) {
}
