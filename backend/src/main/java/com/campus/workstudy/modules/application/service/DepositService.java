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

    /** 按单位信用等级计算岗位应缴保证金 */
    BigDecimal calcJobDeposit(Long employerId, JobPosition job);

    /** 可用保证金余额 */
    BigDecimal balanceOf(Long employerId);

    /** 冻结中保证金余额 */
    BigDecimal frozenOf(Long employerId);

    List<DepositRecord> listRecords(Long employerId, String recordType, Long page, Long size);

    Page<DepositRecord> pageRecords(Long employerId, String recordType, long page, long size);

    /**
     * 保证金账户变动：RECHARGE/FROZEN/UNFROZEN/DEDUCTED/REFUNDED。
     * 同一 (employerId, recordType, relateBiz) 重复调用幂等。
     */
    void adjust(Long adminUserId, Long employerId, String recordType, BigDecimal amount, String relateBiz, String remark);

    /** 管理员为单位充值保证金 */
    void recharge(Long adminUserId, Long employerId, BigDecimal amount, String relateBiz, String remark);

    List<DepositConfig> listConfigs();

    void updateConfig(Long operatorId, DepositConfig config);
}
