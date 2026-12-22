package com.campus.workstudy.modules.job.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("work_job_position")
public class JobPosition {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long employerId;

    private Long categoryId;

    private String jobName;

    private String jobType;

    private String workContent;

    private String workLocation;

    private String workTimeDesc;

    private Integer recruitCount;

    private Integer hiredCount;

    private BigDecimal salaryStandard;

    private String settlementType;

    private String requirements;

    private String suitableMajor;

    private String skillTags;

    private String workIntensity;

    private String envDescription;

    private String genderNote;

    private BigDecimal depositAmount;

    private String status;

    private String rejectReason;

    @Version
    private Integer version;

    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
