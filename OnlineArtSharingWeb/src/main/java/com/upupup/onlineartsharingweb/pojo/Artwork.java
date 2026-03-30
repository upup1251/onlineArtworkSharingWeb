package com.upupup.onlineartsharingweb.pojo;

import com.baomidou.mybatisplus.annotation.*;
import com.upupup.onlineartsharingweb.dto.ArtworkDuplicateCandidateDto;
import com.upupup.onlineartsharingweb.enums.ArtworkStatus;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 作品表
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Getter
@Setter
@ToString
@TableName("artwork")
public class Artwork implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 作品唯一标识
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 作品标题
     */
    @TableField("title")
    private String title;

    /**
     * 作品描述
     */
    @TableField("description")
    private String description;

    /**
     * 作品类型（0单图 / 1画集 / 2视频）
     */
    @TableField("type")
    private Byte type;

    /**
     * 封面资源ID，指向 artwork_resource.id
     */
    @TableField("cover_resource_id")
    private Long coverResourceId;

    /**
     * 可见性（0公开 / 1私密 / 2粉丝可见）
     */
    @TableField("visibility")
    private Byte visibility;

    /**
     * 版权声明（0原创 / 1二创或临摹 / 2授权转载 / 3禁止商用）
     */
    @TableField("copyright_type")
    private Byte copyrightType;

    /**
     * 作者用户ID
     */
    @TableField("author_id")
    private Long authorId;

    /**
     * 作品分类ID
     */
    @TableField("category_id")
    private Long categoryId;

    /**
     * 审核状态（0待审 / 1通过 / 2驳回）
     */
    @TableField("status")
    private ArtworkStatus status;

    /**
     * 作品综合热度值（用于热门排行与推荐）
     */
    @TableField("hot_score")
    private Integer hotScore;

    /**
     * 浏览次数
     */
    @TableField("view_count")
    private Integer viewCount;

    /**
     * 点赞数量（冗余字段）
     */
    @TableField("like_count")
    private Integer likeCount;

    @TableField("favorite_count")
    private Integer favoriteCount;

    /**
     * 作品创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 作品更新时间
     */
    @TableField("update_time")
    private LocalDateTime updateTime;

    /**
     * 最近一次交互时间
     */
    @TableField("last_active_time")
    private LocalDateTime lastActiveTime;

    /**
     * 逻辑删除标记（0正常 / 1已删除）
     */
    @TableField("is_deleted")
    @TableLogic
    private Byte isDeleted;

    @TableField(exist = false)
    private String recommendReason;

    @TableField(exist = false)
    private Integer duplicateCandidateCount;

    @TableField(exist = false)
    private String duplicateCandidateSummary;

    @TableField(exist = false)
    private List<ArtworkDuplicateCandidateDto> duplicateCandidates;

    @TableField(exist = false)
    private Boolean reportRemoved;

    @TableField(exist = false)
    private Double coverAspectRatio;
}
