package com.realburn2.real2.service;

import static org.assertj.core.api.Assertions.*;

import com.realburn2.real2.dto.AnalyzeRequest;
import com.realburn2.real2.entity.BurnoutState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;
import java.util.List;
import java.util.Map;

class OpenAiClientTests {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final OpenAiClient client = new OpenAiClient(jsonMapper, "http://localhost:1", "test", "test");

    private String reply(String content) {
        return jsonMapper.writeValueAsString(
                Map.of("choices", List.of(Map.of("message", Map.of("content", content)))));
    }

    private static final String PICKS = """
            "song":{"contentId":1,"reason":"이유"},"manga":{"contentId":2,"reason":"이유"},\
            "game":{"contentId":3,"reason":"이유"}""";

    @Test
    void 올바른_응답을_읽는다() {
        var result = client.parse(reply("{\"riskScore\":72,\"state\":\"WARNING\",\"message\":\"말\"," + PICKS + "}"));

        assertThat(result.riskScore()).isEqualTo(72);
        assertThat(result.state()).isEqualTo(BurnoutState.WARNING);
        assertThat(result.song().contentId()).isEqualTo(1);
    }

    @Test
    void 목록_밖에서_고른_작품도_읽는다() {
        String picks = PICKS.replace("\"contentId\":1,\"reason\":\"이유\"",
                "\"contentId\":1,\"reason\":\"이유\",\"newWork\":{\"title\":\"새 노래\",\"creator\":\"가수\"}");
        var result = client.parse(reply("{\"riskScore\":72,\"state\":\"WARNING\",\"message\":\"말\"," + picks + "}"));

        assertThat(result.song().newWork().title()).isEqualTo("새 노래");
        assertThat(result.manga().newWork()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "JSON이 아닌 글",
            "",
            "null",
            "{}",
            "{\"riskScore\":150,\"state\":\"WARNING\",\"message\":\"말\",PICKS}",
            "{\"riskScore\":50,\"state\":\"TIRED\",\"message\":\"말\",PICKS}",
            "{\"riskScore\":50,\"state\":\"WARNING\",\"message\":\"말\"}" })
    void 모양이_잘못된_응답은_거절한다(String content) {
        assertThatThrownBy(() -> client.parse(reply(content.replace("PICKS", PICKS))))
                .isInstanceOf(AnalysisFailedException.class);
    }

    @Test
    void 서버에_연결하지_못하면_분석_실패로_알린다() {
        assertThatThrownBy(() -> client.analyze(new AnalyzeRequest(5.0, 11.0, 8, "일기"), List.of(), List.of()))
                .isInstanceOf(AnalysisFailedException.class);
    }

    @Test
    void 업무_시간도_AI에_보낸다() {
        assertThat(OpenAiClient.describe(new AnalyzeRequest(5.0, 11.0, 8, "일기")))
                .contains("수면: 5.0시간", "업무/공부: 11.0시간", "스트레스: 8/10", "일기: 일기");
    }
}
