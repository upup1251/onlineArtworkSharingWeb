package com.upupup.onlineartsharingweb.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SupportForwardMessagePayload {
    private Long notificationId;
    private String title;
    private String content;
    private Long reportId;
    private Byte reportStatus;
    private Byte targetType;
    private Long targetId;
    private Long artworkId;
    private Long commentId;
    private Long userId;
    private Long auditArtworkId;
    private Byte auditStatus;
    private String targetLabel;
}
