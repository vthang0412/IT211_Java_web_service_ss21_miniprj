package com.miniprj_ss21.service;

import com.miniprj_ss21.entity.RefreshToken;
import com.miniprj_ss21.entity.User;
import com.miniprj_ss21.exception.TokenRefreshException;
import com.miniprj_ss21.repository.RefreshTokenRepository;
import com.miniprj_ss21.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;

    private final UserRepository userRepository;

    @Value("${jwt.refresh-expiration}")
    private Long refreshTokenDurationMs;

    public RefreshToken createRefreshToken(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("Không tìm thấy người dùng"));

        RefreshToken refreshToken = RefreshToken.builder()
                .token(UUID.randomUUID().toString())
                .user(user)
                .expiryDate(
                        Instant.now()
                                .plusMillis(refreshTokenDurationMs)
                )
                .revoked(false)
                .build();

        return refreshTokenRepository.save(refreshToken);
    }

    public RefreshToken verifyExpiration(
            RefreshToken token
    ) {

        if (token.getExpiryDate().isBefore(Instant.now())) {

            refreshTokenRepository.delete(token);

            throw new TokenRefreshException(
                    "Refresh Token đã hết hạn, vui lòng đăng nhập lại"
            );
        }

        if (Boolean.TRUE.equals(token.getRevoked())) {

            throw new TokenRefreshException(
                    "Refresh Token đã bị thu hồi"
            );
        }

        return token;
    }

    public Optional<RefreshToken> findByToken(
            String token
    ) {
        return refreshTokenRepository.findByToken(token);
    }

    public void deleteByUser(User user) {
        refreshTokenRepository.deleteByUser(user);
    }
}