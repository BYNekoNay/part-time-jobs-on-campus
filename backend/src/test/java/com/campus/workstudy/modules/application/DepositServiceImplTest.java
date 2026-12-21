package com.campus.workstudy.modules.application;

import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.modules.application.entity.DepositRecord;
import com.campus.workstudy.modules.application.mapper.DepositConfigMapper;
import com.campus.workstudy.modules.application.mapper.DepositRecordMapper;
import com.campus.workstudy.modules.application.service.impl.DepositServiceImpl;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.notice.service.MessageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DepositServiceImplTest {

    private DepositRecordMapper recordMapper;
    private EmployerProfileMapper employerMapper;
    private DepositServiceImpl service;

    @BeforeEach
    void setUp() {
        recordMapper = mock(DepositRecordMapper.class);
        employerMapper = mock(EmployerProfileMapper.class);
        service = new DepositServiceImpl(recordMapper, mock(DepositConfigMapper.class), employerMapper, mock(MessageService.class));
        EmployerProfile employer = new EmployerProfile();
        employer.setId(10L);
        when(employerMapper.selectById(10L)).thenReturn(employer);
        when(recordMapper.selectCount(any())).thenReturn(0L);
    }

    private void latest(String available, String frozen) {
        DepositRecord latest = new DepositRecord();
        latest.setBalance(new BigDecimal(available));
        latest.setAvailableBalance(new BigDecimal(available));
        latest.setFrozenBalance(new BigDecimal(frozen));
        reset(recordMapper);
        when(recordMapper.selectCount(any())).thenReturn(0L);
        when(recordMapper.selectOne(any())).thenReturn(latest);
    }

    @Test
    void freezeMovesAvailableToFrozen() {
        latest("100.00", "10.00");
        service.adjust(1L, 10L, "FROZEN", new BigDecimal("30"), "DISPUTE_1_FREEZE", "冻结");
        ArgumentCaptor<DepositRecord> captor = ArgumentCaptor.forClass(DepositRecord.class);
        verify(recordMapper).insert(captor.capture());
        assertEquals(new BigDecimal("70.00"), captor.getValue().getAvailableBalance());
        assertEquals(new BigDecimal("40.00"), captor.getValue().getFrozenBalance());
    }

    @Test
    void deductOnlyFromFrozen() {
        latest("100.00", "20.00");
        assertThrows(BizException.class, () -> service.adjust(1L, 10L, "DEDUCTED", new BigDecimal("30"), "X", "扣"));
        service.adjust(1L, 10L, "DEDUCTED", new BigDecimal("20"), "X", "扣");
        ArgumentCaptor<DepositRecord> captor = ArgumentCaptor.forClass(DepositRecord.class);
        verify(recordMapper).insert(captor.capture());
        assertEquals(new BigDecimal("0.00"), captor.getValue().getFrozenBalance());
        assertEquals(new BigDecimal("100.00"), captor.getValue().getAvailableBalance());
    }

    @Test
    void duplicateRelateBizIsIdempotent() {
        DepositRecord latest = new DepositRecord();
        latest.setAvailableBalance(new BigDecimal("50.00"));
        latest.setFrozenBalance(BigDecimal.ZERO);
        when(recordMapper.selectOne(any())).thenReturn(latest);
        when(recordMapper.selectCount(any())).thenReturn(1L);
        service.adjust(1L, 10L, "UNFROZEN", new BigDecimal("5"), "DISPUTE_1_RELEASE", "解冻");
        verify(recordMapper, never()).insert(any(DepositRecord.class));
    }
}
