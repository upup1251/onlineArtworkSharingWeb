package com.upupup.onlineartsharingweb.dto;

import lombok.Data;

import java.util.List;

@Data
public class AdminDashboardDto {
    private long totalUsers;
    private long bannedUsers;
    private long totalArtworks;
    private long pendingArtworks;
    private long approvedArtworks;
    private long rejectedArtworks;
    private long totalReports;
    private long pendingReports;
    private long processedReports;
    private long ignoredReports;
    private long todayNewUsers;
    private long todayNewArtworks;
    private long todayNewReports;
    private List<AdminTrendPointDto> recentTrends;
    private List<AdminPendingArtworkDto> recentPendingArtworks;
    private List<AdminPendingReportDto> recentPendingReports;
}
