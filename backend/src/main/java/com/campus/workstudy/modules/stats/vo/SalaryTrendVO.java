package com.campus.workstudy.modules.stats.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalaryTrendVO {

    private String weekLabel;
    private BigDecimal amount;
}
