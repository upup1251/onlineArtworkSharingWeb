package com.upupup.onlineartsharingweb.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.upupup.onlineartsharingweb.dto.PageResult;
import com.upupup.onlineartsharingweb.dto.ReportAdminDto;
import com.upupup.onlineartsharingweb.pojo.Report;

import java.util.List;

/**
 * <p>
 * 举报记录表 服务类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
public interface IReportService extends IService<Report> {
    void postReport(Report report);

    PageResult<Report> getMyReports(long page, long pageSize);

    PageResult<ReportAdminDto> getReportsByStatus(Byte status, String keyword, Byte reasonType, long page, long pageSize);

    Long getPendingReportCount();

    void processReport(Long id, Byte status, Boolean rejectArtwork, Boolean deleteComment, Boolean banUser, String reason, String processRemark);

    void undoProcess(Long id);
}
