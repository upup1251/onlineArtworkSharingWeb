package com.upupup.onlineartsharingweb.service;

import com.upupup.onlineartsharingweb.dto.CommentDto;
import com.upupup.onlineartsharingweb.pojo.Comment;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upupup.onlineartsharingweb.utils.Result;

import java.util.List;

/**
 * <p>
 * 作品评论表（支持楼中楼和点赞统计） 服务类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
public interface ICommentService extends IService<Comment> {

    public Result<String> postComment(Comment comment);

    public Result<List<Comment>> getCommentsById(Long id);

    public Result<String> delCommentById(Long id);

    public Result<String> addCommentLikeCount(Long id);

    public Result<String> reduceCommentLikeCount(Long id);

    public List<CommentDto> getComments(Long artworkId);

}
