package com.campus.workstudy.modules.job.vo;

import lombok.Data;

@Data
public class JobFavoriteVO {

    private Long favoriteId;

    private Long jobId;

    private String jobName;

    private String unitName;

    private String workLocation;

    private String workTimeDesc;

    private java.math.BigDecimal salaryStandard;

    private String settlementType;

    private Integer recruitCount;

    private Integer hiredCount;

    private String status;
}