package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.upupup.onlineartsharingweb.dto.PageResult;
import com.upupup.onlineartsharingweb.dto.ReportAdminDto;
import com.upupup.onlineartsharingweb.enums.ArtworkStatus;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.except.BusinessException;
import com.upupup.onlineartsharingweb.mapper.AuditLogMapper;
import com.upupup.onlineartsharingweb.mapper.ArtworkMapper;
import com.upupup.onlineartsharingweb.mapper.ArtworkResourceMapper;
import com.upupup.onlineartsharingweb.mapper.CommentMapper;
import com.upupup.onlineartsharingweb.mapper.CommentLikeMapper;
import com.upupup.onlineartsharingweb.mapper.NotificationMapper;
import com.upupup.onlineartsharingweb.mapper.ReportMapper;
import com.upupup.onlineartsharingweb.mapper.UserMapper;
import com.upupup.onlineartsharingweb.pojo.AuditLog;
import com.upupup.onlineartsharingweb.pojo.Artwork;
import com.upupup.onlineartsharingweb.pojo.Comment;
import com.upupup.onlineartsharingweb.pojo.Notification;
import com.upupup.onlineartsharingweb.pojo.Report;
import com.upupup.onlineartsharingweb.pojo.User;
import com.upupup.onlineartsharingweb.security.SecurityUtils;
import com.upupup.onlineartsharingweb.service.IReportService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 举报记录表 服务实现类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Service
public class ReportServiceImpl extends ServiceImpl<ReportMapper, Report> implements IReportService {
    private static final String REPORT_AUDIT_PREFIX = "[REPORT#";
    private static final String REPORT_ACTION_PREFIX = "[REPORT_ACTION:";

    @Autowired
    ReportMapper reportMapper;
    @Autowired
    ArtworkMapper artworkMapper;
    @Autowired
    ArtworkResourceMapper artworkResourceMapper;
    @Autowired
    CommentMapper commentMapper;
    @Autowired
    CommentLikeMapper commentLikeMapper;
    @Autowired
    UserMapper userMapper;
    @Autowired
    AuditLogMapper auditLogMapper;
    @Autowired
    NotificationMapper notificationMapper;

    @Autowired
    SecurityUtils securityUtils;

/**
 * 作用：提交举报。
 * 输入：report。
 * 输出：无返回值。
 */
    @Override
    public void postReport(Report report) {
        Long reporterId = requireCurrentUserId();
        if (report.getTargetId() == null || report.getTargetType() == null || report.getReasonType() == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "举报参数不完整");
        }
        if (report.getReasonType() == 3 && (report.getEvidenceInfo() == null || report.getEvidenceInfo().isBlank())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "侵权举报请补充权属说明或证据线索");
        }
        validateReportTarget(report, reporterId);
        boolean duplicated = reportMapper.selectCount(
                new LambdaQueryWrapper<Report>()
                        .eq(Report::getReporterId, reporterId)
                        .eq(Report::getTargetType, report.getTargetType())
                        .eq(Report::getTargetId, report.getTargetId())
                        .eq(Report::getStatus, (byte) 0)
        ) > 0;
        if (duplicated) {
            throw new BusinessException(ResultCode.DUPLICATE_RECORD, "你已经举报过该内容，等待处理即可");
        }

        report.setReporterId(reporterId);
        report.setContent(normalizeText(report.getContent()));
        report.setEvidenceInfo(normalizeText(report.getEvidenceInfo()));
        report.setStatus((byte) 0);
        report.setAdminId(null);
        report.setProcessRemark(null);
        report.setProcessedTime(null);
        report.setCreateTime(LocalDateTime.now());

        int changedLines = reportMapper.insert(report);
        if (changedLines == 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"举报失败");
        }
    }

/**
 * 作用：获取我的举报。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    @Override
    public PageResult<Report> getMyReports(long page, long pageSize) {
        Long currentUserId = requireCurrentUserId();
        long normalizedPage = Math.max(1, page);
        long normalizedPageSize = Math.max(1, pageSize);
        long total = reportMapper.selectCount(
                new LambdaQueryWrapper<Report>()
                        .eq(Report::getReporterId, currentUserId)
        );
        List<Report> reports = total == 0
                ? List.of()
                : reportMapper.selectList(
                        new LambdaQueryWrapper<Report>()
                                .eq(Report::getReporterId, currentUserId)
                                .orderByDesc(Report::getCreateTime)
                                .last("limit " + ((normalizedPage - 1) * normalizedPageSize) + "," + normalizedPageSize)
                );
        PageResult<Report> result = new PageResult<>();
        result.setPage(normalizedPage);
        result.setPageSize(normalizedPageSize);
        result.setTotal(total);
        result.setTotalPages(total == 0 ? 0 : (total + normalizedPageSize - 1) / normalizedPageSize);
        result.setRecords(reports);
        return result;
    }

/**
 * 作用：获取举报按条件状态。
 * 输入：status（状态值）；keyword（关键词）；reasonType；page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public PageResult<ReportAdminDto> getReportsByStatus(Byte status, String keyword, Byte reasonType, long page, long pageSize) {
        if (status == null || status < 0 || status > 2) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "举报状态不合法");
        }
        if (reasonType != null && (reasonType < 1 || reasonType > 4)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "举报原因类型不合法");
        }
        long normalizedPage = Math.max(1, page);
        long normalizedPageSize = Math.max(1, pageSize);
        String normalizedKeyword = keyword == null ? "" : keyword.trim();

        List<Long> reporterIds = Collections.emptyList();
        List<Long> artworkIds = Collections.emptyList();
        List<Long> commentIds = Collections.emptyList();
        List<Long> targetUserIds = Collections.emptyList();

        if (!normalizedKeyword.isBlank()) {
            reporterIds = userMapper.selectList(
                    new LambdaQueryWrapper<User>()
                            .like(User::getUsername, normalizedKeyword)
                            .select(User::getId)
            ).stream().map(User::getId).toList();

            artworkIds = artworkMapper.selectList(
                    new LambdaQueryWrapper<Artwork>()
                            .like(Artwork::getTitle, normalizedKeyword)
                            .select(Artwork::getId)
            ).stream().map(Artwork::getId).toList();

            commentIds = commentMapper.selectList(
                    new LambdaQueryWrapper<Comment>()
                            .like(Comment::getContent, normalizedKeyword)
                            .select(Comment::getId)
            ).stream().map(Comment::getId).toList();

            targetUserIds = userMapper.selectList(
                    new LambdaQueryWrapper<User>()
                            .like(User::getUsername, normalizedKeyword)
                            .select(User::getId)
            ).stream().map(User::getId).toList();

            if (reporterIds.isEmpty() && artworkIds.isEmpty() && commentIds.isEmpty() && targetUserIds.isEmpty()) {
                return emptyReportAdminPage(normalizedPage, normalizedPageSize);
            }
        }

        LambdaQueryWrapper<Report> baseWrapper = new LambdaQueryWrapper<Report>()
                .eq(Report::getStatus, status)
                .eq(reasonType != null, Report::getReasonType, reasonType);

        if (!normalizedKeyword.isBlank()) {
            List<Long> finalReporterIds = reporterIds;
            List<Long> finalArtworkIds = artworkIds;
            List<Long> finalCommentIds = commentIds;
            List<Long> finalTargetUserIds = targetUserIds;
            baseWrapper.and(w -> {
                boolean appended = false;
                if (!finalReporterIds.isEmpty()) {
                    w.in(Report::getReporterId, finalReporterIds);
                    appended = true;
                }
                if (!finalArtworkIds.isEmpty()) {
                    if (appended) w.or();
                    w.eq(Report::getTargetType, (byte) 1).in(Report::getTargetId, finalArtworkIds);
                    appended = true;
                }
                if (!finalCommentIds.isEmpty()) {
                    if (appended) w.or();
                    w.eq(Report::getTargetType, (byte) 2).in(Report::getTargetId, finalCommentIds);
                    appended = true;
                }
                if (!finalTargetUserIds.isEmpty()) {
                    if (appended) w.or();
                    w.eq(Report::getTargetType, (byte) 3).in(Report::getTargetId, finalTargetUserIds);
                }
            });
        }

        long total = reportMapper.selectCount(baseWrapper);
        List<Long> pagedReporterIds = reporterIds;
        List<Long> pagedArtworkIds = artworkIds;
        List<Long> pagedCommentIds = commentIds;
        List<Long> pagedTargetUserIds = targetUserIds;
        List<Report> reports = total == 0
                ? List.of()
                : reportMapper.selectList(
                        new LambdaQueryWrapper<Report>()
                                .eq(Report::getStatus, status)
                                .eq(reasonType != null, Report::getReasonType, reasonType)
                                .and(!normalizedKeyword.isBlank(), w -> {
                                    boolean appended = false;
                                    if (!pagedReporterIds.isEmpty()) {
                                        w.in(Report::getReporterId, pagedReporterIds);
                                        appended = true;
                                    }
                                    if (!pagedArtworkIds.isEmpty()) {
                                        if (appended) w.or();
                                        w.eq(Report::getTargetType, (byte) 1).in(Report::getTargetId, pagedArtworkIds);
                                        appended = true;
                                    }
                                    if (!pagedCommentIds.isEmpty()) {
                                        if (appended) w.or();
                                        w.eq(Report::getTargetType, (byte) 2).in(Report::getTargetId, pagedCommentIds);
                                        appended = true;
                                    }
                                    if (!pagedTargetUserIds.isEmpty()) {
                                        if (appended) w.or();
                                        w.eq(Report::getTargetType, (byte) 3).in(Report::getTargetId, pagedTargetUserIds);
                                    }
                                })
                                .orderByDesc(Report::getCreateTime)
                                .last("limit " + ((normalizedPage - 1) * normalizedPageSize) + "," + normalizedPageSize)
                );

        PageResult<ReportAdminDto> result = new PageResult<>();
        result.setPage(normalizedPage);
        result.setPageSize(normalizedPageSize);
        result.setTotal(total);
        result.setTotalPages(total == 0 ? 0 : (total + normalizedPageSize - 1) / normalizedPageSize);
        result.setRecords(reports.stream().map(this::toAdminDto).toList());
        return result;
    }

/**
 * 作用：处理emptyReportAdminPage相关逻辑。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    private PageResult<ReportAdminDto> emptyReportAdminPage(long page, long pageSize) {
        PageResult<ReportAdminDto> result = new PageResult<>();
        result.setPage(page);
        result.setPageSize(pageSize);
        result.setTotal(0);
        result.setTotalPages(0);
        result.setRecords(List.of());
        return result;
    }

/**
 * 作用：获取待处理举报数量。
 * 输入：无。
 * 输出：Long 类型结果。
 */
    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public Long getPendingReportCount() {
        return reportMapper.selectCount(
                new LambdaQueryWrapper<Report>()
                        .eq(Report::getStatus, (byte) 0)
        );
    }

/**
 * 作用：处理processReport相关逻辑。
 * 输入：id（主键ID）；status（状态值）；rejectArtwork；deleteComment；banUser；reason（原因说明）；processRemark。
 * 输出：无返回值。
 */
    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void processReport(Long id, Byte status, Boolean rejectArtwork, Boolean deleteComment, Boolean banUser, String reason, String processRemark) {
        if (status == null || (status != 1 && status != 2)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "处理状态不合法");
        }

        Report report = reportMapper.selectById(id);
        if (report == null) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "未找到举报记录");
        }
        if (report.getStatus() != null && report.getStatus() != 0) {
            throw new BusinessException(ResultCode.DUPLICATE_RECORD, "该举报已处理");
        }

        String normalizedProcessRemark = normalizeText(processRemark);
        String processedAction = null;
        if (Boolean.TRUE.equals(rejectArtwork)) {
            rejectReportedArtwork(report, reason, normalizedProcessRemark);
            processedAction = "ARTWORK_REJECT";
        } else if (Boolean.TRUE.equals(deleteComment)) {
            deleteReportedComment(report);
            processedAction = "COMMENT_DELETE";
        } else if (Boolean.TRUE.equals(banUser)) {
            banReportedUser(report);
            processedAction = "USER_BAN";
        }

        int changedLines = reportMapper.update(
                null,
                new LambdaUpdateWrapper<Report>()
                        .eq(Report::getId, id)
                        .eq(Report::getStatus, (byte) 0)
                        .set(Report::getStatus, status)
                        .set(Report::getAdminId, requireCurrentUserId())
                        .set(Report::getProcessRemark, normalizedProcessRemark)
                        .set(Report::getProcessedTime, LocalDateTime.now())
                        .set(Report::getContent, buildProcessedContent(report.getContent(), processedAction, report))
        );
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "举报处理失败");
        }
    }

/**
 * 作用：撤销process。
 * 输入：id（主键ID）。
 * 输出：无返回值。
 */
    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void undoProcess(Long id) {
        Report report = reportMapper.selectById(id);
        if (report == null) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "未找到举报记录");
        }
        if (report.getStatus() == null || report.getStatus() == 0) {
            throw new BusinessException(ResultCode.DUPLICATE_RECORD, "该举报当前就是待处理状态");
        }

        if (report.getStatus() == 1) {
            restoreReportedArtworkIfNeeded(report);
            restoreReportedCommentIfNeeded(report);
            restoreReportedUserIfNeeded(report);
        }

        int changedLines = reportMapper.update(
                null,
                new LambdaUpdateWrapper<Report>()
                        .eq(Report::getId, id)
                        .set(Report::getStatus, (byte) 0)
                        .set(Report::getAdminId, null)
                        .set(Report::getProcessRemark, null)
                        .set(Report::getProcessedTime, null)
                        .set(Report::getContent, sanitizeReportContent(report.getContent()))
        );
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "撤销处理失败");
        }
    }

/**
 * 作用：校验举报target。
 * 输入：report；reporterId。
 * 输出：无返回值。
 */
    private void validateReportTarget(Report report, Long reporterId) {
        if (report.getTargetType() == 1) {
            Artwork artwork = artworkMapper.selectById(report.getTargetId());
            if (artwork == null) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "指定作品不存在");
            }
            if (reporterId.equals(artwork.getAuthorId())) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "不能举报自己的作品");
            }
            return;
        }
        if (report.getTargetType() == 2) {
            Comment comment = commentMapper.selectById(report.getTargetId());
            if (comment == null) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "指定评论不存在");
            }
            if (reporterId.equals(comment.getUserId())) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "不能举报自己的评论");
            }
            return;
        }
        if (report.getTargetType() == 3) {
            User user = userMapper.selectById(report.getTargetId());
            if (user == null) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "指定用户不存在");
            }
            if (reporterId.equals(user.getId())) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "不能举报自己");
            }
            return;
        }
        throw new BusinessException(ResultCode.PARAM_ERROR, "暂不支持该举报类型");
    }

/**
 * 作用：处理toAdminDto相关逻辑。
 * 输入：report。
 * 输出：ReportAdminDto 类型结果。
 */
    private ReportAdminDto toAdminDto(Report report) {
        ReportAdminDto dto = new ReportAdminDto();
        dto.setId(report.getId());
        dto.setReporterId(report.getReporterId());
        dto.setTargetId(report.getTargetId());
        dto.setTargetType(report.getTargetType());
        dto.setReasonType(report.getReasonType());
        dto.setContent(sanitizeReportContent(report.getContent()));
        dto.setEvidenceInfo(report.getEvidenceInfo());
        dto.setStatus(report.getStatus());
        dto.setAdminId(report.getAdminId());
        dto.setProcessRemark(report.getProcessRemark());
        dto.setProcessedTime(report.getProcessedTime());
        dto.setCreateTime(report.getCreateTime());
        dto.setProcessedAction(extractProcessedAction(report.getContent()));

        User reporter = userMapper.selectById(report.getReporterId());
        if (reporter != null) {
            dto.setReporterName(reporter.getUsername());
            dto.setReporterAvatar(reporter.getAvatar());
        }

        if (report.getTargetType() == 1) {
            Artwork artwork = artworkMapper.selectById(report.getTargetId());
            if (artwork != null) {
                dto.setTargetTitle(artwork.getTitle());
                dto.setTargetAuthorId(artwork.getAuthorId());
                dto.setTargetCoverResourceId(artwork.getCoverResourceId());
                dto.setTargetArtworkType(artwork.getType());
                dto.setTookDownArtwork("ARTWORK_REJECT".equals(dto.getProcessedAction()));

                User author = userMapper.selectById(artwork.getAuthorId());
                if (author != null) {
                    dto.setTargetAuthorName(author.getUsername());
                }
            }
        } else if (report.getTargetType() == 2) {
            Comment comment = commentMapper.selectById(report.getTargetId());
            if (comment != null) {
                dto.setTargetTitle(buildCommentTitle(comment.getContent()));
                dto.setTargetArtworkId(comment.getArtworkId());

                User commentAuthor = userMapper.selectById(comment.getUserId());
                if (commentAuthor != null) {
                    dto.setTargetAuthorId(commentAuthor.getId());
                    dto.setTargetAuthorName(commentAuthor.getUsername());
                    dto.setTargetAvatar(commentAuthor.getAvatar());
                }

                Artwork artwork = artworkMapper.selectById(comment.getArtworkId());
                if (artwork != null) {
                    dto.setTargetCoverResourceId(artwork.getCoverResourceId());
                    dto.setTargetArtworkType(artwork.getType());
                }
            } else {
                dto.setTargetTitle("评论已删除");
                dto.setTargetArtworkId(extractLongMeta(report.getContent(), "ARTWORK"));
            }
        } else if (report.getTargetType() == 3) {
            User targetUser = userMapper.selectById(report.getTargetId());
            if (targetUser != null) {
                dto.setTargetTitle(targetUser.getUsername());
                dto.setTargetAuthorId(targetUser.getId());
                dto.setTargetAuthorName("用户主页");
                dto.setTargetAvatar(targetUser.getAvatar());
            } else {
                dto.setTargetTitle("用户已不存在");
            }
        }

        return dto;
    }

/**
 * 作用：审核驳回reported作品。
 * 输入：report；reason（原因说明）；processRemark。
 * 输出：无返回值。
 */
    private void rejectReportedArtwork(Report report, String reason, String processRemark) {
        if (report.getTargetType() != 1) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "当前举报类型不支持联动下架");
        }
        Artwork artwork = artworkMapper.selectById(report.getTargetId());
        if (artwork == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "指定作品不存在");
        }

        int changedLines = artworkMapper.update(
                null,
                new LambdaUpdateWrapper<Artwork>()
                        .eq(Artwork::getId, artwork.getId())
                        .set(Artwork::getStatus, ArtworkStatus.REJECTED)
        );
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "联动下架作品失败");
        }

        saveAuditLog(report.getId(), artwork.getId(), reason);
        saveRejectNotification(artwork, reason);
    }

/**
 * 作用：保存审核记录。
 * 输入：reportId（举报ID）；artworkId（作品ID）；reason（原因说明）。
 * 输出：无返回值。
 */
    private void saveAuditLog(Long reportId, Long artworkId, String reason) {
        AuditLog auditLog = new AuditLog();
        auditLog.setArtworkId(artworkId);
        auditLog.setAdminId(requireCurrentUserId());
        auditLog.setStatus((byte) 2);
        auditLog.setReason(buildReportAuditReason(reportId, reason));
        auditLog.setAuditTime(LocalDateTime.now());
        int changedLines = auditLogMapper.insert(auditLog);
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "举报下架记录保存失败");
        }
    }

/**
 * 作用：保存reject通知。
 * 输入：artwork（作品对象）；reason（原因说明）。
 * 输出：无返回值。
 */
    private void saveRejectNotification(Artwork artwork, String reason) {
        Notification notification = new Notification();
        notification.setReceiverId(artwork.getAuthorId());
        notification.setSenderId(requireCurrentUserId());
        notification.setActionType((byte) 5);
        notification.setTitle("作品因举报处理被下架");
        notification.setContent("你的作品《" + artwork.getTitle() + "》因举报处理被下架，请查看版权或违规说明"
                + ((reason == null || reason.isBlank()) ? "" : "。处理备注：" + reason.trim()));
        notification.setTargetType((byte) 1);
        notification.setTargetId(artwork.getId());
        notification.setIsRead((byte) 0);
        int changedLines = notificationMapper.insert(notification);
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "举报下架通知发送失败");
        }
    }

/**
 * 作用：处理restoreReportedArtworkIfNeeded相关逻辑。
 * 输入：report。
 * 输出：无返回值。
 */
    private void restoreReportedArtworkIfNeeded(Report report) {
        if (report.getTargetType() != 1) {
            return;
        }

        Artwork artwork = artworkMapper.selectById(report.getTargetId());
        if (artwork == null) {
            return;
        }

        AuditLog latestAuditLog = auditLogMapper.selectOne(
                new LambdaQueryWrapper<AuditLog>()
                        .eq(AuditLog::getArtworkId, artwork.getId())
                        .orderByDesc(AuditLog::getAuditTime)
                        .last("limit 1")
        );

        if (latestAuditLog == null || latestAuditLog.getStatus() == null || latestAuditLog.getStatus() != 2) {
            return;
        }

        Long linkedReportId = extractReportId(latestAuditLog.getReason());
        if (linkedReportId == null || !linkedReportId.equals(report.getId())) {
            return;
        }

        int changedLines = artworkMapper.update(
                null,
                new LambdaUpdateWrapper<Artwork>()
                        .eq(Artwork::getId, artwork.getId())
                        .set(Artwork::getStatus, ArtworkStatus.APPROVED)
        );
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "恢复作品状态失败");
        }

        AuditLog auditLog = new AuditLog();
        auditLog.setArtworkId(artwork.getId());
        auditLog.setAdminId(requireCurrentUserId());
        auditLog.setStatus((byte) 1);
        auditLog.setReason("举报处理已撤销，作品恢复可见");
        auditLog.setAuditTime(LocalDateTime.now());
        if (auditLogMapper.insert(auditLog) <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "恢复审核记录保存失败");
        }

        saveRestoreNotification(artwork);
    }

/**
 * 作用：保存restore通知。
 * 输入：artwork（作品对象）。
 * 输出：无返回值。
 */
    private void saveRestoreNotification(Artwork artwork) {
        Notification notification = new Notification();
        notification.setReceiverId(artwork.getAuthorId());
        notification.setSenderId(requireCurrentUserId());
        notification.setActionType((byte) 5);
        notification.setTitle("作品恢复可见");
        notification.setContent("你的作品《" + artwork.getTitle() + "》对应的举报处理已撤销，作品已恢复可见");
        notification.setTargetType((byte) 1);
        notification.setTargetId(artwork.getId());
        notification.setIsRead((byte) 0);
        if (notificationMapper.insert(notification) <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "恢复通知发送失败");
        }
    }

/**
 * 作用：构建举报审核原因。
 * 输入：reportId（举报ID）；reason（原因说明）。
 * 输出：String 类型结果。
 */
    private String buildReportAuditReason(Long reportId, String reason) {
        String displayReason = reason == null || reason.isBlank() ? "作品因举报处理被下架" : reason.trim();
        return REPORT_AUDIT_PREFIX + reportId + "]" + displayReason;
    }

/**
 * 作用：处理sanitizeAuditReason相关逻辑。
 * 输入：reason（原因说明）。
 * 输出：String 类型结果。
 */
    public static String sanitizeAuditReason(String reason) {
        if (reason == null) {
            return null;
        }
        if (!reason.startsWith(REPORT_AUDIT_PREFIX)) {
            return reason;
        }
        int endIndex = reason.indexOf(']');
        if (endIndex < 0 || endIndex + 1 >= reason.length()) {
            return reason;
        }
        return reason.substring(endIndex + 1);
    }

/**
 * 作用：处理isReportAuditReason相关逻辑。
 * 输入：reason（原因说明）。
 * 输出：布尔判断结果。
 */
    public static boolean isReportAuditReason(String reason) {
        return reason != null && reason.startsWith(REPORT_AUDIT_PREFIX);
    }

/**
 * 作用：提取举报ID。
 * 输入：reason（原因说明）。
 * 输出：Long 类型结果。
 */
    public static Long extractReportId(String reason) {
        if (reason == null || !reason.startsWith(REPORT_AUDIT_PREFIX)) {
            return null;
        }
        int endIndex = reason.indexOf(']');
        if (endIndex < 0) {
            return null;
        }
        try {
            return Long.parseLong(reason.substring(REPORT_AUDIT_PREFIX.length(), endIndex));
        } catch (NumberFormatException e) {
            return null;
        }
    }

/**
 * 作用：处理hasLinkedReportAuditLog相关逻辑。
 * 输入：reportId（举报ID）；artworkId（作品ID）。
 * 输出：布尔判断结果。
 */
    private boolean hasLinkedReportAuditLog(Long reportId, Long artworkId) {
        if (reportId == null || artworkId == null) {
            return false;
        }
        return auditLogMapper.selectCount(
                new LambdaQueryWrapper<AuditLog>()
                        .eq(AuditLog::getArtworkId, artworkId)
                        .likeRight(AuditLog::getReason, REPORT_AUDIT_PREFIX + reportId + "]")
        ) > 0;
    }

/**
 * 作用：处理matchKeyword相关逻辑。
 * 输入：item；keyword（关键词）。
 * 输出：布尔判断结果。
 */
    private boolean matchKeyword(ReportAdminDto item, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        return containsIgnoreCase(item.getTargetTitle(), keyword)
                || containsIgnoreCase(item.getReporterName(), keyword);
    }

/**
 * 作用：处理containsIgnoreCase相关逻辑。
 * 输入：text；keyword（关键词）。
 * 输出：布尔判断结果。
 */
    private boolean containsIgnoreCase(String text, String keyword) {
        return text != null && text.toLowerCase().contains(keyword);
    }

/**
 * 作用：构建评论title。
 * 输入：content（内容）。
 * 输出：String 类型结果。
 */
    private String buildCommentTitle(String content) {
        if (content == null || content.isBlank()) {
            return "评论内容";
        }
        String normalized = content.trim();
        return normalized.length() > 24 ? normalized.substring(0, 24) + "..." : normalized;
    }

/**
 * 作用：删除reported评论。
 * 输入：report。
 * 输出：无返回值。
 */
    private void deleteReportedComment(Report report) {
        if (report.getTargetType() != 2) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "当前举报类型不支持删除评论");
        }
        Comment comment = commentMapper.selectById(report.getTargetId());
        if (comment == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "指定评论不存在");
        }
        int changedLines = commentMapper.update(
                null,
                new LambdaUpdateWrapper<Comment>()
                        .eq(Comment::getId, comment.getId())
                        .set(Comment::getIsDeleted, (byte) 1)
        );
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "删除评论失败");
        }
        saveTargetNotification(comment.getUserId(), "评论因举报处理被删除", "你发布的一条评论因举报处理被删除，请留意社区规范或申诉说明");
    }

/**
 * 作用：处理banReportedUser相关逻辑。
 * 输入：report。
 * 输出：无返回值。
 */
    private void banReportedUser(Report report) {
        if (report.getTargetType() != 3) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "当前举报类型不支持封禁用户");
        }
        User user = userMapper.selectById(report.getTargetId());
        if (user == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "指定用户不存在");
        }
        int changedLines = userMapper.update(
                null,
                new LambdaUpdateWrapper<User>()
                        .eq(User::getId, user.getId())
                        .set(User::getStatus, (byte) 1)
        );
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "封禁用户失败");
        }
        saveTargetNotification(user.getId(), "账号因举报处理被封禁", "你的账号因举报处理已被封禁，如有异议可联系平台申诉");
    }

/**
 * 作用：处理restoreReportedCommentIfNeeded相关逻辑。
 * 输入：report。
 * 输出：无返回值。
 */
    private void restoreReportedCommentIfNeeded(Report report) {
        if (!"COMMENT_DELETE".equals(extractProcessedAction(report.getContent()))) {
            return;
        }
        int changedLines = commentMapper.update(
                null,
                new LambdaUpdateWrapper<Comment>()
                        .eq(Comment::getId, report.getTargetId())
                        .set(Comment::getIsDeleted, (byte) 0)
        );
        if (changedLines > 0) {
            Comment comment = commentMapper.selectById(report.getTargetId());
            if (comment != null) {
                saveTargetNotification(comment.getUserId(), "评论恢复显示", "你的评论对应的举报处理已撤销，评论已恢复显示");
            }
        }
    }

/**
 * 作用：处理restoreReportedUserIfNeeded相关逻辑。
 * 输入：report。
 * 输出：无返回值。
 */
    private void restoreReportedUserIfNeeded(Report report) {
        if (!"USER_BAN".equals(extractProcessedAction(report.getContent()))) {
            return;
        }
        int changedLines = userMapper.update(
                null,
                new LambdaUpdateWrapper<User>()
                        .eq(User::getId, report.getTargetId())
                        .set(User::getStatus, (byte) 0)
        );
        if (changedLines > 0) {
            saveTargetNotification(report.getTargetId(), "账号恢复正常", "你的账号对应的举报处理已撤销，当前已恢复正常状态");
        }
    }

/**
 * 作用：保存target通知。
 * 输入：receiverId；title（标题）；content（内容）。
 * 输出：无返回值。
 */
    private void saveTargetNotification(Long receiverId, String title, String content) {
        if (receiverId == null) {
            return;
        }
        Notification notification = new Notification();
        notification.setReceiverId(receiverId);
        notification.setSenderId(requireCurrentUserId());
        notification.setActionType((byte) 5);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setTargetType((byte) 3);
        notification.setTargetId(receiverId);
        notification.setIsRead((byte) 0);
        if (notificationMapper.insert(notification) <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "通知发送失败");
        }
    }

/**
 * 作用：构建processedcontent。
 * 输入：originalContent；action；report。
 * 输出：String 类型结果。
 */
    private String buildProcessedContent(String originalContent, String action, Report report) {
        String content = sanitizeReportContent(originalContent);
        if (action == null || action.isBlank()) {
            return content;
        }
        StringBuilder builder = new StringBuilder(REPORT_ACTION_PREFIX)
                .append(action);
        if ("COMMENT_DELETE".equals(action)) {
            Comment comment = commentMapper.selectById(report.getTargetId());
            if (comment != null) {
                builder.append("|ARTWORK:").append(comment.getArtworkId());
            }
        }
        builder.append("]");
        if (content != null) {
            builder.append(content);
        }
        return builder.toString();
    }

/**
 * 作用：提取processedaction。
 * 输入：content（内容）。
 * 输出：String 类型结果。
 */
    private String extractProcessedAction(String content) {
        if (content == null || !content.startsWith(REPORT_ACTION_PREFIX)) {
            return null;
        }
        int endIndex = content.indexOf(']');
        if (endIndex < 0) {
            return null;
        }
        String header = content.substring(REPORT_ACTION_PREFIX.length(), endIndex);
        int sep = header.indexOf('|');
        return sep >= 0 ? header.substring(0, sep) : header;
    }

/**
 * 作用：提取longmeta。
 * 输入：content（内容）；key。
 * 输出：Long 类型结果。
 */
    private Long extractLongMeta(String content, String key) {
        if (content == null || !content.startsWith(REPORT_ACTION_PREFIX)) {
            return null;
        }
        int endIndex = content.indexOf(']');
        if (endIndex < 0) {
            return null;
        }
        String header = content.substring(REPORT_ACTION_PREFIX.length(), endIndex);
        for (String part : header.split("\\|")) {
            if (part.startsWith(key + ":")) {
                try {
                    return Long.parseLong(part.substring((key + ":").length()));
                } catch (NumberFormatException e) {
                    return null;
                }
            }
        }
        return null;
    }

/**
 * 作用：处理sanitizeReportContent相关逻辑。
 * 输入：content（内容）。
 * 输出：String 类型结果。
 */
    private String sanitizeReportContent(String content) {
        if (content == null) {
            return null;
        }
        if (!content.startsWith(REPORT_ACTION_PREFIX)) {
            return content;
        }
        int endIndex = content.indexOf(']');
        if (endIndex < 0 || endIndex + 1 >= content.length()) {
            return "";
        }
        return content.substring(endIndex + 1);
    }

/**
 * 作用：规范化text。
 * 输入：value。
 * 输出：String 类型结果。
 */
    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

/**
 * 作用：处理requireCurrentUserId相关逻辑。
 * 输入：无。
 * 输出：Long 类型结果。
 */
    private Long requireCurrentUserId() {
        Long currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new BusinessException(ResultCode.NOT_LOGIN, "请先登录");
        }
        return currentUserId;
    }
}
