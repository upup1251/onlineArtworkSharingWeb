package com.upupup.onlineartsharingweb.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.upupup.onlineartsharingweb.dto.CommentDto;
import com.upupup.onlineartsharingweb.pojo.Comment;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 作品评论表（支持楼中楼和点赞统计） Mapper 接口
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
public interface CommentMapper extends BaseMapper<Comment> {
    @Select("""
SELECT 
    c.id AS commentId,
    c.artwork_id,
    c.user_id,
    c.content,
    c.parent_id,
    c.root_id,
    c.like_count,
    c.create_time,
    u.username,
    u.avatar,
    CASE WHEN cl.user_id IS NULL THEN 0 ELSE 1 END AS liked,
    pu.username AS parentName  -- 父评论用户名
FROM comment c
LEFT JOIN user u ON c.user_id = u.id
LEFT JOIN comment_like cl 
       ON cl.comment_id = c.id AND cl.user_id = #{currentUserId}
LEFT JOIN comment pc ON c.parent_id = pc.id AND c.parent_id != 0  -- 父评论
LEFT JOIN user pu ON pc.user_id = pu.id  -- 父评论用户
WHERE c.artwork_id = #{artworkId} AND c.is_deleted = 0
ORDER BY c.create_time ASC
""")
    List<CommentDto> selectCommentsWithUserAndLiked(@Param("artworkId") Long artworkId,
                                                    @Param("currentUserId") Long currentUserId);

    @Select("""
SELECT COUNT(1)
FROM comment c
WHERE c.artwork_id = #{artworkId} AND c.is_deleted = 0
""")
    long countCommentsByArtworkId(@Param("artworkId") Long artworkId);

    @Select("""
SELECT 
    c.id AS commentId,
    c.artwork_id,
    c.user_id,
    c.content,
    c.parent_id,
    c.root_id,
    c.like_count,
    c.create_time,
    u.username,
    u.avatar,
    CASE WHEN cl.user_id IS NULL THEN 0 ELSE 1 END AS liked,
    pu.username AS parentName
FROM comment c
LEFT JOIN user u ON c.user_id = u.id
LEFT JOIN comment_like cl
       ON cl.comment_id = c.id AND cl.user_id = #{currentUserId}
LEFT JOIN comment pc ON c.parent_id = pc.id AND c.parent_id != 0
LEFT JOIN user pu ON pc.user_id = pu.id
WHERE c.artwork_id = #{artworkId} AND c.is_deleted = 0
ORDER BY c.create_time ASC
LIMIT #{offset}, #{pageSize}
""")
    List<CommentDto> selectCommentsWithUserAndLikedPaged(@Param("artworkId") Long artworkId,
                                                         @Param("currentUserId") Long currentUserId,
                                                         @Param("offset") long offset,
                                                         @Param("pageSize") long pageSize);
}
