package com.upupup.onlineartsharingweb.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NotificationDto {

    private Long id;

    private Byte actionType;
    private Byte targetType;
    private String title;

    private Long senderId;
    private String senderName;
    private String senderAvatar;

    private Long relatedCommentId;
    private String relatedCommentContent;
    private Long relatedCommentAuthorId;
    private String relatedCommentAuthorName;

    private Long targetId;
    private String targetTitle;
    private Long targetCoverResourceId;
    private String targetCoverFileName;
    private Byte targetArtworkType;
    private Integer targetArtworkStatus;

    private String content;

    private Byte isRead;

    private LocalDateTime createTime;
}
