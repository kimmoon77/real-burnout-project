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

    @Test
    void 올바른_응답을_읽는다() {
        var result = client.parse(reply("""
                {"riskScore":72,"state":"WARNING","summary":"휴식이 필요합니다.","actionPlan":["산책","일찍 자기","쉬기"]}"""));

        assertThat(result.riskScore()).isEqualTo(72);
        assertThat(result.state()).isEqualTo(BurnoutState.WARNING);
        assertThat(result.actionPlan()).containsExactly("산책", "일찍 자기", "쉬기");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "JSON이 아닌 글",
            "",
            "null",
            "{}",
            "{\"riskScore\":150,\"state\":\"WARNING\",\"summary\":\"요약\",\"actionPlan\":[]}",
            "{\"riskScore\":50,\"state\":\"TIRED\",\"summary\":\"요약\",\"actionPlan\":[]}" })
    void 모양이_잘못된_응답은_거절한다(String content) {
        assertThatThrownBy(() -> client.parse(reply(content))).isInstanceOf(AnalysisFailedException.class);
    }

    @Test
    void 서버에_연결하지_못하면_분석_실패로_알린다() {
        assertThatThrownBy(() -> client.analyze(new AnalyzeRequest(5.0, 11.0, 8, "일기")))
                .isInstanceOf(AnalysisFailedException.class);
    }

    @Test
    void 업무_시간도_AI에_보낸다() {
        assertThat(OpenAiClient.describe(new AnalyzeRequest(5.0, 11.0, 8, "일기")))
                .contains("수면: 5.0시간", "업무/공부: 11.0시간", "스트레스: 8/10", "일기: 일기");
    }
}
