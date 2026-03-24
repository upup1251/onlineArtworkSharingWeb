package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.conditions.update.LambdaUpdateChainWrapper;
import com.baomidou.mybatisplus.extension.conditions.update.UpdateChainWrapper;
import com.upupup.onlineartsharingweb.dto.NotificationDto;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.except.BusinessException;
import com.upupup.onlineartsharingweb.mapper.*;
import com.upupup.onlineartsharingweb.pojo.*;
import com.upupup.onlineartsharingweb.service.INotificationService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upupup.onlineartsharingweb.utils.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.kafka.SslBundleSslEngineFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 系统通知表 服务实现类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Service
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, Notification> implements INotificationService {

    @Autowired
    NotificationMapper notificationMapper;
    @Autowired
    UserMapper userMapper;
    @Autowired
    CommentMapper commentMapper;
    @Autowired
    ArtworkMapper artworkMapper;
    @Autowired
    ArtworkResourceMapper artworkResourceMapper;

    public List<Notification> getAllNotifications() {
        List<Notification> notifications = notificationMapper.selectList(
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getReceiverId, UserContext.getUserID())
        );
        if (notifications.isEmpty()) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "未查找到任何通知");
        }
        return notifications;
    }

    @Override
    public void readNotificationById(Long id) {
        int changedLines = notificationMapper.update(
                new LambdaUpdateWrapper<Notification>()
                        .eq(Notification::getId, id)
                        .set(Notification::getIsRead, 1)
        );
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "通知已读失败");
        }
    }

    @Override
    public Long getUnreadNotificationCount() {
        return notificationMapper.selectCount(
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getReceiverId, UserContext.getUserID())
                        .eq(Notification::getIsRead, 0)
        );
    }

    @Override
    public List<NotificationDto> getCommentNotifications() {

        List<Notification> notifications = notificationMapper.selectList(
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getActionType, 3) // 评论
                        .eq(Notification::getReceiverId, UserContext.getUserID())
                        .eq(Notification::getIsRead, 0)
                        .orderByDesc(Notification::getCreateTime)
        );

        List<NotificationDto> notificationDtos = new ArrayList<>();

        for (Notification item : notifications) {
            System.out.println("通知：" + item);

            NotificationDto dto = new NotificationDto();

            // ================= 基本信息 =================
            dto.setId(item.getId());
            dto.setActionType(item.getActionType());
            dto.setTargetType(item.getTargetType());
            dto.setCreateTime(item.getCreateTime());
            dto.setIsRead(item.getIsRead());

            // ================= 发送者 =================
            User sender = userMapper.selectById(item.getSenderId());
            if (sender != null) {
                dto.setSenderName(sender.getUsername());
                dto.setSenderAvatar(sender.getAvatar());
            }

            // ================= 接受者 =================
            User replyer = userMapper.selectById(item.getReceiverId());
            if (replyer != null) {
                dto.setReplyUserId(replyer.getId());
                dto.setReplyUserName(replyer.getUsername());
                dto.setSenderAvatar(replyer.getAvatar());
            }

            // ================= 评论相关 =================
            // 对评论的评论
            if (item.getTargetType() == 2) { // 2 = 评论
                Comment comment = commentMapper.selectById(item.getTargetId());

                dto.setReplyContent(comment.getContent());
                dto.setContent(item.getContent());
                User replyUser = userMapper.selectById(comment.getId());
                if (replyUser != null) {
                    dto.setReplyUserId(replyUser.getId());
                    dto.setReplyUserName(replyUser.getUsername());
                }

                // ================= 找作品 =================
                // 假设 comment 里有 artworkId
                Long artworkId = comment.getArtworkId();
                dto.setTargetId(artworkId);

                Artwork artwork = artworkMapper.selectById(artworkId);
                if (artwork != null) {
                    dto.setTargetTitle(artwork.getTitle());

                    // 👉 查封面
                    if (artwork.getCoverResourceId() != null) {
                        String cover = artworkResourceMapper
                                .selectById(artwork.getCoverResourceId())
                                .getResourceUrl();
                        dto.setTargetCoverName(cover);
                    }
                }
                // 对作品的评论
            } else if (item.getTargetType() == 1) { // 1 = 作品
                dto.setContent(item.getContent());
                dto.setTargetId(item.getId());
                Artwork artwork = artworkMapper.selectById(item.getTargetId());
                if (artwork != null) {
                    dto.setTargetTitle(artwork.getTitle());

                    // 👉 查封面
                    if (artwork.getCoverResourceId() != null) {
                        String cover = artworkResourceMapper
                                .selectById(artwork.getCoverResourceId())
                                .getResourceUrl();
                        dto.setTargetCoverName(cover);
                    }
                }
            }
            notificationDtos.add(dto);
        }

        return notificationDtos;
    }

    @Override
    public List<NotificationDto> getLikeAndFavoriteNotifications() {

        List<Notification> notifications = notificationMapper.selectList(
                new LambdaQueryWrapper<Notification>()
                        .in(Notification::getActionType, 1, 2) // 点赞 + 收藏
                        .eq(Notification::getReceiverId, UserContext.getUserID())
                        .eq(Notification::getIsRead, 0)
                        .orderByDesc(Notification::getCreateTime)
        );

        List<NotificationDto> notificationDtos = new ArrayList<>();

        for (Notification item : notifications) {

            NotificationDto dto = new NotificationDto();

            // ================= 基本信息 =================
            dto.setId(item.getId());
            dto.setActionType(item.getActionType());
            dto.setTargetType(item.getTargetType());
            dto.setCreateTime(item.getCreateTime());
            dto.setIsRead(item.getIsRead());

            // ================= 发送者 =================
            User sender = userMapper.selectById(item.getSenderId());
            if (sender != null) {
                dto.setSenderName(sender.getUsername());
                dto.setSenderAvatar(sender.getAvatar());
            }

            // ================= 作品 =================
            if (item.getTargetType() == 1) { // 作品
                Artwork artwork = artworkMapper.selectById(item.getTargetId());

                if (artwork != null) {
                    dto.setTargetId(artwork.getId());
                    dto.setTargetTitle(artwork.getTitle());

                    if (artwork.getCoverResourceId() != null) {
                        String cover = artworkResourceMapper
                                .selectById(artwork.getCoverResourceId())
                                .getResourceUrl();
                        dto.setTargetCoverName(cover);
                    }
                }
                // 对评论的点赞
            } else {
                Comment comment = commentMapper.selectById(item.getTargetId());
                dto.setReplyUserId(comment.getUserId());
                dto.setReplyContent(comment.getContent());
                String username = userMapper.selectOne(
                        new LambdaQueryWrapper<User>()
                                .eq(User::getId, comment.getUserId())
                ).getUsername();
                dto.setReplyUserName(username);

                Artwork artwork = artworkMapper.selectById(comment.getArtworkId());
                dto.setTargetId(artwork.getId());
                dto.setTargetTitle(artwork.getTitle());
                String coverName = artworkResourceMapper.selectById(artwork.getCoverResourceId()).getResourceUrl();
                dto.setTargetCoverName(coverName);
            }

            notificationDtos.add(dto);
        }

        return notificationDtos;
    }

    @Override
    public List<NotificationDto> getfollowNotifications() {

        List<Notification> notifications = notificationMapper.selectList(
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getActionType, 4) // 关注
                        .eq(Notification::getReceiverId, UserContext.getUserID())
                        .eq(Notification::getIsRead, 0)
                        .orderByDesc(Notification::getCreateTime)
        );

        List<NotificationDto> notificationDtos = new ArrayList<>();

        for (Notification item : notifications) {

            NotificationDto dto = new NotificationDto();

            // ================= 基本信息 =================
            dto.setId(item.getId());
            dto.setActionType(item.getActionType());
            dto.setCreateTime(item.getCreateTime());
            dto.setIsRead(item.getIsRead());

            // ================= 发送者 =================
            User sender = userMapper.selectById(item.getSenderId());
            if (sender != null) {
                dto.setSenderName(sender.getUsername());
                dto.setSenderAvatar(sender.getAvatar());
            }

            notificationDtos.add(dto);
        }

        return notificationDtos;
    }
}
