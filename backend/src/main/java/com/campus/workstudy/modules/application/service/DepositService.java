package com.campus.workstudy.modules.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.modules.application.entity.DepositConfig;
import com.campus.workstudy.modules.application.entity.DepositRecord;
import com.campus.workstudy.modules.job.entity.JobPosition;

import java.math.BigDecimal;
import java.util.List;

public interface DepositService {

    /**
     * 发岗时计算并缴纳保证金（需在调用方事务内）。
     *
     * @return 本次缴纳金额
     */
    BigDecimal payForJob(Long employerId, Long operatorUserId, JobPosition job);

    BigDecimal balanceOf(Long employerId);

    List<DepositRecord> listRecords(Long employerId, String recordType, Long page, Long size);

    Page<DepositRecord> pageRecords(Long employerId, String recordType, long page, long size);

    void adjust(Long adminUserId, Long employerId, String recordType, BigDecimal amount, String relateBiz, String remark);

    List<DepositConfig> listConfigs();

    void updateConfig(Long operatorId, DepositConfig config);
}