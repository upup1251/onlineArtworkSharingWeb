package com.upupup.onlineartsharingweb.service;

import com.upupup.onlineartsharingweb.pojo.AuditLog;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 作品审核记录表 服务类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
public interface IAuditLogService extends IService<AuditLog> {
    AuditLog getLatestByArtworkId(Long artworkId);

    Map<Long, String> getLatestReasonsByArtworkIds(List<Long> artworkIds);
}
