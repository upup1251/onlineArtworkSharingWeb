package com.upupup.onlineartsharingweb.dto;

import lombok.Data;

@Data
public class NotificationOverviewDto {

    private long commentUnreadCount;
    private long likeAndFavoriteUnreadCount;
    private long followUnreadCount;
    private long systemUnreadCount;

    private NotificationDto latestCommentNotification;
    private NotificationDto latestLikeAndFavoriteNotification;
    private NotificationDto latestFollowNotification;
    private NotificationDto latestSystemNotification;
}
