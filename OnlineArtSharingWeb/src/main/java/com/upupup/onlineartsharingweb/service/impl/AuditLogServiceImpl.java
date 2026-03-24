package com.upupup.onlineartsharingweb.service.impl;

import com.upupup.onlineartsharingweb.pojo.AuditLog;
import com.upupup.onlineartsharingweb.mapper.AuditLogMapper;
import com.upupup.onlineartsharingweb.service.IAuditLogService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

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

}
