package com.realburn2.real2.service;

import com.realburn2.real2.entity.DailyLog;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class BurnoutService {

    @Value("${openai.api.key}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public DailyLog analyzeAndFill(DailyLog log) {
        String url = "https://api.openai.com/v1/chat/completions";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        Map<String, Object> body = Map.of(
                "model", "gpt-4o-mini",
                "messages", List.of(
                        Map.of("role", "system", "content",
                                "당신은 헬스케어 전문가입니다. 반드시 다음 필드를 포함한 JSON으로만 응답하세요: riskScore(0-100), state(NORMAL/WARNING/BURNOUT), summary, actionPlan(3가지)"),
                        Map.of("role", "user", "content",
                                "수면:" + log.getSleepHours() + "시간, 스트레스:" + log.getStressScore() + ", 내용:"
                                        + log.getDiaryText())),
                "response_format", Map.of("type", "json_object"));

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
            JsonNode root = objectMapper.readTree(response.getBody());
            String content = root.path("choices").get(0).path("message").path("content").asText();
            JsonNode analysis = objectMapper.readTree(content);

            log.setRiskScore(analysis.path("riskScore").asInt());
            log.setState(analysis.path("state").asText());
            log.setSummary(analysis.path("summary").asText());

            return log;
        } catch (Exception e) {
            log.setSummary("분석 실패: " + e.getMessage());
            return log;
        }
    }
}