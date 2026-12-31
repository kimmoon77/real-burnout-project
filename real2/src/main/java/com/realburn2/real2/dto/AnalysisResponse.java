package com.realburn2.real2.dto;

import com.realburn2.real2.entity.BurnoutState;
import java.util.List;

/** AI가 돌려준 분석 결과 */
public record AnalysisResponse(
        Integer riskScore, // 번아웃 위험 점수 (0~100)
        BurnoutState state,
        String summary, // 한 줄 요약
        List<String> actionPlan // 추천 활동
) {
    /** AI의 답은 항상 맞는 모양이라고 믿을 수 없어서 저장하기 전에 확인한다. */
    public boolean isValid() {
        return riskScore != null && riskScore >= 0 && riskScore <= 100
                && state != null
                && summary != null && !summary.isBlank()
                && actionPlan != null && actionPlan.stream().allMatch(s -> s != null && !s.isBlank());
    }
}
