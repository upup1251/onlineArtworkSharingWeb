package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.upupup.onlineartsharingweb.pojo.AuditLog;
import com.upupup.onlineartsharingweb.mapper.AuditLogMapper;
import com.upupup.onlineartsharingweb.service.IAuditLogService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 作品审核记录表 服务实现类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Service
public class AuditLogServiceImpl extends ServiceImpl<AuditLogMapper, AuditLog> implements IAuditLogService {

/**
 * 作用：获取最新按条件作品ID。
 * 输入：artworkId（作品ID）。
 * 输出：AuditLog 类型结果。
 */
    @Override
    public AuditLog getLatestByArtworkId(Long artworkId) {
        AuditLog auditLog = baseMapper.selectOne(
                new LambdaQueryWrapper<AuditLog>()
                        .eq(AuditLog::getArtworkId, artworkId)
                        .orderByDesc(AuditLog::getAuditTime)
                        .last("limit 1")
        );
        if (auditLog != null) {
            auditLog.setReason(ReportServiceImpl.sanitizeAuditReason(auditLog.getReason()));
        }
        return auditLog;
    }

/**
 * 作用：获取最新reasons按条件作品ID集合。
 * 输入：artworkIds。
 * 输出：映射结果。
 */
    @Override
    public Map<Long, String> getLatestReasonsByArtworkIds(List<Long> artworkIds) {
        if (artworkIds == null || artworkIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<AuditLog> logs = baseMapper.selectList(
                new LambdaQueryWrapper<AuditLog>()
                        .in(AuditLog::getArtworkId, artworkIds)
                        .select(AuditLog::getArtworkId, AuditLog::getReason, AuditLog::getAuditTime)
                        .orderByDesc(AuditLog::getAuditTime)
        );
        if (logs.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> result = new LinkedHashMap<>();
        for (AuditLog log : logs) {
            if (log == null || log.getArtworkId() == null || result.containsKey(log.getArtworkId())) {
                continue;
            }
            result.put(log.getArtworkId(), ReportServiceImpl.sanitizeAuditReason(log.getReason()));
        }
        return result;
    }
}
