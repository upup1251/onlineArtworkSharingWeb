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
 * 评论点赞表
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Getter
@Setter
@ToString
@TableName("comment_like")
public class CommentLike implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 记录唯一标识
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 点赞用户ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 被点赞评论ID
     */
    @TableField("comment_id")
    private Long commentId;

    /**
     * 点赞时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;
}
