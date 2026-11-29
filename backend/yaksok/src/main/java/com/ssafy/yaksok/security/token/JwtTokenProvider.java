package com.ssafy.yaksok.security.token;

import com.ssafy.yaksok.global.exception.BusinessException;
import com.ssafy.yaksok.global.exception.ErrorCode;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

/**
 * 기능: 인증
 * 하는 일: JWT를 만들고 확인한다. 서명 키가 비었거나 예전 공개 기본값이면 서버가 뜨지 않는다.
 * 연결: AuthController, JwtAuthenticationFilter
 * 주의: 만료 시간(액세스 60분, 리프레시 24시간)이 코드에 박혀 있다. 리프레시 토큰은 만들기만 하고 쓰는 곳이 없다
 */
@Slf4j
@Component
public class JwtTokenProvider {

    private static final long ACCESS_TOKEN_EXPIRE_TIME = 1000L * 60 * 60; //60분
    private static final long REFRESH_TOKEN_EXPIRE_TIME = 1000L * 60 * 60 * 24; //24시간

    /** 예전 기본값. 저장소에 공개돼 있어 이 값으로 서명하면 누구나 토큰을 만들 수 있다 */
    private static final String PUBLISHED_SECRET = "this-is-a-very-long-jwt-secret-key-32bytes!!";

    private final Key key;
    private final UserDetailsService userDetailsService;

    /** 서명 키를 확인하고 준비한다 */
    public JwtTokenProvider(UserDetailsService userDetailsService, @Value("${jwt.secret}") String secret
    ) {
        this.userDetailsService = userDetailsService;
        if (PUBLISHED_SECRET.equals(secret)) {
            throw new IllegalStateException("JWT_SECRET이 공개 저장소에 올라간 값입니다. 새 값으로 바꿔 주세요");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    //지금 유저 ID를 이용해서 토큰들을 생성함. 다른 정보를 바탕으로 만들어서 활용가능하니까 확인하기.

    /** 60분짜리 액세스 토큰 */
    public String createAccessToken(long userId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + ACCESS_TOKEN_EXPIRE_TIME);
        return Jwts.builder()
                .setSubject(Long.toString(userId))
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    /** 24시간짜리 리프레시 토큰 (쓰는 곳 없음) */
    public String createRefreshToken(String userId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + REFRESH_TOKEN_EXPIRE_TIME);

        return Jwts.builder()
                .setSubject(userId)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }



    /** 토큰 서명·만료 확인 */
    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder()
                    .setSigningKey(key)   // 서명 검증용 키
                    .build()
                    .parseClaimsJws(token); // 검증 수행

            return true;    } catch (io.jsonwebtoken.security.SecurityException e) {   // java.lang 쪽을 잡아 위조 토큰이 500으로 새던 것을 고침
            // 서명 불일치
            throw new BusinessException(ErrorCode.AUTH_TOKEN_INVALID);

        } catch (MalformedJwtException e) {
            // JWT 형식 오류
            throw new BusinessException(ErrorCode.AUTH_TOKEN_MALFORMED);

        } catch (ExpiredJwtException e) {
            // 만료
            throw new BusinessException(ErrorCode.AUTH_TOKEN_EXPIRED);

        } catch (UnsupportedJwtException e) {
            // 지원하지 않는 JWT
            throw new BusinessException(ErrorCode.AUTH_TOKEN_UNSUPPORTED);

        } catch (IllegalArgumentException e) {
            // null or empty
            throw new BusinessException(ErrorCode.AUTH_TOKEN_EMPTY);
        }
    }

    /** 토큰으로 로그인 정보를 만든다 */
    public Authentication getAuthentication(String token) {
        String userId = getUserId(token);

        UserDetails userDetails =
                userDetailsService.loadUserByUsername(userId);

        return new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
        );
    }

    /** 토큰에서 사용자 번호를 꺼낸다 */
    public String getUserId(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();

        return claims.getSubject();
    }
}

