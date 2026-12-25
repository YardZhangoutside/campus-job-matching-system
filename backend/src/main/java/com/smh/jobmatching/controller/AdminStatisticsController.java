package com.smh.jobmatching.controller;

import com.smh.jobmatching.common.Result;
import com.smh.jobmatching.service.StatisticsService;
import com.smh.jobmatching.vo.AdminStatisticsVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员数据统计接口。
 */
@RestController
@RequestMapping("/api/admin/statistics")
@PreAuthorize("hasRole('ADMIN')")
public class AdminStatisticsController {

    private final StatisticsService statisticsService;

    public AdminStatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping("/overview")
    public Result<AdminStatisticsVO> getOverview() {
        return Result.success(statisticsService.getOverview());
    }
}
