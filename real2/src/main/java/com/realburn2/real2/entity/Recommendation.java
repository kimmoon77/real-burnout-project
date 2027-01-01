package com.realburn2.real2.entity;

import jakarta.persistence.*;
import lombok.*;

/** 기록 한 건에 붙는 추천 하나: 작품과 고른 이유 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Recommendation {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "content_id")
    private Content content;

    @Column(nullable = false, length = 500)
    private String reason;

    // 지금 화면에 보여 주는 추천인지. 예전 추천은 다시 권하지 않으려고 남겨 둔다.
    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean latest = true;

    public Recommendation(Content content, String reason) {
        this.content = content;
        this.reason = reason;
    }

    void retire() {
        latest = false;
    }
}
