package com.upupup.onlineartsharingweb.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminPendingReportDto {
    private Long id;
    private Byte targetType;
    private Byte reasonType;
    private String targetTitle;
    private String reporterName;
    private LocalDateTime createTime;
}
