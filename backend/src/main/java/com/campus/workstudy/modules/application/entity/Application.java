package com.campus.workstudy.modules.application.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("work_application")
public class Application {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long jobId;

    private Long studentId;

    private Long resumeId;

    private String applyReason;

    private String personalStrengths;

    private String freeTime;

    private String status;

    private String rejectReason;

    private LocalDateTime confirmDeadline;

    private LocalDateTime confirmTime;

    private LocalDateTime auditTime;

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
