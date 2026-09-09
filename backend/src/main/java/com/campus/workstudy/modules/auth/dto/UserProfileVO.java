package com.campus.workstudy.modules.auth.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class UserProfileVO {

    private Long id;
    private String username;
    private String nickname;
    private String phone;
    private String email;
    private String userType;
    private String status;
    private LocalDateTime lastLoginTime;
    private Object profile;
}
