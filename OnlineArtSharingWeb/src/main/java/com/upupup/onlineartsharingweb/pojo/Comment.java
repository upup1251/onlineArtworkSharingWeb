package com.upupup.onlineartsharingweb.pojo;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 作品评论表（支持楼中楼和点赞统计）
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Getter
@Setter
@ToString
@TableName("comment")
public class Comment implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 评论唯一标识
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 所属作品ID
     */
    @TableField("artwork_id")
    private Long artworkId;

    /**
     * 评论用户ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 评论内容
     */
    @TableField("content")
    private String content;

    /**
     * 父评论ID（0表示一级评论）
     */
    @TableField("parent_id")
    private Long parentId;

    /**
     * 根评论ID（用于楼中楼展示）
     */
    @TableField("root_id")
    private Long rootId;

    /**
     * 该条评论的点赞统计（冗余字段）
     */
    @TableField("like_count")
    private Integer likeCount;

    /**
     * 评论时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 回复数量（冗余字段）
     */
    @TableField("reply_count")
    private Integer replyCount;

    /**
     * 逻辑删除标记（0正常 / 1已删除）
     */
    @TableField("is_deleted")
    @TableLogic
    private Byte isDeleted;
}
