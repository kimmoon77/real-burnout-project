package com.realburn2.real2.entity;

import jakarta.persistence.*;
import lombok.*;

/** 추천할 수 있는 작품. 목록은 data.sql에 있다. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "contents", uniqueConstraints = @UniqueConstraint(columnNames = { "type", "title" }))
public class Content {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "VARCHAR(20)")
    private ContentType type;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, length = 100)
    private String creator;

    // 어떤 사람의 어떤 상황을 다루는지. AI가 일기와 닮은 작품을 찾을 때 읽는다.
    @Column(nullable = false, length = 300)
    private String situation;

    // 노래만 있다. 화면에서 바로 재생할 유튜브 영상의 번호
    @Column(length = 20)
    private String youtubeId;
}
