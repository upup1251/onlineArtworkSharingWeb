package com.upupup.onlineartsharingweb.service;

import com.upupup.onlineartsharingweb.dto.NotificationDto;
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

    List<NotificationDto> getCommentNotifications();
    List<NotificationDto> getLikeAndFavoriteNotifications();
    List<NotificationDto> getfollowNotifications();

    void readNotificationById(Long id);

    Long getUnreadNotificationCount();

}
