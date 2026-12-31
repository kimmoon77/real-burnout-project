package com.realburn2.real2.service;

import com.realburn2.real2.dto.AnalysisResponse;
import com.realburn2.real2.dto.AnalyzeRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** OpenAI와 주고받는 일만 맡는다. */
@Component
public class OpenAiClient {

    private static final String SYSTEM_PROMPT = """
            당신은 헬스케어 전문가입니다. 사용자의 하루 기록으로 번아웃 위험을 분석하세요.
            반드시 다음 필드를 가진 JSON으로만 응답하세요.
            riskScore: 0~100 정수
            state: NORMAL, WARNING, BURNOUT 중 하나
            summary: 한국어 한 줄 요약
            actionPlan: 추천 활동 3가지를 담은 문자열 배열""";

    private final RestClient restClient;
    private final JsonMapper jsonMapper;
    private final String model;

    public OpenAiClient(JsonMapper jsonMapper,
            @Value("${openai.api.base-url}") String baseUrl,
            @Value("${openai.api.key}") String apiKey,
            @Value("${openai.api.model}") String model) {
        // 응답이 오지 않을 때 요청이 끝없이 매달리지 않게 한다.
        var requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        requestFactory.setReadTimeout(Duration.ofSeconds(30));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .defaultHeaders(headers -> headers.setBearerAuth(apiKey))
                .build();
        this.jsonMapper = jsonMapper;
        this.model = model;
    }

    public AnalysisResponse analyze(AnalyzeRequest request) {
        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", SYSTEM_PROMPT),
                        Map.of("role", "user", "content", describe(request))),
                "response_format", Map.of("type", "json_object"));

        try {
            String response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
            return parse(response);
        } catch (RestClientException e) {
            throw new AnalysisFailedException("OpenAI 호출 실패", e);
        }
    }

    AnalysisResponse parse(String response) {
        AnalysisResponse analysis;
        try {
            JsonNode content = jsonMapper.readTree(response == null ? "" : response)
                    .at("/choices/0/message/content");
            analysis = jsonMapper.readValue(content.asString(""), AnalysisResponse.class);
        } catch (JacksonException e) {
            throw new AnalysisFailedException("AI 응답을 읽을 수 없음", e);
        }
        if (analysis == null || !analysis.isValid()) {
            throw new AnalysisFailedException("AI 응답의 형식이 맞지 않음");
        }
        return analysis;
    }

    static String describe(AnalyzeRequest request) {
        return "수면: %s시간, 업무/공부: %s시간, 스트레스: %d/10, 일기: %s".formatted(
                request.sleepHours(), request.workHours(), request.stressScore(), request.diaryText());
    }
}
