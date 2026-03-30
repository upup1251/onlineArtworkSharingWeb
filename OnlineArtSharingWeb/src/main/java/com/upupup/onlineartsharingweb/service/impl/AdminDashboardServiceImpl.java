package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.upupup.onlineartsharingweb.dto.AdminDashboardDto;
import com.upupup.onlineartsharingweb.dto.AdminPendingArtworkDto;
import com.upupup.onlineartsharingweb.dto.AdminPendingReportDto;
import com.upupup.onlineartsharingweb.dto.AdminTrendPointDto;
import com.upupup.onlineartsharingweb.enums.ArtworkStatus;
import com.upupup.onlineartsharingweb.enums.IsDeleted;
import com.upupup.onlineartsharingweb.mapper.ArtworkMapper;
import com.upupup.onlineartsharingweb.mapper.ReportMapper;
import com.upupup.onlineartsharingweb.mapper.UserMapper;
import com.upupup.onlineartsharingweb.pojo.Artwork;
import com.upupup.onlineartsharingweb.pojo.Report;
import com.upupup.onlineartsharingweb.pojo.User;
import com.upupup.onlineartsharingweb.service.IAdminDashboardService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AdminDashboardServiceImpl implements IAdminDashboardService {

    private final UserMapper userMapper;
    private final ArtworkMapper artworkMapper;
    private final ReportMapper reportMapper;

    public AdminDashboardServiceImpl(UserMapper userMapper,
                                     ArtworkMapper artworkMapper,
                                     ReportMapper reportMapper) {
        this.userMapper = userMapper;
        this.artworkMapper = artworkMapper;
        this.reportMapper = reportMapper;
    }

/**
 * 作用：获取总览。
 * 输入：无。
 * 输出：AdminDashboardDto 类型结果。
 */
    @Override
    public AdminDashboardDto getDashboard() {
        AdminDashboardDto dto = new AdminDashboardDto();
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();

        dto.setTotalUsers(countUsers(null, null));
        dto.setBannedUsers(countUsers((byte) 1, null));

        dto.setTotalArtworks(countArtworks(null, null));
        dto.setPendingArtworks(countArtworks(ArtworkStatus.PENDING, null));
        dto.setApprovedArtworks(countArtworks(ArtworkStatus.APPROVED, null));
        dto.setRejectedArtworks(countArtworks(ArtworkStatus.REJECTED, null));

        dto.setTotalReports(countReports(null, null));
        dto.setPendingReports(countReports((byte) 0, null));
        dto.setProcessedReports(countReports((byte) 1, null));
        dto.setIgnoredReports(countReports((byte) 2, null));

        dto.setTodayNewUsers(countUsers(null, todayStart));
        dto.setTodayNewArtworks(countArtworks(null, todayStart));
        dto.setTodayNewReports(countReports(null, todayStart));

        dto.setRecentTrends(buildRecentTrends());
        dto.setRecentPendingArtworks(loadRecentPendingArtworks());
        dto.setRecentPendingReports(loadRecentPendingReports());
        return dto;
    }

/**
 * 作用：处理countUsers相关逻辑。
 * 输入：status（状态值）；from。
 * 输出：long 类型结果。
 */
    private long countUsers(Byte status, LocalDateTime from) {
        return userMapper.selectCount(
                new LambdaQueryWrapper<User>()
                        .eq(User::getIsDeleted, IsDeleted.NO_DELETED)
                        .eq(status != null, User::getStatus, status)
                        .ge(from != null, User::getCreateTime, from)
        );
    }

/**
 * 作用：处理countArtworks相关逻辑。
 * 输入：status（状态值）；from。
 * 输出：long 类型结果。
 */
    private long countArtworks(ArtworkStatus status, LocalDateTime from) {
        return artworkMapper.selectCount(
                new LambdaQueryWrapper<Artwork>()
                        .eq(status != null, Artwork::getStatus, status)
                        .ge(from != null, Artwork::getCreateTime, from)
        );
    }

/**
 * 作用：处理countReports相关逻辑。
 * 输入：status（状态值）；from。
 * 输出：long 类型结果。
 */
    private long countReports(Byte status, LocalDateTime from) {
        return reportMapper.selectCount(
                new LambdaQueryWrapper<Report>()
                        .eq(status != null, Report::getStatus, status)
                        .ge(from != null, Report::getCreateTime, from)
        );
    }

/**
 * 作用：构建recenttrends。
 * 输入：无。
 * 输出：列表数据。
 */
    private List<AdminTrendPointDto> buildRecentTrends() {
        List<AdminTrendPointDto> trends = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            LocalDateTime start = day.atStartOfDay();
            LocalDateTime end = day.plusDays(1).atStartOfDay();

            AdminTrendPointDto point = new AdminTrendPointDto();
            point.setLabel(String.format("%02d-%02d", day.getMonthValue(), day.getDayOfMonth()));
            point.setUsers(countUsersBetween(start, end));
            point.setArtworks(countArtworksBetween(start, end));
            point.setReports(countReportsBetween(start, end));
            trends.add(point);
        }
        return trends;
    }

/**
 * 作用：处理countUsersBetween相关逻辑。
 * 输入：start；end。
 * 输出：long 类型结果。
 */
    private long countUsersBetween(LocalDateTime start, LocalDateTime end) {
        return userMapper.selectCount(
                new LambdaQueryWrapper<User>()
                        .eq(User::getIsDeleted, IsDeleted.NO_DELETED)
                        .ge(User::getCreateTime, start)
                        .lt(User::getCreateTime, end)
        );
    }

/**
 * 作用：处理countArtworksBetween相关逻辑。
 * 输入：start；end。
 * 输出：long 类型结果。
 */
    private long countArtworksBetween(LocalDateTime start, LocalDateTime end) {
        return artworkMapper.selectCount(
                new LambdaQueryWrapper<Artwork>()
                        .ge(Artwork::getCreateTime, start)
                        .lt(Artwork::getCreateTime, end)
        );
    }

/**
 * 作用：处理countReportsBetween相关逻辑。
 * 输入：start；end。
 * 输出：long 类型结果。
 */
    private long countReportsBetween(LocalDateTime start, LocalDateTime end) {
        return reportMapper.selectCount(
                new LambdaQueryWrapper<Report>()
                        .ge(Report::getCreateTime, start)
                        .lt(Report::getCreateTime, end)
        );
    }

/**
 * 作用：加载recent待处理作品。
 * 输入：无。
 * 输出：列表数据。
 */
    private List<AdminPendingArtworkDto> loadRecentPendingArtworks() {
        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.PENDING)
                        .orderByDesc(Artwork::getCreateTime)
                        .last("limit 5")
        );
        if (artworks.isEmpty()) {
            return List.of();
        }
        List<Long> authorIds = artworks.stream().map(Artwork::getAuthorId).distinct().toList();
        var authorMap = userMapper.selectBatchIds(authorIds).stream()
                .collect(java.util.stream.Collectors.toMap(User::getId, User::getUsername));

        return artworks.stream().map(item -> {
            AdminPendingArtworkDto dto = new AdminPendingArtworkDto();
            dto.setId(item.getId());
            dto.setTitle(item.getTitle());
            dto.setAuthorId(item.getAuthorId());
            dto.setAuthorName(authorMap.getOrDefault(item.getAuthorId(), "未知作者"));
            dto.setCreateTime(item.getCreateTime());
            return dto;
        }).toList();
    }

/**
 * 作用：加载recent待处理举报。
 * 输入：无。
 * 输出：列表数据。
 */
    private List<AdminPendingReportDto> loadRecentPendingReports() {
        List<Report> reports = reportMapper.selectList(
                new LambdaQueryWrapper<Report>()
                        .eq(Report::getStatus, (byte) 0)
                        .orderByDesc(Report::getCreateTime)
                        .last("limit 5")
        );
        if (reports.isEmpty()) {
            return List.of();
        }

        List<Long> reporterIds = reports.stream().map(Report::getReporterId).distinct().toList();
        var reporterMap = userMapper.selectBatchIds(reporterIds).stream()
                .collect(java.util.stream.Collectors.toMap(User::getId, User::getUsername));

        List<Long> artworkIds = reports.stream()
                .filter(item -> item.getTargetType() != null && item.getTargetType() == 1)
                .map(Report::getTargetId)
                .distinct()
                .toList();
        var artworkMap = artworkIds.isEmpty()
                ? java.util.Collections.<Long, Artwork>emptyMap()
                : artworkMapper.selectBatchIds(artworkIds).stream()
                .collect(java.util.stream.Collectors.toMap(Artwork::getId, artwork -> artwork));

        return reports.stream().map(item -> {
            AdminPendingReportDto dto = new AdminPendingReportDto();
            dto.setId(item.getId());
            dto.setTargetType(item.getTargetType());
            dto.setReasonType(item.getReasonType());
            dto.setReporterName(reporterMap.getOrDefault(item.getReporterId(), "未知用户"));
            dto.setCreateTime(item.getCreateTime());
            if (item.getTargetType() != null && item.getTargetType() == 1) {
                dto.setTargetTitle(artworkMap.get(item.getTargetId()) != null
                        ? artworkMap.get(item.getTargetId()).getTitle()
                        : "作品 #" + item.getTargetId());
            } else if (item.getTargetType() != null && item.getTargetType() == 2) {
                dto.setTargetTitle("用户举报");
            } else if (item.getTargetType() != null && item.getTargetType() == 3) {
                dto.setTargetTitle("评论举报");
            } else {
                dto.setTargetTitle("未知对象");
            }
            return dto;
        }).toList();
    }
}
