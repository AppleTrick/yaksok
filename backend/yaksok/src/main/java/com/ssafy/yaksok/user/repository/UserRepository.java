package com.ssafy.yaksok.user.repository;

import com.ssafy.yaksok.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 기능: 계정
 * 하는 일: 사용자 조회 (이메일, 카카오 번호).
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);
    Optional<User> findByOauthId(String oauthId);
    boolean existsByEmail(String email);
    boolean existsByOauthId(String oauthId);
}
