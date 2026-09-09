package com.campus.workstudy.modules.job.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class JobCreateRequest {

    @NotNull(message = "岗位分类不能为空")
    private Long categoryId;

    @NotBlank(message = "岗位名称不能为空")
    private String jobName;

    private String jobType;

    @NotBlank(message = "工作内容不能为空")
    private String workContent;

    @NotBlank(message = "工作地点不能为空")
    private String workLocation;

    @NotBlank(message = "工作时间说明不能为空")
    private String workTimeDesc;

    @NotNull(message = "招聘人数不能为空")
    @Positive(message = "招聘人数必须大于0")
    private Integer recruitCount;

    @NotNull(message = "工资标准不能为空")
    @DecimalMin(value = "0.01", message = "工资标准必须大于0")
    private BigDecimal salaryStandard;

    @NotBlank(message = "结算方式不能为空")
    private String settlementType;

    private String requirements;

    private String suitableMajor;

    private String skillTags;

    private String workIntensity;

    private String envDescription;

    private String genderNote;
}