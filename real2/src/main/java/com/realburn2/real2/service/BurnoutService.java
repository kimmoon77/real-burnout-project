package com.realburn2.real2.service;

import com.realburn2.real2.dto.AnalysisResponse;
import com.realburn2.real2.dto.AnalyzeRequest;
import com.realburn2.real2.dto.DailyLogResponse;
import com.realburn2.real2.entity.DailyLog;
import com.realburn2.real2.entity.Member;
import com.realburn2.real2.repository.DailyLogRepository;
import com.realburn2.real2.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BurnoutService {

    private final OpenAiClient openAiClient;
    private final DailyLogRepository dailyLogRepository;
    private final MemberRepository memberRepository;

    /** 분석이 실패하면 예외가 나므로 결과 없는 기록은 저장되지 않는다. */
    public DailyLogResponse analyze(String username, AnalyzeRequest request) {
        Member member = memberRepository.findByUsername(username).orElseThrow();
        AnalysisResponse analysis = openAiClient.analyze(request);

        DailyLog log = DailyLog.builder()
                .member(member)
                .sleepHours(request.sleepHours())
                .workHours(request.workHours())
                .stressScore(request.stressScore())
                .diaryText(request.diaryText())
                .riskScore(analysis.riskScore())
                .state(analysis.state())
                .summary(analysis.summary())
                .actionPlan(analysis.actionPlan())
                .build();
        return DailyLogResponse.from(dailyLogRepository.save(log));
    }

    public List<DailyLogResponse> getHistory(String username) {
        return dailyLogRepository.findByMemberUsernameOrderByIdDesc(username).stream()
                .map(DailyLogResponse::from)
                .toList();
    }
}
