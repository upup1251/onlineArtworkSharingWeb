package com.upupup.onlineartsharingweb.controller;

import com.upupup.onlineartsharingweb.dto.AdminDashboardDto;
import com.upupup.onlineartsharingweb.service.IAdminDashboardService;
import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/dashboard")
public class AdminDashboardController {

    private final IAdminDashboardService adminDashboardService;

/**
 * 作用：处理AdminDashboardController相关逻辑。
 * 输入：adminDashboardService。
 * 输出：public 类型结果。
 */
    public AdminDashboardController(IAdminDashboardService adminDashboardService) {
        this.adminDashboardService = adminDashboardService;
    }

/**
 * 作用：获取总览。
 * 输入：无。
 * 输出：统一结果对象。
 */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public Result<AdminDashboardDto> getDashboard() {
        return Result.success(adminDashboardService.getDashboard());
    }
}
