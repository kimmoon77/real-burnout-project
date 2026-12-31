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
    private final ContentRepository contentRepository;
    private final DailyLogRepository dailyLogRepository;
    private final MemberRepository memberRepository;

    /** 분석이 실패하면 예외가 나므로 결과 없는 기록은 저장되지 않는다. */
    public DailyLogResponse analyze(String username, AnalyzeRequest request) {
        Member member = memberRepository.findByUsername(username).orElseThrow();
        List<Content> candidates = contentRepository.findAll();
        AnalysisResponse analysis = openAiClient.analyze(request, candidates);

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
        log.recommend(toRecommendations(analysis, candidates));
        dailyLogRepository.save(log);
        return DailyLogResponse.from(log);
    }

    /** 이미 추천한 작품을 목록에서 빼고 다시 고르게 한다. */
    public DailyLogResponse recommendAgain(String username, Long logId) {
        DailyLog log = dailyLogRepository.findOneOf(logId, username)
                .orElseThrow(LogNotFoundException::new);
        Set<Long> used = log.getRecommendations().stream()
                .map(r -> r.getContent().getId())
                .collect(Collectors.toSet());
        List<Content> candidates = contentRepository.findAll().stream()
                .filter(content -> !used.contains(content.getId()))
                .toList();
        AnalysisResponse analysis = openAiClient.analyze(new AnalyzeRequest(log.getSleepHours(), log.getWorkHours(),
                log.getStressScore(), log.getDiaryText()), candidates);

        log.recommend(toRecommendations(analysis, candidates));
        dailyLogRepository.save(log);
        return DailyLogResponse.from(log);
    }

    public List<DailyLogResponse> getHistory(String username) {
        return dailyLogRepository.findAllOf(username).stream()
                .map(DailyLogResponse::from)
                .toList();
    }

    private static List<Recommendation> toRecommendations(AnalysisResponse analysis, List<Content> candidates) {
        return List.of(
                toRecommendation(ContentType.SONG, analysis.song(), candidates),
                toRecommendation(ContentType.MANGA, analysis.manga(), candidates),
                toRecommendation(ContentType.GAME, analysis.game(), candidates));
    }

    /** AI가 목록에 없는 번호나 다른 종류의 작품을 골랐으면 쓰지 않는다. */
    private static Recommendation toRecommendation(ContentType type, Pick pick, List<Content> candidates) {
        return candidates.stream()
                .filter(content -> content.getType() == type && content.getId().equals(pick.contentId()))
                .findFirst()
                .map(content -> new Recommendation(content, pick.reason()))
                .orElseThrow(() -> new AnalysisFailedException("목록에 없는 추천: " + type + " " + pick.contentId()));
    }
}
