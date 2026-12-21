package com.campus.workstudy.modules.salary.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("work_salary_appeal")
public class WorkSalaryAppeal {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long settlementId;

    private Long studentId;

    private String appealType;

    private String reason;

    private String status;

    private String adminRemark;

    /** 申诉前的结算单状态（APPROVED / PAID），驳回时按原状态恢复 */
    private String prevStatus;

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
