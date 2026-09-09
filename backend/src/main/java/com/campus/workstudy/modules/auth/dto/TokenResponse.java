package com.campus.workstudy.modules.auth.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class TokenResponse {

    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private Long userId;
    private String userType;
    private String nickname;
    private List<String> permissions;
}
