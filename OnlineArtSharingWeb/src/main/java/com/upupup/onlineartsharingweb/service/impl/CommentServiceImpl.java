package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.upupup.onlineartsharingweb.dto.CommentDto;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.except.BusinessException;
import com.upupup.onlineartsharingweb.mapper.ArtworkMapper;
import com.upupup.onlineartsharingweb.mapper.CommentLikeMapper;
import com.upupup.onlineartsharingweb.mapper.NotificationMapper;
import com.upupup.onlineartsharingweb.pojo.ChatMessage;
import com.upupup.onlineartsharingweb.pojo.Comment;
import com.upupup.onlineartsharingweb.mapper.CommentMapper;
import com.upupup.onlineartsharingweb.pojo.CommentLike;
import com.upupup.onlineartsharingweb.pojo.Notification;
import com.upupup.onlineartsharingweb.service.ICommentService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import com.upupup.onlineartsharingweb.utils.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>
 * 作品评论表（支持楼中楼和点赞统计） 服务实现类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Service
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements ICommentService {

    @Autowired
    CommentMapper commentMapper;
    @Autowired
    CommentLikeMapper commentLikeMapper;
    @Autowired
    NotificationMapper notificationMapper;
    @Autowired
    ArtworkMapper artworkMapper;

    // 发表评论
    @Override
    public Result<String> postComment(Comment comment) {
        comment.setId(null);
        // 在后端设置用户id
        comment.setUserId(UserContext.getUserID());
        int changedLines = commentMapper.insert(comment);
        if (changedLines <= 0) {
            return Result.error(ResultCode.SQL_ERROR, "评论发表失败");
        }
        // 对作品的评论
        if (comment.getParentId() == null){
            // 将更新插入到通知表中
            Notification notification = new Notification();
            Long receivedUserId = artworkMapper.selectById(comment.getArtworkId()).getAuthorId();
            notification.setReceiverId(receivedUserId);
            notification.setSenderId(UserContext.getUserID());
            notification.setActionType((byte) 3);
            notification.setTitle("评论了你的作品");
            notification.setContent(comment.getContent());
            notification.setTargetType((byte) 1);
            notification.setTargetId(comment.getArtworkId());
            changedLines = notificationMapper.insert(notification);
            if (changedLines <= 0){
                throw new BusinessException(ResultCode.SQL_ERROR,"作品收藏通知插入失败");
            }

        }else {
            // 将更新插入到通知表中
            Notification notification = new Notification();
            Long receivedUserId = artworkMapper.selectById(comment.getArtworkId()).getAuthorId();
            notification.setReceiverId(receivedUserId);
            notification.setSenderId(UserContext.getUserID());
            notification.setActionType((byte) 3);
            notification.setTitle("评论了你的评论");
            notification.setContent(comment.getContent());
            notification.setTargetType((byte) 2);
            notification.setTargetId(comment.getParentId());
            changedLines = notificationMapper.insert(notification);
            if (changedLines <= 0){
                throw new BusinessException(ResultCode.SQL_ERROR,"作品收藏通知插入失败");
            }
        }
        return Result.success("评论发表成功");

    }

    // todo：后续更新分页查询
    @Override
    public Result<List<Comment>> getCommentsById(Long id) {
        List<Comment> comments = commentMapper.selectList(
                new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getArtworkId, id)
                        .orderByAsc(Comment::getCreateTime)
        );
        if (comments != null) {
            return Result.success(comments);
        } else {
            return Result.error(ResultCode.NO_RECORD_FOUND, "未查询到相关作品的评论");
        }

    }

    public List<CommentDto> getComments(Long artworkId) {
        return commentMapper.selectCommentsWithUserAndLiked(artworkId, UserContext.getUserID());
    }

    @Override
    public Result<String> delCommentById(Long id) {
        int changedLines = commentMapper.deleteById(id);
        if (changedLines > 0) {
            return Result.success("评论删除成功");
        } else {
            return Result.error(ResultCode.NO_RECORD_FOUND, "评论删除失败");
        }
    }

    @Override
    @Transactional
    public Result<String> addCommentLikeCount(Long id) {
        // 更新作品点赞数量
        int changedLines = commentMapper.update(
                new LambdaUpdateWrapper<Comment>()
                        .eq(Comment::getId,id)
                        .setSql("like_count = like_count + 1")
        );
        if (changedLines == 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"评论点赞失败");
        }
        // 将该点赞插入评论点赞表中
        CommentLike commentLike = new CommentLike();
        commentLike.setUserId(UserContext.getUserID());
        commentLike.setCommentId(id);
        changedLines = commentLikeMapper.insert(commentLike);
        if (changedLines == 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"评论点赞失败");
        }

        // 将更新插入到通知表中
        Notification notification = new Notification();
        Long receivedUserId = commentMapper.selectById(id).getUserId();
        notification.setReceiverId(receivedUserId);
        notification.setSenderId(UserContext.getUserID());
        notification.setActionType((byte) 1);
        notification.setTitle("点赞");
        notification.setContent("点赞了你的评论");
        notification.setTargetType((byte) 2);
        notification.setTargetId(id);
        changedLines = notificationMapper.insert(notification);
        if (changedLines <= 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"评论点赞通知插入失败");
        }

        return Result.success("点赞成功");
    }

    @Override
    public Result<String> reduceCommentLikeCount(Long id) {
        // 更新作品点赞数量
        int changedLines = commentMapper.update(
                new LambdaUpdateWrapper<Comment>()
                        .eq(Comment::getId,id)
                        .setSql("like_count = like_count -1")
        );
        if (changedLines == 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"评论取消点赞失败");
        }
        changedLines = commentLikeMapper.delete(
                new LambdaQueryWrapper<CommentLike>()
                        .eq(CommentLike::getCommentId,id)
        );
        if (changedLines == 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"评论取消点赞失败");
        }
        return Result.success("点赞成功");
    }
}
