package com.ssafy.yaksok.security.service;

import com.ssafy.yaksok.security.principal.UserPrincipal;
import com.ssafy.yaksok.user.entity.User;
import com.ssafy.yaksok.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * 기능: 인증
 * 하는 일: 토큰 속 사용자 번호로 사용자를 찾는다.
 * 연결: JwtTokenProvider.getAuthentication
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    /** 사용자 번호로 사용자를 찾아 로그인 정보로 바꾼다 */
    @Override
    public UserDetails loadUserByUsername(String userId) {

        User user = userRepository.findById(Long.parseLong(userId))
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        return new UserPrincipal(
                user.getId(),
                user.getRole().name()
        );
    }
}

