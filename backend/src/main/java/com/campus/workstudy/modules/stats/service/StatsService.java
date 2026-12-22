package com.campus.workstudy.modules.stats.service;

import com.campus.workstudy.modules.stats.vo.EmployerStatsVO;
import com.campus.workstudy.modules.stats.vo.JobDistributionVO;
import com.campus.workstudy.modules.stats.vo.OverviewVO;
import com.campus.workstudy.modules.stats.vo.SalaryTrendVO;

import java.util.List;

public interface StatsService {

    OverviewVO overview(Long userId);

    EmployerStatsVO employerStats(Long userId);

    List<JobDistributionVO> jobDistribution(Long userId, String userType);

    List<SalaryTrendVO> salaryTrend(Long userId, String userType, int weeks);
}