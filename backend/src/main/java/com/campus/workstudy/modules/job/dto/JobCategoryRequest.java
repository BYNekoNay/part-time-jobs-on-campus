package com.campus.workstudy.modules.job.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class JobCategoryRequest {

    @NotBlank(message = "分类名不能为空")
    private String categoryName;

    private Integer sortNo;
}