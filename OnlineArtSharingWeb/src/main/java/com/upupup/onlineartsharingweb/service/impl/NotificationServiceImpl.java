package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upupup.onlineartsharingweb.dto.NotificationDto;
import com.upupup.onlineartsharingweb.dto.NotificationOverviewDto;
import com.upupup.onlineartsharingweb.dto.PageResult;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.except.BusinessException;
import com.upupup.onlineartsharingweb.mapper.ArtworkMapper;
import com.upupup.onlineartsharingweb.mapper.ArtworkResourceMapper;
import com.upupup.onlineartsharingweb.mapper.CommentMapper;
import com.upupup.onlineartsharingweb.mapper.NotificationMapper;
import com.upupup.onlineartsharingweb.mapper.UserMapper;
import com.upupup.onlineartsharingweb.pojo.Artwork;
import com.upupup.onlineartsharingweb.pojo.ArtworkResource;
import com.upupup.onlineartsharingweb.pojo.Comment;
import com.upupup.onlineartsharingweb.pojo.Notification;
import com.upupup.onlineartsharingweb.pojo.User;
import com.upupup.onlineartsharingweb.security.SecurityUtils;
import com.upupup.onlineartsharingweb.service.INotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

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
    @Autowired
    SecurityUtils securityUtils;

/**
 * 作用：获取all通知。
 * 输入：无。
 * 输出：列表数据。
 */
    public List<Notification> getAllNotifications() {
        Long currentUserId = securityUtils.getCurrentUserId();
        List<Notification> notifications = notificationMapper.selectList(
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getReceiverId, currentUserId)
        );
        if (notifications.isEmpty()) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "未查找到任何通知");
        }
        return notifications;
    }

/**
 * 作用：处理readNotificationById相关逻辑。
 * 输入：id（主键ID）。
 * 输出：无返回值。
 */
    @Override
    public void readNotificationById(Long id) {
        Long currentUserId = requireCurrentUserId();
        int changedLines = notificationMapper.update(
                new LambdaUpdateWrapper<Notification>()
                        .eq(Notification::getId, id)
                        .eq(Notification::getReceiverId, currentUserId)
                        .set(Notification::getIsRead, 1)
        );
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "通知已读失败");
        }
    }

/**
 * 作用：处理readNotificationsByIds相关逻辑。
 * 输入：ids（ID集合）。
 * 输出：无返回值。
 */
    @Override
    public void readNotificationsByIds(List<Long> ids) {
        Long currentUserId = requireCurrentUserId();
        List<Long> validIds = distinctValidIds(ids);
        if (validIds.isEmpty()) {
            return;
        }
        notificationMapper.update(
                new LambdaUpdateWrapper<Notification>()
                        .in(Notification::getId, validIds)
                        .eq(Notification::getReceiverId, currentUserId)
                        .set(Notification::getIsRead, 1)
        );
    }

/**
 * 作用：获取unread通知数量。
 * 输入：无。
 * 输出：Long 类型结果。
 */
    @Override
    public Long getUnreadNotificationCount() {
        Long currentUserId = requireCurrentUserId();
        return notificationMapper.selectCount(
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getReceiverId, currentUserId)
                        .eq(Notification::getIsRead, 0)
        );
    }

/**
 * 作用：获取评论通知。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    @Override
    public PageResult<NotificationDto> getCommentNotifications(long page, long pageSize) {
        return getNotificationsByActionTypes(List.of((byte) 3), true, page, pageSize);
    }

/**
 * 作用：获取点赞and收藏通知。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    @Override
    public PageResult<NotificationDto> getLikeAndFavoriteNotifications(long page, long pageSize) {
        return getNotificationsByActionTypes(List.of((byte) 1, (byte) 2), false, page, pageSize);
    }

/**
 * 作用：处理getfollowNotifications相关逻辑。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    @Override
    public PageResult<NotificationDto> getfollowNotifications(long page, long pageSize) {
        return getNotificationsByActionTypes(List.of((byte) 4), true, page, pageSize);
    }

/**
 * 作用：获取system通知。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    @Override
    public PageResult<NotificationDto> getSystemNotifications(long page, long pageSize) {
        return getNotificationsByActionTypes(List.of((byte) 5), true, page, pageSize);
    }

/**
 * 作用：获取通知overview。
 * 输入：无。
 * 输出：NotificationOverviewDto 类型结果。
 */
    @Override
    public NotificationOverviewDto getNotificationOverview() {
        NotificationOverviewDto overview = new NotificationOverviewDto();

        overview.setCommentUnreadCount(countUnreadByActionTypes(List.of((byte) 3)));
        overview.setLikeAndFavoriteUnreadCount(countUnreadByActionTypes(List.of((byte) 1, (byte) 2)));
        overview.setFollowUnreadCount(countUnreadByActionTypes(List.of((byte) 4)));
        overview.setSystemUnreadCount(countUnreadByActionTypes(List.of((byte) 5)));

        overview.setLatestCommentNotification(firstNotification(getCommentNotifications(1, 1).getRecords()));
        overview.setLatestLikeAndFavoriteNotification(firstNotification(getLikeAndFavoriteNotifications(1, 1).getRecords()));
        overview.setLatestFollowNotification(firstNotification(getfollowNotifications(1, 1).getRecords()));
        overview.setLatestSystemNotification(firstNotification(getSystemNotifications(1, 1).getRecords()));

        return overview;
    }

/**
 * 作用：获取通知按条件actiontypes。
 * 输入：actionTypes；includeContent；page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    private PageResult<NotificationDto> getNotificationsByActionTypes(List<Byte> actionTypes, boolean includeContent, long page, long pageSize) {
        long normalizedPage = page <= 0 ? 1 : page;
        long normalizedPageSize = pageSize <= 0 ? 20 : pageSize;
        long total = countNotificationsByReceiverAndActionTypes(actionTypes);
        long offset = (normalizedPage - 1) * normalizedPageSize;
        List<Notification> notifications = offset >= total
                ? Collections.emptyList()
                : fetchNotificationsByReceiverAndActionTypes(actionTypes, offset, normalizedPageSize);
        PageResult<NotificationDto> result = new PageResult<>();
        result.setPage(normalizedPage);
        result.setPageSize(normalizedPageSize);
        result.setTotal(total);
        result.setTotalPages(total == 0 ? 0 : (total + normalizedPageSize - 1) / normalizedPageSize);
        result.setRecords(buildNotificationDtos(notifications, includeContent));
        return result;
    }

/**
 * 作用：处理fetchNotificationsByReceiverAndActionTypes相关逻辑。
 * 输入：actionTypes；offset；limit。
 * 输出：列表数据。
 */
    private List<Notification> fetchNotificationsByReceiverAndActionTypes(List<Byte> actionTypes, long offset, long limit) {
        Long currentUserId = requireCurrentUserId();
        return notificationMapper.selectList(
                new LambdaQueryWrapper<Notification>()
                        .in(Notification::getActionType, actionTypes)
                        .eq(Notification::getReceiverId, currentUserId)
                        .orderByDesc(Notification::getCreateTime)
                        .last("limit " + offset + "," + limit)
        );
    }

/**
 * 作用：处理countNotificationsByReceiverAndActionTypes相关逻辑。
 * 输入：actionTypes。
 * 输出：long 类型结果。
 */
    private long countNotificationsByReceiverAndActionTypes(List<Byte> actionTypes) {
        Long currentUserId = requireCurrentUserId();
        return notificationMapper.selectCount(
                new LambdaQueryWrapper<Notification>()
                        .in(Notification::getActionType, actionTypes)
                        .eq(Notification::getReceiverId, currentUserId)
        );
    }

/**
 * 作用：处理countUnreadByActionTypes相关逻辑。
 * 输入：actionTypes。
 * 输出：long 类型结果。
 */
    private long countUnreadByActionTypes(List<Byte> actionTypes) {
        Long currentUserId = requireCurrentUserId();
        return notificationMapper.selectCount(
                new LambdaQueryWrapper<Notification>()
                        .in(Notification::getActionType, actionTypes)
                        .eq(Notification::getReceiverId, currentUserId)
                        .eq(Notification::getIsRead, 0)
        );
    }

/**
 * 作用：构建通知dtos。
 * 输入：notifications；includeContent。
 * 输出：列表数据。
 */
    private List<NotificationDto> buildNotificationDtos(List<Notification> notifications, boolean includeContent) {
        if (notifications == null || notifications.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, User> senderMap = loadUsersByIds(notifications.stream().map(Notification::getSenderId).toList());
        Map<Long, Comment> commentMap = loadCommentsByIds(
                notifications.stream()
                        .filter(item -> item.getTargetType() != null && item.getTargetType() == 2)
                        .map(Notification::getTargetId)
                        .toList()
        );
        Map<Long, User> commentAuthorMap = loadUsersByIds(commentMap.values().stream().map(Comment::getUserId).toList());

        Set<Long> artworkIds = new HashSet<>();
        for (Notification item : notifications) {
            if (item.getTargetType() != null && item.getTargetType() == 1 && item.getTargetId() != null) {
                artworkIds.add(item.getTargetId());
                continue;
            }
            Comment comment = commentMap.get(item.getTargetId());
            if (comment != null && comment.getArtworkId() != null) {
                artworkIds.add(comment.getArtworkId());
            }
        }

        Map<Long, Artwork> artworkMap = loadArtworksByIds(new ArrayList<>(artworkIds));
        Map<Long, ArtworkResource> coverResourceMap = loadArtworkResourcesByIds(
                artworkMap.values().stream()
                        .map(Artwork::getCoverResourceId)
                        .filter(id -> id != null && id > 0)
                        .toList()
        );

        List<NotificationDto> dtos = new ArrayList<>(notifications.size());
        for (Notification item : notifications) {
            NotificationDto dto = buildBaseDto(item, senderMap);
            if (includeContent) {
                dto.setContent(item.getContent());
            }

            if (item.getTargetType() != null && item.getTargetType() == 2) {
                Comment comment = commentMap.get(item.getTargetId());
                if (comment != null) {
                    dto.setRelatedCommentId(comment.getId());
                    dto.setRelatedCommentContent(comment.getContent());
                    User replyUser = commentAuthorMap.get(comment.getUserId());
                    if (replyUser != null) {
                        dto.setRelatedCommentAuthorId(replyUser.getId());
                        dto.setRelatedCommentAuthorName(replyUser.getUsername());
                    }
                    fillArtworkInfo(dto, comment.getArtworkId(), artworkMap, coverResourceMap);
                }
            } else if (item.getTargetType() != null && item.getTargetType() == 1) {
                fillArtworkInfo(dto, item.getTargetId(), artworkMap, coverResourceMap);
            }

            dtos.add(dto);
        }
        return dtos;
    }

/**
 * 作用：构建basedto。
 * 输入：item；senderMap。
 * 输出：NotificationDto 类型结果。
 */
    private NotificationDto buildBaseDto(Notification item, Map<Long, User> senderMap) {
        NotificationDto dto = new NotificationDto();
        dto.setId(item.getId());
        dto.setActionType(item.getActionType());
        dto.setTargetType(item.getTargetType());
        dto.setTitle(item.getTitle());
        dto.setCreateTime(item.getCreateTime());
        dto.setIsRead(item.getIsRead());

        User sender = senderMap.get(item.getSenderId());
        if (sender != null) {
            dto.setSenderId(sender.getId());
            dto.setSenderName(sender.getUsername());
            dto.setSenderAvatar(sender.getAvatar());
        }

        return dto;
    }

    private void fillArtworkInfo(NotificationDto dto,
                                 Long artworkId,
                                 Map<Long, Artwork> artworkMap,
                                 Map<Long, ArtworkResource> coverResourceMap) {
        if (artworkId == null) {
            return;
        }

        dto.setTargetId(artworkId);
        Artwork artwork = artworkMap.get(artworkId);
        if (artwork == null) {
            return;
        }

        dto.setTargetTitle(artwork.getTitle());
        dto.setTargetArtworkType(artwork.getType());
        dto.setTargetArtworkStatus(artwork.getStatus() == null ? null : artwork.getStatus().getCode());
        if (artwork.getCoverResourceId() == null) {
            return;
        }
        dto.setTargetCoverResourceId(artwork.getCoverResourceId());

        ArtworkResource coverResource = coverResourceMap.get(artwork.getCoverResourceId());
        if (coverResource != null) {
            dto.setTargetCoverFileName(coverResource.getResourceUrl());
        }
    }

/**
 * 作用：处理requireCurrentUserId相关逻辑。
 * 输入：无。
 * 输出：Long 类型结果。
 */
    private Long requireCurrentUserId() {
        Long currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new BusinessException(ResultCode.NOT_LOGIN, "请先登录");
        }
        return currentUserId;
    }

/**
 * 作用：处理firstNotification相关逻辑。
 * 输入：notifications。
 * 输出：NotificationDto 类型结果。
 */
    private NotificationDto firstNotification(List<NotificationDto> notifications) {
        if (notifications == null || notifications.isEmpty()) {
            return null;
        }
        return notifications.get(0);
    }

/**
 * 作用：加载用户按条件ID集合。
 * 输入：userIds。
 * 输出：映射结果。
 */
    private Map<Long, User> loadUsersByIds(List<Long> userIds) {
        List<Long> ids = distinctValidIds(userIds);
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return userMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(User::getId, user -> user, (left, right) -> left, HashMap::new));
    }

/**
 * 作用：加载评论按条件ID集合。
 * 输入：commentIds。
 * 输出：映射结果。
 */
    private Map<Long, Comment> loadCommentsByIds(List<Long> commentIds) {
        List<Long> ids = distinctValidIds(commentIds);
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return commentMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Comment::getId, comment -> comment, (left, right) -> left, HashMap::new));
    }

/**
 * 作用：加载作品按条件ID集合。
 * 输入：artworkIds。
 * 输出：映射结果。
 */
    private Map<Long, Artwork> loadArtworksByIds(List<Long> artworkIds) {
        List<Long> ids = distinctValidIds(artworkIds);
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return artworkMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Artwork::getId, artwork -> artwork, (left, right) -> left, HashMap::new));
    }

/**
 * 作用：加载作品资源按条件ID集合。
 * 输入：resourceIds。
 * 输出：映射结果。
 */
    private Map<Long, ArtworkResource> loadArtworkResourcesByIds(List<Long> resourceIds) {
        List<Long> ids = distinctValidIds(resourceIds);
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return artworkResourceMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(ArtworkResource::getId, resource -> resource, (left, right) -> left, HashMap::new));
    }

/**
 * 作用：处理distinctValidIds相关逻辑。
 * 输入：ids（ID集合）。
 * 输出：列表数据。
 */
    private List<Long> distinctValidIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        return ids.stream()
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();
    }
}
