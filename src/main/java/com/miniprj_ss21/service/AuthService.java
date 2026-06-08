package com.miniprj_ss21.service;

import com.miniprj_ss21.dto.*;
import com.miniprj_ss21.entity.RefreshToken;
import com.miniprj_ss21.entity.Role;
import com.miniprj_ss21.entity.User;
import com.miniprj_ss21.exception.TokenRefreshException;
import com.miniprj_ss21.repository.UserRepository;
import com.miniprj_ss21.security.JwtProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;

    private final UserRepository userRepository;

    private final RefreshTokenService refreshTokenService;

    private final JwtProvider jwtProvider;

    private final PasswordEncoder passwordEncoder;

    public void register(RegisterRequest request) {

        if (userRepository.existsByUsername(
                request.getUsername()
        )) {

            throw new RuntimeException(
                    "Tên đăng nhập đã tồn tại"
            );
        }

        User user = User.builder()
                .fullName(request.getFullName())
                .username(request.getUsername())
                .password(
                        passwordEncoder.encode(
                                request.getPassword()
                        )
                )
                .role(Role.USER)
                .build();

        userRepository.save(user);
    }

    public JwtRes login(LoginRequest request) {

        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                request.getUsername(),
                                request.getPassword()
                        )
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        User user = userRepository
                .findByUsername(request.getUsername())
                .orElseThrow(() ->
                        new RuntimeException("Không tìm thấy người dùng"));

        String accessToken =
                jwtProvider.generateToken(authentication);

        RefreshToken refreshToken =
                refreshTokenService.createRefreshToken(
                        user.getId()
                );

        return JwtRes.builder()
                .fullName(user.getFullName())
                .role(user.getRole().name())
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .build();
    }

    public TokenRefreshResponse refreshToken(
            TokenRefreshRequest request
    ) {

        String requestToken =
                request.getRefreshToken();

        RefreshToken refreshToken =
                refreshTokenService.findByToken(requestToken)
                        .orElseThrow(() ->
                                new TokenRefreshException(
                                        "Không tìm thấy Refresh Token"
                                ));

        refreshTokenService.verifyExpiration(
                refreshToken
        );

        User user = refreshToken.getUser();

        String accessToken =
                jwtProvider.generateTokenFromUsername(
                        user.getUsername()
                );

        return TokenRefreshResponse.builder()
                .accessToken(accessToken)
                .refreshToken(requestToken)
                .build();
    }

    public void logout() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        String username =
                authentication.getName();

        User user = userRepository
                .findByUsername(username)
                .orElseThrow(() ->
                        new RuntimeException("Không tìm thấy người dùng"));

        refreshTokenService.deleteByUser(user);

        SecurityContextHolder.clearContext();
    }
}