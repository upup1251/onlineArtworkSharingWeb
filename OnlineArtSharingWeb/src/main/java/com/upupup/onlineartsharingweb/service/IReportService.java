package com.upupup.onlineartsharingweb.service;

import com.upupup.onlineartsharingweb.controller.ReportController;
import com.upupup.onlineartsharingweb.pojo.Report;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.web.bind.annotation.PostMapping;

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
    List<Report> getMyReports();
}
