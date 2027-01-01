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

    /** 목록에서 고른 작품의 번호와 이유. 목록 밖에서 떠올린 작품이 있으면 newWork에 함께 온다. */
    public record Pick(Long contentId, String reason, NewWork newWork) {

        boolean isValid() {
            return contentId != null && fits(reason, 500);
        }
    }

    /** AI가 목록 밖에서 떠올린 작품. 정말 있는 작품인지는 아직 모른다. */
    public record NewWork(String title, String creator, String englishTitle, String englishCreator,
            String situation, String reason) {

        /** DB에 넣을 수 있는 모양인지 */
        public boolean isValid() {
            return fits(title, 100) && fits(creator, 100) && fits(situation, 300) && fits(reason, 500);
        }
    }

    private static boolean fits(String text, int maxLength) {
        return text != null && !text.isBlank() && text.length() <= maxLength;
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
