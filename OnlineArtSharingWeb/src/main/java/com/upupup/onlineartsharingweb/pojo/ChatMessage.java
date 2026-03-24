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
 * 私信消息表
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Getter
@Setter
@ToString
@TableName("chat_message")
public class ChatMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 消息ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 所属会话
     */
    @TableField("conversation_id")
    private Long conversationId;

    /**
     * 发送者
     */
    @TableField("sender_id")
    private Long senderId;

    /**
     * 接收者
     */
    @TableField("receiver_id")
    private Long receiverId;

    /**
     * 消息内容
     */
    @TableField("content")
    private String content;

    /**
     * 是否已读（0未读 / 1已读）
     */
    @TableField("is_read")
    private Byte isRead;

    /**
     * 发送时间
     */
    @TableField("send_time")
    private LocalDateTime sendTime;

    /**
     * 逻辑删除标记
     */
    @TableField("is_deleted")
    private Byte isDeleted;
}
