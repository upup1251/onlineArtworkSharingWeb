package com.upupup.onlineartsharingweb.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminPendingArtworkDto {
    private Long id;
    private String title;
    private Long authorId;
    private String authorName;
    private LocalDateTime createTime;
}
