package com.campus.workstudy.modules.auth.service;

import com.campus.workstudy.modules.auth.dto.ChangePasswordRequest;
import com.campus.workstudy.modules.auth.dto.LoginRequest;
import com.campus.workstudy.modules.auth.dto.RegisterRequest;
import com.campus.workstudy.modules.auth.dto.TokenResponse;
import com.campus.workstudy.modules.auth.dto.UserProfileVO;

import java.util.List;

public interface AuthService {

    void register(RegisterRequest request);

    TokenResponse login(LoginRequest request);

    TokenResponse refresh(String refreshToken);

    void changePassword(Long userId, ChangePasswordRequest request);

    List<String> getPermissions(Long userId);

    UserProfileVO getProfile(Long userId);

    void logout(Long userId);
}
