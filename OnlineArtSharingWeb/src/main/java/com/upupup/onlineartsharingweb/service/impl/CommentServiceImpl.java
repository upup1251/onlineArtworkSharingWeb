package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.upupup.onlineartsharingweb.dto.CommentDto;
import com.upupup.onlineartsharingweb.dto.PageResult;
import com.upupup.onlineartsharingweb.enums.ArtworkStatus;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.except.BusinessException;
import com.upupup.onlineartsharingweb.mapper.ArtworkMapper;
import com.upupup.onlineartsharingweb.mapper.CommentLikeMapper;
import com.upupup.onlineartsharingweb.mapper.NotificationMapper;
import com.upupup.onlineartsharingweb.mapper.UserMapper;
import com.upupup.onlineartsharingweb.pojo.Comment;
import com.upupup.onlineartsharingweb.mapper.CommentMapper;
import com.upupup.onlineartsharingweb.pojo.CommentLike;
import com.upupup.onlineartsharingweb.pojo.Notification;
import com.upupup.onlineartsharingweb.pojo.User;
import com.upupup.onlineartsharingweb.security.SecurityUtils;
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
    @Autowired
    UserMapper userMapper;
    @Autowired
    ArtworkServiceImpl artworkService;
    @Autowired
    SecurityUtils securityUtils;

    // 发表评论
/**
 * 作用：提交评论。
 * 输入：comment（评论对象）。
 * 输出：统一结果对象。
 */
    @Override
    public Result<String> postComment(Comment comment) {
        comment.setId(null);
        var artwork = artworkMapper.selectById(comment.getArtworkId());
        if (artwork == null) {
            return Result.error(ResultCode.PARAM_ERROR, "指定作品不存在");
        }
        if (artwork.getStatus() != ArtworkStatus.APPROVED) {
            return Result.error(ResultCode.PARAM_ERROR, "作品未审核通过，暂不支持评论");
        }
        Long currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new BusinessException(ResultCode.NOT_LOGIN, "请先登录");
        }
        // 在后端设置用户id
        comment.setUserId(currentUserId);
        int changedLines = commentMapper.insert(comment);
        if (changedLines <= 0) {
            return Result.error(ResultCode.SQL_ERROR, "评论发表失败");
        }
        artworkService.boostArtworkHeat(comment.getArtworkId(), artworkService.getCommentHeatWeight(), true);
        Long senderId = currentUserId;
        // 对作品的评论
        if (comment.getParentId() == null){
            // 将更新插入到通知表中
            Long receivedUserId = artworkMapper.selectById(comment.getArtworkId()).getAuthorId();
            if (!senderId.equals(receivedUserId)) {
                Notification notification = new Notification();
                notification.setReceiverId(receivedUserId);
                notification.setSenderId(senderId);
                notification.setActionType((byte) 3);
                notification.setTitle("评论了你的作品");
                notification.setContent(comment.getContent());
                notification.setTargetType((byte) 1);
                notification.setTargetId(comment.getArtworkId());
                changedLines = notificationMapper.insert(notification);
                if (changedLines <= 0){
                    throw new BusinessException(ResultCode.SQL_ERROR,"评论通知插入失败");
                }
            }

        }else {
            // 将更新插入到通知表中
            Comment parentComment = commentMapper.selectById(comment.getParentId());
            Long receivedUserId = parentComment == null ? null : parentComment.getUserId();
            if (receivedUserId != null && !senderId.equals(receivedUserId)) {
                Notification notification = new Notification();
                notification.setReceiverId(receivedUserId);
                notification.setSenderId(senderId);
                notification.setActionType((byte) 3);
                notification.setTitle("评论了你的评论");
                notification.setContent(comment.getContent());
                notification.setTargetType((byte) 2);
                notification.setTargetId(comment.getId());
                changedLines = notificationMapper.insert(notification);
                if (changedLines <= 0){
                    throw new BusinessException(ResultCode.SQL_ERROR,"评论回复通知插入失败");
                }
            }
        }
        return Result.success("评论发表成功");

    }

    // todo：后续更新分页查询
/**
 * 作用：获取评论按条件ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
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

/**
 * 作用：获取评论。
 * 输入：artworkId（作品ID）；page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    public PageResult<CommentDto> getComments(Long artworkId, long page, long pageSize) {
        long normalizedPage = page <= 0 ? 1 : page;
        long normalizedPageSize = pageSize <= 0 ? 20 : pageSize;
        long total = commentMapper.countCommentsByArtworkId(artworkId);
        long offset = (normalizedPage - 1) * normalizedPageSize;
        List<CommentDto> records = offset >= total
                ? List.of()
                : commentMapper.selectCommentsWithUserAndLikedPaged(
                        artworkId,
                        securityUtils.getCurrentUserId(),
                        offset,
                        normalizedPageSize
                );

        PageResult<CommentDto> result = new PageResult<>();
        result.setPage(normalizedPage);
        result.setPageSize(normalizedPageSize);
        result.setTotal(total);
        result.setTotalPages(total == 0 ? 0 : (total + normalizedPageSize - 1) / normalizedPageSize);
        result.setRecords(records);
        return result;
    }

/**
 * 作用：删除评论按条件ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @Override
    public Result<String> delCommentById(Long id) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            return Result.error(ResultCode.NO_RECORD_FOUND, "评论删除失败");
        }

        Long currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new BusinessException(ResultCode.NOT_LOGIN, "请先登录");
        }

        if (!currentUserId.equals(comment.getUserId()) && !isAdmin(currentUserId)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "无权删除该评论");
        }

        int changedLines = commentMapper.deleteById(id);
        if (changedLines > 0) {
            artworkService.boostArtworkHeat(comment.getArtworkId(), -artworkService.getCommentHeatWeight(), true);
            return Result.success("评论删除成功");
        } else {
            return Result.error(ResultCode.NO_RECORD_FOUND, "评论删除失败");
        }
    }

/**
 * 作用：新增评论点赞数量。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @Override
    @Transactional
    public Result<String> addCommentLikeCount(Long id) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "指定评论不存在");
        }
        var artwork = artworkMapper.selectById(comment.getArtworkId());
        if (artwork == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "指定作品不存在");
        }
        if (artwork.getStatus() != ArtworkStatus.APPROVED) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "作品未审核通过，暂不支持评论点赞");
        }
        Long currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new BusinessException(ResultCode.NOT_LOGIN, "请先登录");
        }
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
        commentLike.setUserId(currentUserId);
        commentLike.setCommentId(id);
        changedLines = commentLikeMapper.insert(commentLike);
        if (changedLines == 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"评论点赞失败");
        }

        // 将更新插入到通知表中
        Long receivedUserId = commentMapper.selectById(id).getUserId();
        if (!currentUserId.equals(receivedUserId)) {
            Notification notification = new Notification();
            notification.setReceiverId(receivedUserId);
            notification.setSenderId(currentUserId);
            notification.setActionType((byte) 1);
            notification.setTitle("点赞");
            notification.setContent("点赞了你的评论");
            notification.setTargetType((byte) 2);
            notification.setTargetId(id);
            changedLines = notificationMapper.insert(notification);
            if (changedLines <= 0){
                throw new BusinessException(ResultCode.SQL_ERROR,"评论点赞通知插入失败");
            }
        }

        artworkService.boostArtworkHeat(comment.getArtworkId(), artworkService.getCommentLikeHeatWeight(), true);

        return Result.success("点赞成功");
    }

/**
 * 作用：处理reduceCommentLikeCount相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @Override
    public Result<String> reduceCommentLikeCount(Long id) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "指定评论不存在");
        }
        var artwork = artworkMapper.selectById(comment.getArtworkId());
        if (artwork == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "指定作品不存在");
        }
        if (artwork.getStatus() != ArtworkStatus.APPROVED) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "作品未审核通过，暂不支持评论点赞");
        }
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
        artworkService.boostArtworkHeat(comment.getArtworkId(), -artworkService.getCommentLikeHeatWeight(), true);
        return Result.success("点赞成功");
    }

/**
 * 作用：处理isAdmin相关逻辑。
 * 输入：userId（用户ID）。
 * 输出：布尔判断结果。
 */
    private boolean isAdmin(Long userId) {
        User user = userMapper.selectById(userId);
        return user != null && user.getRole() != null && user.getRole() == 1;
    }
}
