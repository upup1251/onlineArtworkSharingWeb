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
 * 举报记录表
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Getter
@Setter
@ToString
@TableName("report")
public class Report implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 举报记录ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 举报用户ID
     */
    @TableField("reporter_id")
    private Long reporterId;

    /**
     * 被举报对象ID
     */
    @TableField("target_id")
    private Long targetId;

    /**
     * 对象类型(1作品 / 2用户 / 3评论)
     */
    @TableField("target_type")
    private Byte targetType;

    /**
     * 举报理由分类(1色情/2广告/3侵权/4谩骂等)
     */
    @TableField("reason_type")
    private Byte reasonType;

    /**
     * 补充说明
     */
    @TableField("content")
    private String content;

    /**
     * 侵权举报时的权属说明或证据线索
     */
    @TableField("evidence_info")
    private String evidenceInfo;

    /**
     * 处理状态(0待处理 / 1已处理 / 2忽略)
     */
    @TableField("status")
    private Byte status;

    /**
     * 处理人ID
     */
    @TableField("admin_id")
    private Long adminId;

    /**
     * 管理员处理备注
     */
    @TableField("process_remark")
    private String processRemark;

    /**
     * 举报处理时间
     */
    @TableField("processed_time")
    private LocalDateTime processedTime;

    /**
     * 举报时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;
}
