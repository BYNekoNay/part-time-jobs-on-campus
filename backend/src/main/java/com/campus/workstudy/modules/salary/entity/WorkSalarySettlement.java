package com.campus.workstudy.modules.salary.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("work_salary_settlement")
public class WorkSalarySettlement {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long employmentId;

    private Long studentId;

    private Long employerId;

    private LocalDate periodStart;

    private LocalDate periodEnd;

    private BigDecimal workHours;

    private Integer shiftCount;

    private BigDecimal unitPrice;

    private BigDecimal grossAmount;

    private BigDecimal deductionAmount;

    private BigDecimal netAmount;

    private String deductionDetail;

    private String status;

    private Long voucherId;

    private String confirmStatus;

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
