package com.realburn2.real2.entity;

import jakarta.persistence.*;
import lombok.*;

/** 가입한 사용자. 비밀번호는 원문이 아니라 BCrypt 해시로만 저장한다. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "members")
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String username;

    @Column(nullable = false)
    private String passwordHash;

    public Member(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
    }
}
