package com.campus.workstudy.modules.auth.dto;

import lombok.Data;

@Data
public class ProfileUpdateRequest {
    private String nickname;
    private String phone;
    private String email;
    private String name;
    private String college;
    private String major;
    private String freeTime;
    private String hobbies;
    private String contactName;
    private String contactPhone;
    private String unitType;
    private String category;
}
