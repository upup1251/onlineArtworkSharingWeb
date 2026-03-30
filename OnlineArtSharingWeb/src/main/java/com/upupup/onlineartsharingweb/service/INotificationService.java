package com.upupup.onlineartsharingweb.service;

import com.upupup.onlineartsharingweb.dto.NotificationDto;
import com.upupup.onlineartsharingweb.dto.NotificationOverviewDto;
import com.upupup.onlineartsharingweb.dto.PageResult;
import com.upupup.onlineartsharingweb.pojo.Notification;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 * 系统通知表 服务类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
public interface INotificationService extends IService<Notification> {

    PageResult<NotificationDto> getCommentNotifications(long page, long pageSize);
    PageResult<NotificationDto> getLikeAndFavoriteNotifications(long page, long pageSize);
    PageResult<NotificationDto> getfollowNotifications(long page, long pageSize);
    PageResult<NotificationDto> getSystemNotifications(long page, long pageSize);
    NotificationOverviewDto getNotificationOverview();

    void readNotificationById(Long id);
    void readNotificationsByIds(List<Long> ids);

    Long getUnreadNotificationCount();

}
