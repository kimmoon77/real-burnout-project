package com.realburn2.real2.entity;

import jakarta.persistence.*;
import lombok.*;

/** 기록 한 건에 붙는 추천 하나: 작품과 고른 이유 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class Recommendation {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "content_id")
    private Content content;

    @Column(nullable = false, length = 500)
    private String reason;
}
