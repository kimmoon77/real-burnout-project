package com.realburn2.real2.dto;

import java.util.List;

/**
 * GPT의 분석 결과를 담는 배달 박스 (DTO)
 */
public record AnalysisResponse(
        int riskScore, // 번아웃 위험 점수 (0~100)
        String state, // 상태 (NORMAL, WARNING, BURNOUT)
        String summary, // 한 줄 요약
        List<String> actionPlan // 추천 활동 3가지
) {
}