package com.upupup.onlineartsharingweb.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class ReportAdminDto {
    private Long id;
    private Long reporterId;
    private String reporterName;
    private String reporterAvatar;
    private Long targetId;
    private Byte targetType;
    private Byte reasonType;
    private String content;
    private String evidenceInfo;
    private Byte status;
    private Long adminId;
    private String processRemark;
    private LocalDateTime processedTime;
    private LocalDateTime createTime;

    private String targetTitle;
    private Long targetAuthorId;
    private String targetAuthorName;
    private Long targetCoverResourceId;
    private Byte targetArtworkType;
    private Boolean tookDownArtwork;
    private Long targetArtworkId;
    private String targetAvatar;
    private String processedAction;
}
