package com.upupup.onlineartsharingweb.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NotificationDto {

    private Long id;

    private Byte actionType;
    private Byte targetType;

    private String senderName;
    private String senderAvatar;


    // 如果是回复他人的评论
    private Long replyUserId;        // 被回复的人
    private String replyUserName;    // 被回复的人名字
    private String replyContent;     // 被回复的评论内容

    // 相关作品内容
    private Long targetId;
    private String targetTitle; // 比如作品标题
    private String targetCoverName; // 作品封面

    private String content;

    private Byte isRead;

    private LocalDateTime createTime;
}
