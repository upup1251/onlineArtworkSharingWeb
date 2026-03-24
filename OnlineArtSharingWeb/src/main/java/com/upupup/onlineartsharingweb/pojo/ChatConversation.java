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
 * 私信会话表
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Getter
@Setter
@ToString
@TableName("chat_conversation")
public class ChatConversation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 会话ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户A（较小ID）
     */
    @TableField("user1_id")
    private Long user1Id;

    /**
     * 用户B（较大ID）
     */
    @TableField("user2_id")
    private Long user2Id;

    /**
     * 最近一条消息摘要
     */
    @TableField("last_message")
    private String lastMessage;

    /**
     * 最近消息时间
     */
    @TableField("last_message_time")
    private LocalDateTime lastMessageTime;

    /**
     * 用户A未读数
     */
    @TableField("user1_unread")
    private Integer user1Unread;

    /**
     * 用户B未读数
     */
    @TableField("user2_unread")
    private Integer user2Unread;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;
}
