package com.upupup.onlineartsharingweb.service;

import com.upupup.onlineartsharingweb.dto.CommentDto;
import com.upupup.onlineartsharingweb.dto.PageResult;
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

/**
 * 作用：提交评论。
 * 输入：comment（评论对象）。
 * 输出：统一结果对象。
 */
    public Result<String> postComment(Comment comment);

/**
 * 作用：获取评论按条件ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    public Result<List<Comment>> getCommentsById(Long id);

/**
 * 作用：删除评论按条件ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    public Result<String> delCommentById(Long id);

/**
 * 作用：新增评论点赞数量。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    public Result<String> addCommentLikeCount(Long id);

/**
 * 作用：处理reduceCommentLikeCount相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    public Result<String> reduceCommentLikeCount(Long id);

    PageResult<CommentDto> getComments(Long artworkId, long page, long pageSize);

}
