package com.campus.workstudy.modules.salary;

import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.modules.application.entity.Employment;
import com.campus.workstudy.modules.application.mapper.EmploymentMapper;
import com.campus.workstudy.modules.attendance.entity.WorkWorkhour;
import com.campus.workstudy.modules.attendance.mapper.WorkWorkhourMapper;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.auth.mapper.StudentProfileMapper;
import com.campus.workstudy.modules.auth.mapper.UserMapper;
import com.campus.workstudy.modules.job.entity.JobPosition;
import com.campus.workstudy.modules.job.mapper.JobPositionMapper;
import com.campus.workstudy.modules.notice.service.MessageService;
import com.campus.workstudy.modules.salary.dto.SalaryAuditRequest;
import com.campus.workstudy.modules.salary.dto.SalaryAppealAuditRequest;
import com.campus.workstudy.modules.salary.dto.SalaryCreateRequest;
import com.campus.workstudy.modules.salary.entity.WorkSalaryAppeal;
import com.campus.workstudy.modules.salary.entity.WorkSalarySettlement;
import com.campus.workstudy.modules.salary.mapper.WorkSalaryAppealMapper;
import com.campus.workstudy.modules.salary.mapper.WorkSalarySettlementMapper;
import com.campus.workstudy.modules.salary.service.impl.SalaryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SalaryServiceImplTest {

    private WorkSalarySettlementMapper settlementMapper;
    private WorkWorkhourMapper workhourMapper;
    private EmploymentMapper employmentMapper;
    private JobPositionMapper jobPositionMapper;
    private EmployerProfileMapper employerProfileMapper;
    private SalaryServiceImpl service;
    private WorkSalaryAppealMapper appealMapper;
    private WorkSalarySettlementMapper settlementMapperRef;

    @org.junit.jupiter.api.BeforeAll
    static void initTableInfo() {
        com.baomidou.mybatisplus.core.MybatisConfiguration cfg = new com.baomidou.mybatisplus.core.MybatisConfiguration();
        org.apache.ibatis.builder.MapperBuilderAssistant assistant = new org.apache.ibatis.builder.MapperBuilderAssistant(cfg, "");
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(assistant, WorkSalarySettlement.class);
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(assistant, WorkSalaryAppeal.class);
    }

    @BeforeEach
    void setUp() {
        settlementMapper = mock(WorkSalarySettlementMapper.class);
        settlementMapperRef = settlementMapper;
        appealMapper = mock(WorkSalaryAppealMapper.class);
        workhourMapper = mock(WorkWorkhourMapper.class);
        employmentMapper = mock(EmploymentMapper.class);
        jobPositionMapper = mock(JobPositionMapper.class);
        employerProfileMapper = mock(EmployerProfileMapper.class);
        service = new SalaryServiceImpl(settlementMapper, appealMapper, workhourMapper,
                employmentMapper, jobPositionMapper, mock(StudentProfileMapper.class), employerProfileMapper,
                mock(MessageService.class), mock(UserMapper.class));

        EmployerProfile employer = new EmployerProfile();
        employer.setId(10L);
        when(employerProfileMapper.selectOne(any())).thenReturn(employer);

        Employment employment = new Employment();
        employment.setId(20L);
        employment.setJobId(30L);
        employment.setEmployerId(10L);
        employment.setStudentId(40L);
        employment.setSalaryStandard(new BigDecimal("100.00"));
        when(employmentMapper.selectById(20L)).thenReturn(employment);

        JobPosition job = new JobPosition();
        job.setId(30L);
        job.setSettlementType("PER_SHIFT");
        job.setJobName("图书整理");
        when(jobPositionMapper.selectById(30L)).thenReturn(job);

        when(settlementMapper.selectList(any())).thenReturn(List.of());

        WorkWorkhour d1 = day(LocalDate.of(2026, 12, 1), "2.00");
        WorkWorkhour d2 = day(LocalDate.of(2026, 12, 2), "3.00");
        WorkWorkhour d3 = day(LocalDate.of(2026, 12, 3), "0.00");
        when(workhourMapper.selectList(any())).thenReturn(List.of(d1, d2, d3));
        when(settlementMapper.insert(any(WorkSalarySettlement.class))).thenAnswer(inv -> {
            WorkSalarySettlement s = inv.getArgument(0);
            s.setId(99L);
            return 1;
        });
    }

    private WorkWorkhour day(LocalDate date, String hours) {
        WorkWorkhour w = new WorkWorkhour();
        w.setEmploymentId(20L);
        w.setStatPeriod("DAY");
        w.setPeriodStart(date);
        w.setPeriodEnd(date);
        w.setWorkHours(new BigDecimal(hours));
        w.setConfirmStatus("CONFIRMED");
        return w;
    }

    private SalaryCreateRequest req(String deduction, String detail) {
        SalaryCreateRequest r = new SalaryCreateRequest();
        r.setEmploymentId(20L);
        r.setPeriodStart(LocalDate.of(2026, 12, 1));
        r.setPeriodEnd(LocalDate.of(2026, 12, 5));
        r.setDeductionAmount(new BigDecimal(deduction));
        r.setDeductionDetail(detail);
        return r;
    }

    @Test
    void perShiftSettlementCountsShiftsNotHours() {
        Long id = service.create(1L, req("0", "无"));
        assertEquals(99L, id);
        ArgumentCaptor<WorkSalarySettlement> captor = ArgumentCaptor.forClass(WorkSalarySettlement.class);
        verify(settlementMapper).insert(captor.capture());
        WorkSalarySettlement saved = captor.getValue();
        assertEquals(2, saved.getShiftCount());
        assertEquals(new BigDecimal("200.00"), saved.getGrossAmount());
        assertEquals("PENDING_SUBMIT", saved.getStatus());
    }

    @Test
    void deductionGreaterThanGrossIsRejected() {
        assertThrows(BizException.class, () -> service.create(1L, req("250", "迟到扣款")));
        verify(settlementMapper, never()).insert(any(WorkSalarySettlement.class));
    }

    @Test
    void appealRejectRestoresRecordedPaidStatus() {
        WorkSalarySettlement st = new WorkSalarySettlement();
        st.setId(99L);
        st.setStudentId(40L);
        st.setEmploymentId(20L);
        st.setStatus("DISPUTING");
        st.setConfirmStatus("UNCONFIRMED");
        st.setNetAmount(new BigDecimal("200.00"));
        when(settlementMapper.selectById(99L)).thenReturn(st);
        WorkSalaryAppeal appeal = new WorkSalaryAppeal();
        appeal.setId(7L);
        appeal.setSettlementId(99L);
        appeal.setStudentId(40L);
        appeal.setStatus("PENDING_REVIEW");
        appeal.setPrevStatus("PAID");
        when(appealMapper.selectById(7L)).thenReturn(appeal);
        when(appealMapper.update(any(), any())).thenReturn(1);
        when(settlementMapper.update(any(), any())).thenReturn(1);

        SalaryAppealAuditRequest req = new SalaryAppealAuditRequest();
        req.setApproved(false);
        req.setAdminRemark("复核无误");
        service.auditAppeal(1L, 7L, req);

        ArgumentCaptor<com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<WorkSalarySettlement>> captor =
                ArgumentCaptor.forClass(com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper.class);
        verify(settlementMapper).update(any(), captor.capture());
        assertTrue(captor.getValue().getParamNameValuePairs().values().contains("PAID"));
        assertFalse(captor.getValue().getParamNameValuePairs().values().contains("APPROVED"));
    }

    @Test
    void payAgainAfterPaidIsRejectedByConditionalUpdate() {
        WorkSalarySettlement st = new WorkSalarySettlement();
        st.setId(99L);
        st.setEmploymentId(20L);
        st.setStudentId(40L);
        st.setStatus("APPROVED");
        st.setNetAmount(new BigDecimal("200.00"));
        when(settlementMapper.selectById(99L)).thenReturn(st);
        when(settlementMapper.update(any(), any())).thenReturn(0);
        com.campus.workstudy.modules.salary.dto.SalaryPayRequest req =
                new com.campus.workstudy.modules.salary.dto.SalaryPayRequest();
        req.setVoucherId(5L);
        assertThrows(BizException.class, () -> service.pay(1L, 99L, req));
    }
    @Test
    void deductionWithoutDetailIsRejected() {
        assertThrows(BizException.class, () -> service.create(1L, req("10", "无")));
    }
}
