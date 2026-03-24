package com.upupup.onlineartsharingweb.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评论 DTO
 * 用于返回给前端完整的评论信息，包括作者信息和当前用户是否已点赞
 */
@Data
public class CommentDto {

    private Long commentId;       // 评论ID
    private Long artworkId;       // 所属作品ID
    private Long userId;          // 评论用户ID
    private String content;       // 评论内容
    private String parentName;
    private Long parentId;        // 父评论ID
    private Long rootId;          // 根评论ID
    private Integer likeCount;    // 点赞数量
    private LocalDateTime createTime;  // 评论时间

    // 作者信息
    private String username;      // 评论作者用户名
    private String avatar;        // 评论作者头像

    // 当前用户是否点赞
    private Boolean liked;        // true 已点赞, false 未点赞

    // 可选：前端显示用的回复数量
    private Integer replyCount;   // 回复数量
}
