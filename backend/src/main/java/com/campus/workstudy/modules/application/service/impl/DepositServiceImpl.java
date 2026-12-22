package com.campus.workstudy.modules.application.service.impl;

import com.campus.workstudy.common.util.PageUtil;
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
import com.campus.workstudy.modules.notice.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DepositServiceImpl implements DepositService {

    private static final String RECORD_PAID = "PAID";
    private static final String RECORD_RECHARGE = "RECHARGE";
    private static final String RECORD_FROZEN = "FROZEN";
    private static final String RECORD_UNFROZEN = "UNFROZEN";
    private static final String RECORD_DEDUCTED = "DEDUCTED";
    private static final String RECORD_REFUNDED = "REFUNDED";
    private static final String CONFIG_ACTIVE = "ACTIVE";

    private final DepositRecordMapper depositRecordMapper;
    private final DepositConfigMapper depositConfigMapper;
    private final EmployerProfileMapper employerProfileMapper;
    private final MessageService messageService;

    @Override
    public BigDecimal payForJob(Long employerId, Long operatorUserId, JobPosition job) {
        BigDecimal amount = calcJobDeposit(employerId, job);
        adjust(operatorUserId, employerId, RECORD_PAID, amount,
                "JOB_PUBLISH_" + job.getId(), "发岗保证金：" + job.getJobName());
        job.setDepositAmount(amount);
        return amount;
    }

    @Override
    public BigDecimal calcJobDeposit(Long employerId, JobPosition job) {
        BigDecimal ratio = resolveRatio(employerId);
        return job.getSalaryStandard()
                .multiply(BigDecimal.valueOf(job.getRecruitCount()))
                .multiply(ratio)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal balanceOf(Long employerId) {
        DepositRecord latest = latestRecord(employerId);
        return latest == null ? BigDecimal.ZERO : availableOf(latest);
    }

    @Override
    public BigDecimal frozenOf(Long employerId) {
        DepositRecord latest = latestRecord(employerId);
        return latest == null ? BigDecimal.ZERO : frozenOf(latest);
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
        return depositRecordMapper.selectPage(PageUtil.of(page, size), wrapper);
    }

    @Override
    public void adjust(Long adminUserId, Long employerId, String recordType, BigDecimal amount, String relateBiz, String remark) {
        synchronized (("deposit:" + employerId).intern()) {
            doAdjust(adminUserId, employerId, recordType, amount, relateBiz, remark);
        }
    }

    private void doAdjust(Long adminUserId, Long employerId, String recordType, BigDecimal amount, String relateBiz, String remark) {
        if (employerId == null || employerProfileMapper.selectById(employerId) == null) {
            throw new BizException(ResultCode.NOT_FOUND, "单位档案不存在");
        }
        if (amount == null) {
            throw new BizException(ResultCode.BAD_REQUEST, "金额不能为空");
        }
        if (!StringUtils.hasText(relateBiz)) {
            throw new BizException(ResultCode.BAD_REQUEST, "业务流水号 relateBiz 不能为空，用于防止重复入账");
        }
        amount = amount.setScale(2, RoundingMode.HALF_UP);
        // 幂等：同一业务流水号 + 同一类型只入账一次
        Long dup = depositRecordMapper.selectCount(Wrappers.<DepositRecord>lambdaQuery()
                .eq(DepositRecord::getEmployerId, employerId)
                .eq(DepositRecord::getRecordType, recordType)
                .eq(DepositRecord::getRelateBiz, relateBiz));
        if (dup > 0) {
            return;
        }
        if (amount.signum() <= 0) {
            throw new BizException(ResultCode.BAD_REQUEST, "金额必须大于 0");
        }
        BigDecimal available = balanceOf(employerId);
        BigDecimal frozen = frozenOf(employerId);
        BigDecimal newAvailable;
        BigDecimal newFrozen;
        switch (recordType) {
            case RECORD_RECHARGE -> {
                newAvailable = available.add(amount);
                newFrozen = frozen;
            }
            case RECORD_FROZEN -> {
                if (available.compareTo(amount) < 0) {
                    throw new BizException(ResultCode.BIZ_ERROR, "可用保证金不足，无法冻结（可用 " + available + "）");
                }
                newAvailable = available.subtract(amount);
                newFrozen = frozen.add(amount);
            }
            case RECORD_UNFROZEN -> {
                if (frozen.compareTo(amount) < 0) {
                    throw new BizException(ResultCode.BIZ_ERROR, "冻结保证金不足，无法解冻（冻结 " + frozen + "）");
                }
                newFrozen = frozen.subtract(amount);
                newAvailable = available.add(amount);
            }
            case RECORD_DEDUCTED -> {
                if (frozen.compareTo(amount) < 0) {
                    throw new BizException(ResultCode.BIZ_ERROR, "冻结保证金不足，无法扣除（冻结 " + frozen + "）");
                }
                newFrozen = frozen.subtract(amount);
                newAvailable = available;
            }
            case RECORD_PAID -> {
                // 发岗/补缴保证金：从可用余额中扣减
                if (available.compareTo(amount) < 0) {
                    throw new BizException(ResultCode.BIZ_ERROR, "可用保证金余额不足（需 " + amount + "，当前可用 " + available + "）");
                }
                newAvailable = available.subtract(amount);
                newFrozen = frozen;
            }
            case RECORD_REFUNDED -> {
                // 退还保证金：若存在冻结金额则从冻结转入可用，否则退回岗位保证金到可用账户
                if (frozen.compareTo(amount) >= 0) {
                    newFrozen = frozen.subtract(amount);
                    newAvailable = available.add(amount);
                } else {
                    newAvailable = available.add(amount);
                    newFrozen = frozen;
                }
            }
            default -> throw new BizException(ResultCode.BAD_REQUEST, "不支持的保证金操作类型: " + recordType);
        }
        try {
            insertRecord(employerId, null, recordType, amount, newAvailable, newFrozen, relateBiz, adminUserId, remark);
        } catch (DuplicateKeyException e) {
            // 并发同业务号入账：唯一键兜底，视为幂等成功
            return;
        }
        if (messageService != null) {
            messageService.notifyEmployer(employerId, "DEPOSIT", "保证金账户变动",
                    "保证金" + recordType + " ¥" + amount + "，当前可用 ¥" + newAvailable + "，冻结 ¥" + newFrozen + "。", null);
        }
    }

    @Override
    public void recharge(Long adminUserId, Long employerId, BigDecimal amount, String relateBiz, String remark) {
        adjust(adminUserId, employerId, RECORD_RECHARGE, amount, relateBiz,
                StringUtils.hasText(remark) ? remark : "保证金充值");
    }

    @Override
    public List<DepositConfig> listConfigs() {
        return depositConfigMapper.selectList(new LambdaQueryWrapper<DepositConfig>()
                .orderByAsc(DepositConfig::getReputationLevel));
    }

    @Override
    public void updateConfig(Long operatorId, DepositConfig config) {
        if (config == null || config.getId() == null || config.getRatio() == null) {
            throw new BizException(ResultCode.BAD_REQUEST, "配置id与比例不能为空");
        }
        DepositConfig existing = depositConfigMapper.selectById(config.getId());
        if (existing == null) {
            throw new BizException(ResultCode.NOT_FOUND, "保证金配置不存在");
        }
        if (config.getRatio().signum() < 0) {
            throw new BizException(ResultCode.BAD_REQUEST, "比例不能为负");
        }
        DepositConfig update = new DepositConfig();
        update.setId(existing.getId());
        update.setRatio(config.getRatio());
        update.setStatus(existing.getStatus());
        depositConfigMapper.updateById(update);
    }

    private DepositRecord latestRecord(Long employerId) {
        return depositRecordMapper.selectOne(Wrappers.<DepositRecord>lambdaQuery()
                .eq(DepositRecord::getEmployerId, employerId)
                .orderByDesc(DepositRecord::getId)
                .last("LIMIT 1"));
    }

    private BigDecimal availableOf(DepositRecord record) {
        if (record.getAvailableBalance() != null) {
            return record.getAvailableBalance();
        }
        return record.getBalance() == null ? BigDecimal.ZERO : record.getBalance();
    }

    private BigDecimal frozenOf(DepositRecord record) {
        return record.getFrozenBalance() == null ? BigDecimal.ZERO : record.getFrozenBalance();
    }

    private void insertRecord(Long employerId, Long jobId, String recordType, BigDecimal amount,
                              BigDecimal available, BigDecimal frozen, String relateBiz, Long operatorId, String remark) {
        DepositRecord record = new DepositRecord();
        record.setEmployerId(employerId);
        record.setJobId(jobId);
        record.setRecordType(recordType);
        record.setAmount(amount);
        record.setBalance(available);
        record.setAvailableBalance(available);
        record.setFrozenBalance(frozen);
        record.setRelateBiz(relateBiz);
        record.setOperatorId(operatorId);
        record.setRemark(remark);
        depositRecordMapper.insert(record);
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