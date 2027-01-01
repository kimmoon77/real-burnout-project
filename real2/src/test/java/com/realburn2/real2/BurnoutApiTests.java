package com.realburn2.real2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.realburn2.real2.dto.AnalysisResponse;
import com.realburn2.real2.dto.AnalysisResponse.NewWork;
import com.realburn2.real2.dto.AnalysisResponse.Pick;
import com.realburn2.real2.entity.BurnoutState;
import com.realburn2.real2.entity.Content;
import com.realburn2.real2.entity.ContentType;
import com.realburn2.real2.repository.ContentRepository;
import com.realburn2.real2.repository.DailyLogRepository;
import com.realburn2.real2.repository.MemberRepository;
import com.realburn2.real2.service.AnalysisFailedException;
import com.realburn2.real2.service.OpenAiClient;
import com.realburn2.real2.service.WorkSearchClient;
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
    @Autowired ContentRepository contents;
    @MockitoBean OpenAiClient openAiClient;
    @MockitoBean WorkSearchClient searchClient;

    @BeforeEach
    void setUp() throws Exception {
        logs.deleteAll();
        members.deleteAll();
        contents.deleteAll(contents.findAll().stream().filter(Content::isDiscovered).toList());
        signup("minsu", "password1").andExpect(status().isCreated());
        signup("jiyoung", "password2").andExpect(status().isCreated());
        when(openAiClient.analyze(any(), anyList(), anyList())).thenAnswer(call -> {
            List<Content> candidates = call.getArgument(1);
            return answer(firstOf(candidates, ContentType.SONG), firstOf(candidates, ContentType.MANGA),
                    firstOf(candidates, ContentType.GAME));
        });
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
    void 추천과_이유를_저장한다() throws Exception {
        analyze("minsu", LOG.formatted("야근")).andExpect(status().isOk());

        mvc.perform(get("/api/burnout/history").with(user("minsu")))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].message").value("오늘은 쉬어도 괜찮아요."))
                .andExpect(jsonPath("$[0].song.title").value(content(ContentType.SONG, 0).getTitle()))
                .andExpect(jsonPath("$[0].song.youtubeId").value(content(ContentType.SONG, 0).getYoutubeId()))
                .andExpect(jsonPath("$[0].manga.reason").value("닮은 상황이에요."))
                .andExpect(jsonPath("$[0].game.title").value(content(ContentType.GAME, 0).getTitle()));
    }

    @Test
    void 다른_추천은_이미_본_작품을_빼고_고른다() throws Exception {
        analyze("minsu", LOG.formatted("야근"));

        // AI 대신 "받은 목록에서 종류별 첫 작품"을 고르게 해 두었으므로 두 번째 작품이 나와야 한다.
        recommendAgain("minsu").andExpect(status().isOk())
                .andExpect(jsonPath("$.song.title").value(content(ContentType.SONG, 1).getTitle()))
                .andExpect(jsonPath("$.manga.title").value(content(ContentType.MANGA, 1).getTitle()));
        recommendAgain("minsu")
                .andExpect(jsonPath("$.song.title").value(content(ContentType.SONG, 2).getTitle()));
        assertThat(logs.count()).isEqualTo(1);
    }

    @Test
    void 모든_작품을_보여_준_뒤에는_처음부터_다시_고른다() throws Exception {
        analyze("minsu", LOG.formatted("야근"));
        long songs = contents.findAll().stream().filter(c -> c.getType() == ContentType.SONG).count();
        for (int i = 1; i < songs; i++) {
            recommendAgain("minsu").andExpect(status().isOk());
        }

        recommendAgain("minsu").andExpect(status().isOk())
                .andExpect(jsonPath("$.song.title").value(content(ContentType.SONG, 0).getTitle()));
    }

    @Test
    void 남의_기록은_추천도_바꿀_수_없다() throws Exception {
        analyze("minsu", LOG.formatted("야근"));

        recommendAgain("jiyoung").andExpect(status().isNotFound());
    }

    @Test
    void AI가_목록에_없는_작품을_고르면_저장하지_않는다() throws Exception {
        doReturn(answer(999_999L, 999_999L, 999_999L)).when(openAiClient).analyze(any(), anyList(), anyList());

        analyze("minsu", LOG.formatted("야근")).andExpect(status().isBadGateway());
        assertThat(logs.count()).isZero();
    }

    @Test
    void 내_기록의_흐름만_보여_준다() throws Exception {
        analyze("minsu", LOG.formatted("야근"));
        analyze("minsu", LOG.formatted("하루에 두 번째 기록").replace("\"sleepHours\":5", "\"sleepHours\":7"));

        mvc.perform(get("/api/burnout/trend").with(user("minsu")))
                .andExpect(jsonPath("$.days", hasSize(1)))
                .andExpect(jsonPath("$.days[0].sleepHours").value(7));
        mvc.perform(get("/api/burnout/trend").with(user("jiyoung"))).andExpect(jsonPath("$.days", empty()));
    }

    private ResultActions recommendAgain(String username) throws Exception {
        Long id = logs.findAll().get(0).getId();
        return mvc.perform(post("/api/burnout/{id}/recommend", id).with(user(username)).with(csrf()));
    }

    private Content content(ContentType type, int index) {
        return contents.findAll().stream().filter(c -> c.getType() == type).toList().get(index);
    }

    private static AnalysisResponse answer(Long song, Long manga, Long game) {
        return new AnalysisResponse(72, BurnoutState.WARNING, "오늘은 쉬어도 괜찮아요.",
                new Pick(song, "닮은 상황이에요.", null), new Pick(manga, "닮은 상황이에요.", null),
                new Pick(game, "닮은 상황이에요.", null));
    }

    /** 노래만 목록 밖에서도 떠올린 AI의 답 */
    private void aiAlsoSuggests(String title, String creator) {
        doAnswer(call -> {
            List<Content> candidates = call.getArgument(1);
            AnalysisResponse a = answer(firstOf(candidates, ContentType.SONG), firstOf(candidates, ContentType.MANGA),
                    firstOf(candidates, ContentType.GAME));
            var work = new NewWork(title, creator, null, null, "지친 사람을 위로한다.", "새로 찾은 이유예요.");
            return new AnalysisResponse(a.riskScore(), a.state(), a.message(),
                    new Pick(a.song().contentId(), a.song().reason(), work), a.manga(), a.game());
        }).when(openAiClient).analyze(any(), anyList(), anyList());
    }

    @Test
    void 목록에_없어도_확인된_작품은_추천한다() throws Exception {
        aiAlsoSuggests("새 노래", "새 가수");
        when(searchClient.exists(eq(ContentType.SONG), any())).thenReturn(true);

        analyze("minsu", LOG.formatted("야근")).andExpect(status().isOk())
                .andExpect(jsonPath("$.song.title").value("새 노래"))
                .andExpect(jsonPath("$.song.reason").value("새로 찾은 이유예요."))
                .andExpect(jsonPath("$.manga.title").value(content(ContentType.MANGA, 0).getTitle()));
        assertThat(contents.findByDiscoveredFalseOrderById()).noneMatch(c -> c.getTitle().equals("새 노래"));

        // 같은 작품을 또 떠올리면 이미 보여 준 것이므로 목록의 작품을 보여 준다.
        recommendAgain("minsu").andExpect(status().isOk())
                .andExpect(jsonPath("$.song.title").value(content(ContentType.SONG, 0).getTitle()));
    }

    @Test
    void 확인되지_않은_작품_대신_목록의_작품을_추천한다() throws Exception {
        aiAlsoSuggests("세상에 없는 노래", "아무개");

        analyze("minsu", LOG.formatted("야근")).andExpect(status().isOk())
                .andExpect(jsonPath("$.song.title").value(content(ContentType.SONG, 0).getTitle()))
                .andExpect(jsonPath("$.song.reason").value("닮은 상황이에요."));
        assertThat(contents.findAll()).noneMatch(Content::isDiscovered);
    }

    @Test
    void 제목만_같고_만든_사람이_다르면_섞지_않는다() throws Exception {
        aiAlsoSuggests(content(ContentType.SONG, 1).getTitle(), "다른 가수");
        when(searchClient.exists(any(), any())).thenReturn(true);

        analyze("minsu", LOG.formatted("야근")).andExpect(status().isOk())
                .andExpect(jsonPath("$.song.title").value(content(ContentType.SONG, 0).getTitle()));
    }

    private static Long firstOf(List<Content> candidates, ContentType type) {
        return candidates.stream().filter(c -> c.getType() == type).findFirst().orElseThrow().getId();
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
        doThrow(new AnalysisFailedException("내부 원인")).when(openAiClient).analyze(any(), anyList(), anyList());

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
