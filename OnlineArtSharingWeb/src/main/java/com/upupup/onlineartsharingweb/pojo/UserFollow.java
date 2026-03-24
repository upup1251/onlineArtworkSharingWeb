package com.upupup.onlineartsharingweb.pojo;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 用户关注表
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Data
@TableName("user_follow")
public class UserFollow implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 关注记录唯一标识
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 关注者用户ID
     */
    @TableField("follower_id")
    private Long followerId;

    /**
     * 被关注用户ID
     */
    @TableField("followed_id")
    private Long followedId;

    /**
     * 关注时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

}
