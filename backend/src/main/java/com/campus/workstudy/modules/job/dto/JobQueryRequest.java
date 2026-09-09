package com.campus.workstudy.modules.job.dto;

import lombok.Data;

@Data
public class JobQueryRequest {

    private String keyword;

    private Long categoryId;

    private String settlementType;

    private String status;

    private Long employerId;

    private String sortBy;

    private String sortDir;

    private Long page = 1L;

    private Long size = 10L;
}