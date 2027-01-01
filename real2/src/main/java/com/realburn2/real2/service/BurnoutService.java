package com.realburn2.real2.service;

import com.realburn2.real2.dto.AnalysisResponse;
import com.realburn2.real2.dto.AnalysisResponse.Pick;
import com.realburn2.real2.dto.AnalyzeRequest;
import com.realburn2.real2.dto.DailyLogResponse;
import com.realburn2.real2.entity.*;
import com.realburn2.real2.repository.ContentRepository;
import com.realburn2.real2.repository.DailyLogRepository;
import com.realburn2.real2.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BurnoutService {

    private final OpenAiClient openAiClient;
    private final WorkFinder workFinder;
    private final ContentRepository contentRepository;
    private final DailyLogRepository dailyLogRepository;
    private final MemberRepository memberRepository;

    /** 분석이 실패하면 예외가 나므로 결과 없는 기록은 저장되지 않는다. */
    public DailyLogResponse analyze(String username, AnalyzeRequest request) {
        Member member = memberRepository.findByUsername(username).orElseThrow();
        List<Content> candidates = contentRepository.findByDiscoveredFalseOrderById();
        AnalysisResponse analysis = openAiClient.analyze(request, candidates, List.of());

        DailyLog log = DailyLog.builder()
                .member(member)
                .sleepHours(request.sleepHours())
                .workHours(request.workHours())
                .stressScore(request.stressScore())
                .diaryText(request.diaryText())
                .riskScore(analysis.riskScore())
                .state(analysis.state())
                .summary(analysis.message())
                .build();
        log.recommend(toRecommendations(analysis, candidates, log));
        dailyLogRepository.save(log);
        return DailyLogResponse.from(log);
    }

    /** 이 기록에서 이미 보여 준 작품을 모두 빼고 다시 고르게 한다. */
    public DailyLogResponse recommendAgain(String username, Long logId) {
        DailyLog log = dailyLogRepository.findOneOf(logId, username)
                .orElseThrow(LogNotFoundException::new);
        List<Content> candidates = notYetShown(log, contentRepository.findByDiscoveredFalseOrderById());
        List<String> shownTitles = log.getRecommendations().stream().map(r -> r.getContent().getTitle()).toList();
        AnalysisResponse analysis = openAiClient.analyze(new AnalyzeRequest(log.getSleepHours(), log.getWorkHours(),
                log.getStressScore(), log.getDiaryText()), candidates, shownTitles);

        log.recommend(toRecommendations(analysis, candidates, log));
        dailyLogRepository.save(log);
        return DailyLogResponse.from(log);
    }

    public List<DailyLogResponse> getHistory(String username) {
        return dailyLogRepository.findAllOf(username).stream()
                .map(DailyLogResponse::from)
                .toList();
    }

    /** 한 종류를 모두 보여 줬으면 지금 보이는 작품만 빼고 처음부터 다시 고른다. */
    private static List<Content> notYetShown(DailyLog log, List<Content> contents) {
        Set<Long> shown = log.getRecommendations().stream()
                .map(r -> r.getContent().getId())
                .collect(Collectors.toSet());
        Set<Long> showingNow = log.getRecommendations().stream()
                .filter(Recommendation::isLatest)
                .map(r -> r.getContent().getId())
                .collect(Collectors.toSet());
        Set<ContentType> typesLeft = contents.stream()
                .filter(content -> !shown.contains(content.getId()))
                .map(Content::getType)
                .collect(Collectors.toSet());
        return contents.stream()
                .filter(content -> !(typesLeft.contains(content.getType()) ? shown : showingNow)
                        .contains(content.getId()))
                .toList();
    }

    private List<Recommendation> toRecommendations(AnalysisResponse analysis, List<Content> candidates, DailyLog log) {
        return List.of(
                toRecommendation(ContentType.SONG, analysis.song(), candidates, log),
                toRecommendation(ContentType.MANGA, analysis.manga(), candidates, log),
                toRecommendation(ContentType.GAME, analysis.game(), candidates, log));
    }

    /** 새 작품이 정말 있는 작품으로 확인되면 그것을, 아니면 목록에서 고른 작품을 추천한다. */
    private Recommendation toRecommendation(ContentType type, Pick pick, List<Content> candidates, DailyLog log) {
        Recommendation fromList = fromList(type, pick, candidates);
        return workFinder.find(type, pick.newWork())
                .filter(content -> log.getRecommendations().stream()
                        .noneMatch(r -> r.getContent().getId().equals(content.getId())))
                .map(content -> new Recommendation(content, pick.newWork().reason()))
                .orElse(fromList);
    }

    /** AI가 목록에 없는 번호나 다른 종류의 작품을 골랐으면 쓰지 않는다. */
    private static Recommendation fromList(ContentType type, Pick pick, List<Content> candidates) {
        return candidates.stream()
                .filter(content -> content.getType() == type && content.getId().equals(pick.contentId()))
                .findFirst()
                .map(content -> new Recommendation(content, pick.reason()))
                .orElseThrow(() -> new AnalysisFailedException("목록에 없는 추천: " + type + " " + pick.contentId()));
    }
}
