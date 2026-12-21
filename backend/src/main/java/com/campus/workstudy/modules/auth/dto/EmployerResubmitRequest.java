package com.campus.workstudy.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EmployerResubmitRequest {

    @NotBlank(message = "单位类型不能为空")
    private String unitType;

    @Size(max = 50, message = "经营分类过长")
    private String category;

    @NotBlank(message = "联系人不能为空")
    @Size(max = 50, message = "联系人过长")
    private String contactName;

    @NotBlank(message = "联系电话不能为空")
    @Size(max = 20, message = "联系电话过长")
    private String contactPhone;
}
