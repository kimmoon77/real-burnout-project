package com.realburn2.real2.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

/** 하루 기록 한 건과 그 분석 결과 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "daily_logs")
public class DailyLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 로그인 기능이 생기기 전의 기록에는 주인이 없어서 DB에서는 비어 있을 수 있다.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id")
    private Member member;

    private Double sleepHours;
    private Double workHours;
    private Integer stressScore;

    @Column(columnDefinition = "TEXT")
    private String diaryText;

    private Integer riskScore;

    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "VARCHAR(255)")
    private BurnoutState state;

    @Column(columnDefinition = "TEXT")
    private String summary;

    // 추천 활동을 한 줄에 하나씩 저장한다.
    @Column(columnDefinition = "TEXT")
    private String actionPlan;

    private LocalDateTime createdAt = LocalDateTime.now();

    @Builder
    private DailyLog(Member member, Double sleepHours, Double workHours, Integer stressScore, String diaryText,
            Integer riskScore, BurnoutState state, String summary, List<String> actionPlan) {
        this.member = member;
        this.sleepHours = sleepHours;
        this.workHours = workHours;
        this.stressScore = stressScore;
        this.diaryText = diaryText;
        this.riskScore = riskScore;
        this.state = state;
        this.summary = summary;
        this.actionPlan = String.join("\n", actionPlan);
    }

    public List<String> getActionPlan() {
        return actionPlan == null || actionPlan.isBlank() ? List.of() : actionPlan.lines().toList();
    }
}
