package com.campus.workstudy.modules.auth.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("employer_profile")
public class EmployerProfile {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String unitName;

    private String unitType;

    private String category;

    private String contactName;

    private String contactPhone;

    private String qualificationIds;

    private String status;

    private String rejectReason;

    private String reputationLevel;

    private BigDecimal reputationScore;

    private LocalDateTime auditTime;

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
