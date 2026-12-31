package com.realburn2.real2.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** 하루 기록 한 건과 그날의 추천 */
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

    // AI가 건네는 한마디
    @Column(columnDefinition = "TEXT")
    private String summary;

    // 노래, 만화, 게임이 하나씩 들어가고, "다른 추천"을 누를 때마다 새로 쌓인다.
    @ElementCollection
    @CollectionTable(name = "daily_log_recommendations", joinColumns = @JoinColumn(name = "log_id"))
    private List<Recommendation> recommendations = new ArrayList<>();

    private LocalDateTime createdAt = LocalDateTime.now();

    @Builder
    private DailyLog(Member member, Double sleepHours, Double workHours, Integer stressScore, String diaryText,
            Integer riskScore, BurnoutState state, String summary) {
        this.member = member;
        this.sleepHours = sleepHours;
        this.workHours = workHours;
        this.stressScore = stressScore;
        this.diaryText = diaryText;
        this.riskScore = riskScore;
        this.state = state;
        this.summary = summary;
    }

    public void recommend(List<Recommendation> newRecommendations) {
        recommendations.forEach(Recommendation::retire);
        recommendations.addAll(newRecommendations);
    }
}
