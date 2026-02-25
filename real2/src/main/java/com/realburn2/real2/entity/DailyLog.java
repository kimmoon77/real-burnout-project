package com.realburn2.real2.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "daily_logs")
public class DailyLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Double sleepHours;
    private Double workHours;
    private Integer stressScore;

    @Column(columnDefinition = "TEXT")
    private String diaryText;

    private Integer riskScore;
    private String state;
    @Column(columnDefinition = "TEXT")
    private String summary;

    private LocalDateTime createdAt = LocalDateTime.now();

    @Builder
    public DailyLog(Double sleepHours, Double workHours, Integer stressScore, String diaryText) {
        this.sleepHours = sleepHours;
        this.workHours = workHours;
        this.stressScore = stressScore;
        this.diaryText = diaryText;
    }
}