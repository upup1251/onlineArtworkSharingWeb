package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.upupup.onlineartsharingweb.controller.ReportController;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.except.BusinessException;
import com.upupup.onlineartsharingweb.pojo.Report;
import com.upupup.onlineartsharingweb.mapper.ReportMapper;
import com.upupup.onlineartsharingweb.service.IReportService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import com.upupup.onlineartsharingweb.utils.UserContext;
import org.apache.ibatis.builder.ResultMapResolver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 举报记录表 服务实现类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Service
public class ReportServiceImpl extends ServiceImpl<ReportMapper, Report> implements IReportService {

    @Autowired
    ReportMapper reportMapper;

    @Override
    public void postReport(Report report) {
        int changedLines = reportMapper.insert(report);
        if (changedLines == 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"举报失败");
        }
    }

    @Override
    public List<Report> getMyReports() {
        List<Report> reports = reportMapper.selectList(
                new LambdaQueryWrapper<Report>()
                        .eq(Report::getReporterId, UserContext.getUserID())
        );
        if (reports.isEmpty()){
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"未找到举报记录");
        }
        return reports;
    }
}
