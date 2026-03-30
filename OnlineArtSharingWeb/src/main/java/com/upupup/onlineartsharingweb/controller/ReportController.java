package com.upupup.onlineartsharingweb.controller;

import com.upupup.onlineartsharingweb.dto.ReportAdminDto;
import com.upupup.onlineartsharingweb.dto.PageResult;
import com.upupup.onlineartsharingweb.dto.ReportProcessRequest;
import com.upupup.onlineartsharingweb.pojo.Report;
import com.upupup.onlineartsharingweb.service.IReportService;
import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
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
    IReportService reportService;

    // 举报
/**
 * 作用：提交result。
 * 输入：report。
 * 输出：统一结果对象。
 */
    @PostMapping
    public Result<String> postResult(@RequestBody Report report){
        reportService.postReport(report);
        return Result.success("举报成功");
    }

    // 查询我的举报
    @GetMapping
    public Result<PageResult<Report>> getMyReport(@RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "20") long pageSize){
        return Result.success(reportService.getMyReports(page, pageSize));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin")
    public Result<PageResult<ReportAdminDto>> getReportsByStatus(@RequestParam Byte status,
                                                                 @RequestParam(required = false) String keyword,
                                                                 @RequestParam(required = false) Byte reasonType,
                                                                 @RequestParam(defaultValue = "1") long page,
                                                                 @RequestParam(defaultValue = "20") long pageSize) {
        return Result.success(reportService.getReportsByStatus(status, keyword, reasonType, page, pageSize));
    }

/**
 * 作用：获取待处理举报数量。
 * 输入：无。
 * 输出：统一结果对象。
 */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/pending/count")
    public Result<Long> getPendingReportCount() {
        return Result.success(reportService.getPendingReportCount());
    }

/**
 * 作用：处理processReport相关逻辑。
 * 输入：id（主键ID）；request（请求体）。
 * 输出：统一结果对象。
 */
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/process")
    public Result<String> processReport(@PathVariable Long id, @RequestBody ReportProcessRequest request) {
        reportService.processReport(
                id,
                request.getStatus(),
                request.getRejectArtwork(),
                request.getDeleteComment(),
                request.getBanUser(),
                request.getReason(),
                request.getProcessRemark()
        );
        return Result.success("处理成功");
    }

/**
 * 作用：撤销process。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/undo")
    public Result<String> undoProcess(@PathVariable Long id) {
        reportService.undoProcess(id);
        return Result.success("已撤销处理");
    }

}
