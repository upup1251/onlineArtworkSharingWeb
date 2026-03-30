package com.upupup.onlineartsharingweb.dto;

import lombok.Data;

import java.util.List;

@Data
public class CreatorDashboardDto {
    private long totalArtworks;
    private long pendingArtworks;
    private long approvedArtworks;
    private long rejectedArtworks;
    private long totalViews;
    private long totalLikes;
    private long totalFavorites;
    private List<CreatorTrendPointDto> recentTrends;
}
