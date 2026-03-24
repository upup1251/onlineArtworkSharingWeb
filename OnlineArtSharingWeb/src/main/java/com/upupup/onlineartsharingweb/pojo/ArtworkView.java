package com.upupup.onlineartsharingweb.pojo;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 作品浏览记录表
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Getter
@Setter
@ToString
@TableName("artwork_view")
public class ArtworkView implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 浏览用户
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 被浏览作品
     */
    @TableField("artwork_id")
    private Long artworkId;

    /**
     * 最近浏览时间
     */
    @TableField(value = "view_time",fill = FieldFill.UPDATE)
    private LocalDateTime viewTime;

    /**
     * 浏览次数（权重核心）
     */
    @TableField("view_count")
    private Integer viewCount;
}
