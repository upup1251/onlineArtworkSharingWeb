package com.upupup.onlineartsharingweb.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 作品审核记录表
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Getter
@Setter
@ToString
@TableName("audit_log")
public class AuditLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 审核记录ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 被审核作品ID
     */
    @TableField("artwork_id")
    private Long artworkId;

    /**
     * 审核管理员ID
     */
    @TableField("admin_id")
    private Long adminId;

    /**
     * 审核状态(0处理中 1通过 2驳回)
     */
    @TableField("status")
    private Byte status;

    /**
     * 驳回原因
     */
    @TableField("reason")
    private String reason;

    /**
     * 审核时间
     */
    @TableField("audit_time")
    private LocalDateTime auditTime;
}
