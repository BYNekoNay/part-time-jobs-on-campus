package com.campus.workstudy.modules.dispute.entity;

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
@TableName("work_dispute")
public class WorkDispute {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long employmentId;

    private String initiatorType;

    private Long initiatorId;

    private String disputeType;

    private String description;

    private String materialIds;

    private String status;

    private String partyStatement;

    private String mediationRecord;

    private Long certId;

    private Boolean depositFrozen;

    private BigDecimal frozenAmount;

    private String resolution;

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
