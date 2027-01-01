package com.realburn2.real2.service;

import com.realburn2.real2.dto.AnalysisResponse;
import com.realburn2.real2.dto.AnalyzeRequest;
import com.realburn2.real2.entity.Content;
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
import java.util.stream.Collectors;

/** OpenAI와 주고받는 일만 맡는다. */
@Component
public class OpenAiClient {

    private static final String SYSTEM_PROMPT = """
            사용자의 하루 기록을 읽고 다정한 친구처럼 짧게 답하세요. 진단이나 전문 상담은 하지 않습니다.
            반드시 다음 필드를 가진 JSON으로만 응답하세요.
            riskScore: 번아웃 위험 0~100 정수
            state: NORMAL, WARNING, BURNOUT 중 하나
            message: 일기 내용을 짚어 주는 한국어 한두 문장. 존댓말로 쓰고 작품 이름은 말하지 않습니다.
            song, manga, game: 종류별로 하나씩 {contentId, reason, newWork}
            - contentId, reason: 아래 작품 목록에서 고른 번호와 이유. 항상 채웁니다.
            - newWork: 목록은 참고만 하고, 목록에 없는 작품 가운데 일기에 더 잘 맞는 것을 떠올린
              {title, creator, englishTitle, englishCreator, situation, reason}. 확실히 아는 작품이 없으면 null.
              title, creator는 한국에서 부르는 제목과 만든 사람(노래는 가수),
              englishTitle, englishCreator는 해외에 알려진 영어 제목과 만든 사람의 영어 이름,
              situation은 작품이 다루는 상황 한 문장입니다.

            작품은 일기와 비슷한 상황을 다루거나, 비슷한 어려움을 이겨 내는 것으로 고르세요.
            reason은 일기의 어떤 점과 작품의 어떤 점이 닮았는지 한국어 한 문장, 존댓말로 쓰세요.
            목록의 작품은 적힌 내용만 말하세요. 가사를 옮겨 적거나 줄거리를 지어내지 마세요.

            작품 목록 (번호 | 종류 | 제목 | 다루는 상황)
            """;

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

    /** @param shownTitles 이 기록에서 이미 보여 준 작품. newWork로 다시 고르지 않게 한다. */
    public AnalysisResponse analyze(AnalyzeRequest request, List<Content> candidates, List<String> shownTitles) {
        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", SYSTEM_PROMPT + catalog(candidates) + alreadyShown(shownTitles)),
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

    static String catalog(List<Content> contents) {
        return contents.stream()
                .map(c -> "%d | %s | %s | %s".formatted(c.getId(), c.getType(), c.getTitle(), c.getSituation()))
                .collect(Collectors.joining("\n"));
    }

    static String alreadyShown(List<String> titles) {
        return titles.isEmpty() ? "" : "\n\n이미 보여 준 작품이라 newWork로 고르면 안 됩니다: " + String.join(", ", titles);
    }

    static String describe(AnalyzeRequest request) {
        return "수면: %s시간, 업무/공부: %s시간, 스트레스: %d/10, 일기: %s".formatted(
                request.sleepHours(), request.workHours(), request.stressScore(), request.diaryText());
    }
}
