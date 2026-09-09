package com.campus.workstudy.modules.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "登录名不能为空")
    @Size(min = 3, max = 50, message = "登录名长度须在 3-50 之间")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度须在 6-32 之间")
    private String password;

    @NotBlank(message = "昵称/姓名不能为空")
    @Size(max = 50, message = "昵称过长")
    private String nickname;

    @Size(max = 20, message = "手机号过长")
    private String phone;

    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱过长")
    private String email;

    @NotBlank(message = "用户类型不能为空")
    private String userType;

    // 学生档案（userType=STUDENT）
    private String studentNo;
    private String name;
    private String college;
    private String major;
    private String gender;

    // 单位档案（userType=EMPLOYER）
    private String unitName;
    private String unitType;
    private String category;
    private String contactName;
    private String contactPhone;
}
