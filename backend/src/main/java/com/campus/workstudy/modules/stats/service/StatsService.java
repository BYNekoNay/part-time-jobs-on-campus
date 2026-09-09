package com.campus.workstudy.modules.stats.service;

import com.campus.workstudy.modules.stats.vo.EmployerStatsVO;
import com.campus.workstudy.modules.stats.vo.OverviewVO;

public interface StatsService {

    OverviewVO overview(Long userId);

    EmployerStatsVO employerStats(Long userId);
}