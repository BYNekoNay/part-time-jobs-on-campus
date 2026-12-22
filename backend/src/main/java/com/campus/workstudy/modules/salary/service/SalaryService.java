package com.campus.workstudy.modules.salary.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.modules.salary.dto.SalaryAppealAuditRequest;
import com.campus.workstudy.modules.salary.dto.SalaryAppealRequest;
import com.campus.workstudy.modules.salary.dto.SalaryAuditRequest;
import com.campus.workstudy.modules.salary.dto.SalaryCreateRequest;
import com.campus.workstudy.modules.salary.dto.SalaryPayRequest;
import com.campus.workstudy.modules.salary.vo.SalaryAppealVO;
import com.campus.workstudy.modules.salary.vo.SalarySettlementVO;

import java.time.LocalDate;

public interface SalaryService {

    Long create(Long userId, SalaryCreateRequest request);

    void submit(Long userId, Long settlementId);

    void audit(Long userId, Long settlementId, SalaryAuditRequest request);

    void pay(Long userId, Long settlementId, SalaryPayRequest request);

    void confirm(Long userId, Long settlementId);

    Long appeal(Long userId, Long settlementId, SalaryAppealRequest request);

    Page<SalarySettlementVO> page(Long userId, String userType, String status, LocalDate start, LocalDate end,
                                  Long page, Long size);

    Page<SalaryAppealVO> pageAppeals(Long userId, String userType, String status, Long page, Long size);

    void auditAppeal(Long userId, Long appealId, SalaryAppealAuditRequest request);

    String exportCsv(Long userId, String userType, String status, LocalDate start, LocalDate end);
}