package com.realburn2.real2.dto;

import com.realburn2.real2.entity.BurnoutState;
import com.realburn2.real2.entity.DailyLog;
import java.time.LocalDateTime;
import java.util.List;

/** 화면에 보내는 기록. 엔티티를 그대로 내보내지 않아 회원 정보가 섞여 나가지 않는다. */
public record DailyLogResponse(
        Long id,
        Double sleepHours,
        Double workHours,
        Integer stressScore,
        String diaryText,
        Integer riskScore,
        BurnoutState state,
        String summary,
        List<String> actionPlan,
        LocalDateTime createdAt) {

    public static DailyLogResponse from(DailyLog log) {
        return new DailyLogResponse(log.getId(), log.getSleepHours(), log.getWorkHours(), log.getStressScore(),
                log.getDiaryText(), log.getRiskScore(), log.getState(), log.getSummary(), log.getActionPlan(),
                log.getCreatedAt());
    }
}
