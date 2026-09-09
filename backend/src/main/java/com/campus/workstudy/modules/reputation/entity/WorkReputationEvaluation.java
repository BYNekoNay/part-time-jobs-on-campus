package com.campus.workstudy.modules.reputation.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("work_reputation_evaluation")
public class WorkReputationEvaluation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long employmentId;

    private String evaluatorType;

    private Long evaluatorId;

    private Long targetId;

    private Integer dimWorkArrange;

    private Integer dimSalaryTimely;

    private Integer dimEnvironment;

    private Integer dimCommunication;

    private Integer dimAttitude;

    private Integer dimAttendance;

    private Integer dimQuality;

    private String content;

    private String status;

    private String invalidReason;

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