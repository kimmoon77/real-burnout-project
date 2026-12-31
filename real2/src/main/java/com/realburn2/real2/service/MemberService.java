package com.realburn2.real2.service;

import com.realburn2.real2.dto.SignupRequest;
import com.realburn2.real2.entity.Member;
import com.realburn2.real2.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MemberService implements UserDetailsService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    public void signup(SignupRequest request) {
        if (memberRepository.existsByUsername(request.username())) {
            throw new DuplicateUsernameException();
        }
        try {
            memberRepository.save(new Member(request.username(), passwordEncoder.encode(request.password())));
        } catch (DataIntegrityViolationException e) {
            // 같은 아이디로 동시에 가입하면 DB의 unique 조건이 막는다.
            throw new DuplicateUsernameException();
        }
    }

    /** 로그인할 때 Spring Security가 부른다. */
    @Override
    public UserDetails loadUserByUsername(String username) {
        Member member = memberRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException(username));
        return User.withUsername(member.getUsername()).password(member.getPasswordHash()).roles("USER").build();
    }
}
