package com.miniprj_ss21.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JwtRes {

    private String fullName;

    private String accessToken;

    private String refreshToken;

    private String role;
}