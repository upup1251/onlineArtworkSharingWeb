package com.upupup.onlineartsharingweb.controller;

import com.upupup.onlineartsharingweb.pojo.Report;
import com.upupup.onlineartsharingweb.service.impl.ReportServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 举报记录表 前端控制器
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@RestController
@RequestMapping("/reports")
public class ReportController {

    @Autowired
    ReportServiceImpl reportService;

    // 举报
    @PostMapping
    public Result<String> postResult(@RequestBody Report report){
        reportService.postReport(report);
        return Result.success("举报成功");
    }

    // 查询我的举报
    @GetMapping
    public Result<List<Report>> getMyReport(){
        return Result.success(reportService.getMyReports());
    }


}
