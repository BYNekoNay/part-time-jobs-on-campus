package com.campus.workstudy.modules.application.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.application.entity.DepositConfig;
import com.campus.workstudy.modules.application.entity.DepositRecord;
import com.campus.workstudy.modules.application.mapper.DepositConfigMapper;
import com.campus.workstudy.modules.application.mapper.DepositRecordMapper;
import com.campus.workstudy.modules.application.service.DepositService;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.job.entity.JobPosition;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DepositServiceImpl implements DepositService {

    private static final String RECORD_PAID = "PAID";
    private static final String CONFIG_ACTIVE = "ACTIVE";

    private final DepositRecordMapper depositRecordMapper;
    private final DepositConfigMapper depositConfigMapper;
    private final EmployerProfileMapper employerProfileMapper;

    @Override
    public BigDecimal payForJob(Long employerId, Long operatorUserId, JobPosition job) {
        BigDecimal ratio = resolveRatio(employerId);
        BigDecimal amount = job.getSalaryStandard()
                .multiply(BigDecimal.valueOf(job.getRecruitCount()))
                .multiply(ratio)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        BigDecimal previousBalance = balanceOf(employerId);
        if (previousBalance.compareTo(amount) < 0) {
            throw new BizException(ResultCode.BIZ_ERROR, "可用保证金余额不足，无法发布岗位（需 " + amount + "，当前 " + previousBalance + "）");
        }
        BigDecimal newBalance = previousBalance.subtract(amount);

        DepositRecord record = new DepositRecord();
        record.setEmployerId(employerId);
        record.setJobId(job.getId());
        record.setRecordType(RECORD_PAID);
        record.setAmount(amount);
        record.setBalance(newBalance);
        record.setOperatorId(operatorUserId);
        record.setRemark("发岗保证金：" + job.getJobName());
        depositRecordMapper.insert(record);

        job.setDepositAmount(amount);
        return amount;
    }

    @Override
    public BigDecimal balanceOf(Long employerId) {
        DepositRecord latest = depositRecordMapper.selectOne(Wrappers.<DepositRecord>lambdaQuery()
                .eq(DepositRecord::getEmployerId, employerId)
                .orderByDesc(DepositRecord::getId)
                .last("LIMIT 1"));
        return latest == null ? BigDecimal.ZERO : latest.getBalance();
    }

    @Override
    public List<DepositRecord> listRecords(Long employerId, String recordType, Long page, Long size) {
        return pageRecords(employerId, recordType, page, size).getRecords();
    }

    @Override
    public Page<DepositRecord> pageRecords(Long employerId, String recordType, long page, long size) {
        LambdaQueryWrapper<DepositRecord> wrapper = Wrappers.<DepositRecord>lambdaQuery()
                .eq(employerId != null, DepositRecord::getEmployerId, employerId)
                .eq(StringUtils.hasText(recordType), DepositRecord::getRecordType, recordType)
                .orderByDesc(DepositRecord::getId);
        return depositRecordMapper.selectPage(new Page<>(page, size), wrapper);
    }

    @Override
    public void adjust(Long adminUserId, Long employerId, String recordType, BigDecimal amount, String relateBiz, String remark) {
        BigDecimal current = balanceOf(employerId);
        BigDecimal newBalance;
        switch (recordType) {
            case "FROZEN", "UNFROZEN" -> {
                if (amount.signum() < 0) {
                    throw new com.campus.workstudy.common.exception.BizException(
                            com.campus.workstudy.common.result.ResultCode.BAD_REQUEST, "冻结/解冻金额不能为负");
                }
                newBalance = current;
            }
            case "DEDUCTED", "REFUNDED" -> {
                if (amount.signum() <= 0) {
                    throw new com.campus.workstudy.common.exception.BizException(
                            com.campus.workstudy.common.result.ResultCode.BAD_REQUEST, "扣减/退还金额须大于0");
                }
                if (current.compareTo(amount) < 0) {
                    throw new com.campus.workstudy.common.exception.BizException(
                            com.campus.workstudy.common.result.ResultCode.BIZ_ERROR, "可用保证金余额不足");
                }
                newBalance = current.subtract(amount);
            }
            default -> throw new com.campus.workstudy.common.exception.BizException(
                    com.campus.workstudy.common.result.ResultCode.BAD_REQUEST, "不支持的保证金操作类型: " + recordType);
        }
        DepositRecord record = new DepositRecord();
        record.setEmployerId(employerId);
        record.setRecordType(recordType);
        record.setAmount(amount);
        record.setBalance(newBalance);
        record.setRelateBiz(relateBiz);
        record.setOperatorId(adminUserId);
        record.setRemark(remark);
        depositRecordMapper.insert(record);
    }

    @Override
    public List<DepositConfig> listConfigs() {
        return depositConfigMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<DepositConfig>()
                .orderByAsc(DepositConfig::getReputationLevel));
    }

    @Override
    public void updateConfig(Long operatorId, DepositConfig config) {
        if (config == null || config.getId() == null || config.getRatio() == null) {
            throw new com.campus.workstudy.common.exception.BizException(
                    com.campus.workstudy.common.result.ResultCode.BAD_REQUEST, "配置id与比例不能为空");
        }
        DepositConfig existing = depositConfigMapper.selectById(config.getId());
        if (existing == null) {
            throw new com.campus.workstudy.common.exception.BizException(
                    com.campus.workstudy.common.result.ResultCode.NOT_FOUND, "保证金配置不存在");
        }
        if (config.getRatio().signum() < 0) {
            throw new com.campus.workstudy.common.exception.BizException(
                    com.campus.workstudy.common.result.ResultCode.BAD_REQUEST, "比例不能为负");
        }
        DepositConfig update = new DepositConfig();
        update.setId(existing.getId());
        update.setRatio(config.getRatio());
        update.setStatus(existing.getStatus());
        depositConfigMapper.updateById(update);
    }

    private BigDecimal resolveRatio(Long employerId) {
        EmployerProfile employer = employerProfileMapper.selectById(employerId);
        if (employer == null || employer.getReputationLevel() == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "单位信誉等级未配置，无法计算保证金");
        }
        DepositConfig config = depositConfigMapper.selectOne(Wrappers.<DepositConfig>lambdaQuery()
                .eq(DepositConfig::getReputationLevel, employer.getReputationLevel())
                .eq(DepositConfig::getStatus, CONFIG_ACTIVE)
                .last("LIMIT 1"));
        if (config == null) {
            throw new BizException(ResultCode.SYSTEM_ERROR, "保证金比例配置缺失: " + employer.getReputationLevel());
        }
        return config.getRatio();
    }
}