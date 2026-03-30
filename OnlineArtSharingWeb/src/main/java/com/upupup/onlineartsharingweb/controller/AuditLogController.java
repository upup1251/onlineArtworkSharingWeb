package com.upupup.onlineartsharingweb.controller;

import com.upupup.onlineartsharingweb.pojo.AuditLog;
import com.upupup.onlineartsharingweb.service.IAuditLogService;
import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 作品审核记录表 前端控制器
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@RestController
@RequestMapping("/auditLog")
public class AuditLogController {

    @Autowired
    private IAuditLogService auditLogService;

/**
 * 作用：获取最新审核记录按条件作品ID。
 * 输入：artworkId（作品ID）。
 * 输出：统一结果对象。
 */
    @GetMapping("/artwork/{artworkId}/latest")
    public Result<AuditLog> getLatestAuditLogByArtworkId(@PathVariable Long artworkId) {
        return Result.success(auditLogService.getLatestByArtworkId(artworkId));
    }

/**
 * 作用：获取最新审核reasons按条件作品ID集合。
 * 输入：artworkIds。
 * 输出：统一结果对象。
 */
    @GetMapping("/artwork/latest/batch")
    public Result<Map<Long, String>> getLatestAuditReasonsByArtworkIds(@RequestParam List<Long> artworkIds) {
        return Result.success(auditLogService.getLatestReasonsByArtworkIds(artworkIds));
    }
}
