package com.campus.workstudy.modules.auth.admin.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class EmployerAdminVO {

    private Long id;
    private Long userId;
    private String unitName;
    private String unitType;
    private String category;
    private String contactName;
    private String contactPhone;
    private String status;
    private String rejectReason;
    private String reputationLevel;
    private BigDecimal reputationScore;
    private LocalDateTime createTime;
}