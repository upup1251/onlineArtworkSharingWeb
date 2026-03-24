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
 * 系统通知表
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Getter
@Setter
@ToString
@TableName("notification")
public class Notification implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 通知唯一标识
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 接收者用户ID
     */
    @TableField("receiver_id")
    private Long receiverId;

    /**
     * 发送者ID（0表示系统通知）
     */
    @TableField("sender_id")
    private Long senderId;

    /**
     * 类型（1点赞 / 2收藏 / 3评论 / 4关注 / 5公告）
     */
    @TableField("action_type")
    private Byte actionType;

    /**
     * 通知标题
     */
    @TableField("title")
    private String title;

    /**
     * 通知正文内容
     */
    @TableField("content")
    private String content;

    /**
     * 关联对象类型（1作品 / 2评论 / 3用户 / 4系统）
     */
    @TableField("target_type")
    private Byte targetType;

    /**
     * 关联对象ID
     */
    @TableField("target_id")
    private Long targetId;

    /**
     * 是否已读
     */
    @TableField("is_read")
    private Byte isRead;

    /**
     * 通知生成时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;
}
