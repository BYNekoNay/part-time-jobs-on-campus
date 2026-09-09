package com.campus.workstudy.modules.reputation.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ReputationVO {

    private String targetType;
    private Long targetId;
    private String targetName;
    private BigDecimal currentScore;
    private List<ReputationRecordVO> records;
}