package com.campus.workstudy.modules.job.vo;

import com.campus.workstudy.modules.job.entity.JobPosition;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
public class JobVO extends JobPosition {

    private String categoryName;

    private String unitName;

    private Boolean favorite;

    private String applyStatus;
}