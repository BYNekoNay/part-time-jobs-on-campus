package com.campus.workstudy.modules.reputation.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ReputationRecordVO {

    private Long id;
    private String changeType;
    private BigDecimal changeScore;
    private BigDecimal score;
    private String reason;
    private LocalDateTime createTime;
}