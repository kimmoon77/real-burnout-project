package com.realburn2.real2.dto;

import com.realburn2.real2.entity.BurnoutState;
import com.realburn2.real2.entity.Content;
import com.realburn2.real2.entity.ContentType;
import com.realburn2.real2.entity.DailyLog;
import java.time.LocalDateTime;

/** 화면에 보내는 기록. 엔티티를 그대로 내보내지 않아 회원 정보가 섞여 나가지 않는다. */
public record DailyLogResponse(
        Long id,
        String diaryText,
        Integer riskScore,
        BurnoutState state,
        String message,
        Work song,
        Work manga,
        Work game,
        LocalDateTime createdAt) {

    public record Work(String title, String creator, String reason, String youtubeId) {
    }

    public static DailyLogResponse from(DailyLog log) {
        return new DailyLogResponse(log.getId(), log.getDiaryText(), log.getRiskScore(), log.getState(),
                log.getSummary(), work(log, ContentType.SONG), work(log, ContentType.MANGA),
                work(log, ContentType.GAME), log.getCreatedAt());
    }

    private static Work work(DailyLog log, ContentType type) {
        return log.getRecommendations().stream()
                .filter(r -> r.isLatest() && r.getContent().getType() == type)
                .findFirst()
                .map(r -> {
                    Content content = r.getContent();
                    return new Work(content.getTitle(), content.getCreator(), r.getReason(), content.getYoutubeId());
                })
                .orElseThrow();
    }
}
