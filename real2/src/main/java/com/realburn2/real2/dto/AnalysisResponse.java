package com.realburn2.real2.dto;

import com.realburn2.real2.entity.BurnoutState;

/** AI가 돌려준 분석 결과 */
public record AnalysisResponse(
        Integer riskScore, // 번아웃 위험 점수 (0~100)
        BurnoutState state,
        String message, // 건네는 한마디
        Pick song,
        Pick manga,
        Pick game) {

    /** 추천 목록에서 고른 작품의 번호와 이유 */
    public record Pick(Long contentId, String reason) {

        boolean isValid() {
            return contentId != null && reason != null && !reason.isBlank() && reason.length() <= 500;
        }
    }

    /** AI의 답은 항상 맞는 모양이라고 믿을 수 없어서 저장하기 전에 확인한다. */
    public boolean isValid() {
        return riskScore != null && riskScore >= 0 && riskScore <= 100
                && state != null
                && message != null && !message.isBlank()
                && song != null && song.isValid()
                && manga != null && manga.isValid()
                && game != null && game.isValid();
    }
}
