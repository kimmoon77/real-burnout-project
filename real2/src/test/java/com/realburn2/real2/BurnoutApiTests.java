package com.realburn2.real2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.realburn2.real2.dto.AnalysisResponse;
import com.realburn2.real2.entity.BurnoutState;
import com.realburn2.real2.repository.DailyLogRepository;
import com.realburn2.real2.repository.MemberRepository;
import com.realburn2.real2.service.AnalysisFailedException;
import com.realburn2.real2.service.OpenAiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import java.util.List;

@SpringBootTest
@AutoConfigureMockMvc
class BurnoutApiTests {

    private static final String LOG = """
            {"sleepHours":5,"workHours":11,"stressScore":8,"diaryText":"%s"}""";

    @Autowired MockMvc mvc;
    @Autowired DailyLogRepository logs;
    @Autowired MemberRepository members;
    @MockitoBean OpenAiClient openAiClient;

    @BeforeEach
    void setUp() throws Exception {
        logs.deleteAll();
        members.deleteAll();
        signup("minsu", "password1").andExpect(status().isCreated());
        signup("jiyoung", "password2").andExpect(status().isCreated());
        when(openAiClient.analyze(any())).thenReturn(
                new AnalysisResponse(72, BurnoutState.WARNING, "휴식이 필요합니다.", List.of("산책", "일찍 자기", "쉬기")));
    }

    private ResultActions signup(String username, String password) throws Exception {
        return mvc.perform(post("/api/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)));
    }

    private ResultActions analyze(String username, String body) throws Exception {
        return mvc.perform(post("/api/burnout/analyze").with(user(username)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void 분석_결과와_추천_활동을_저장한다() throws Exception {
        analyze("minsu", LOG.formatted("야근")).andExpect(status().isOk());

        mvc.perform(get("/api/burnout/history").with(user("minsu")))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].riskScore").value(72))
                .andExpect(jsonPath("$[0].workHours").value(11))
                .andExpect(jsonPath("$[0].actionPlan", contains("산책", "일찍 자기", "쉬기")));
    }

    @Test
    void 다른_사람의_일기는_보이지_않는다() throws Exception {
        analyze("minsu", LOG.formatted("민수의 일기"));

        mvc.perform(get("/api/burnout/history").with(user("jiyoung"))).andExpect(jsonPath("$", empty()));
    }

    @Test
    void 로그인하지_않으면_기록을_볼_수_없다() throws Exception {
        mvc.perform(get("/api/burnout/history")).andExpect(status().isUnauthorized());
        mvc.perform(get("/index.html").accept(MediaType.TEXT_HTML)).andExpect(status().is3xxRedirection());
        mvc.perform(get("/login.html")).andExpect(status().isOk());
    }

    @Test
    void 비밀번호가_맞아야_로그인된다() throws Exception {
        mvc.perform(post("/api/login").with(csrf()).param("username", "minsu").param("password", "password1"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/login").with(csrf()).param("username", "minsu").param("password", "wrong"))
                .andExpect(status().isUnauthorized());
        assertThat(members.findByUsername("minsu").orElseThrow().getPasswordHash()).doesNotContain("password1");
    }

    @Test
    void 분석에_실패하면_저장하지_않는다() throws Exception {
        when(openAiClient.analyze(any())).thenThrow(new AnalysisFailedException("내부 원인"));

        analyze("minsu", LOG.formatted("일기"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message", not(containsString("내부 원인"))));
        assertThat(logs.count()).isZero();
    }

    @Test
    void 잘못된_입력은_거절한다() throws Exception {
        analyze("minsu", LOG.formatted("일기").replace("\"stressScore\":8", "\"stressScore\":11"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("스트레스 점수는 1~10으로 입력해 주세요."));
        signup("minsu", "password1").andExpect(status().isConflict());
        signup("sora", "short").andExpect(status().isBadRequest());
    }

    @Test
    void 토큰이_없는_요청은_막는다() throws Exception {
        mvc.perform(post("/api/burnout/analyze").with(user("minsu")).contentType(MediaType.APPLICATION_JSON)
                .content(LOG.formatted("일기"))).andExpect(status().isForbidden());
        assertThat(logs.count()).isZero();
    }
}
