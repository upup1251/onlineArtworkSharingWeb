package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upupup.onlineartsharingweb.dto.PageResult;
import com.upupup.onlineartsharingweb.dto.SupportConversationOpenResult;
import com.upupup.onlineartsharingweb.dto.SupportForwardMessagePayload;
import com.upupup.onlineartsharingweb.enums.ArtworkStatus;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.except.BusinessException;
import com.upupup.onlineartsharingweb.mapper.ArtworkMapper;
import com.upupup.onlineartsharingweb.mapper.AuditLogMapper;
import com.upupup.onlineartsharingweb.mapper.ChatConversationMapper;
import com.upupup.onlineartsharingweb.mapper.ChatMessageMapper;
import com.upupup.onlineartsharingweb.mapper.CommentMapper;
import com.upupup.onlineartsharingweb.mapper.NotificationMapper;
import com.upupup.onlineartsharingweb.mapper.ReportMapper;
import com.upupup.onlineartsharingweb.mapper.UserMapper;
import com.upupup.onlineartsharingweb.pojo.Artwork;
import com.upupup.onlineartsharingweb.pojo.AuditLog;
import com.upupup.onlineartsharingweb.pojo.ChatConversation;
import com.upupup.onlineartsharingweb.pojo.ChatMessage;
import com.upupup.onlineartsharingweb.pojo.Comment;
import com.upupup.onlineartsharingweb.pojo.Notification;
import com.upupup.onlineartsharingweb.pojo.Report;
import com.upupup.onlineartsharingweb.pojo.User;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upupup.onlineartsharingweb.security.SecurityUtils;
import com.upupup.onlineartsharingweb.service.IChatConversationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * <p>
 * 私信会话表 服务实现类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Service
public class ChatConversationServiceImpl extends ServiceImpl<ChatConversationMapper, ChatConversation> implements IChatConversationService {
    private static final String SUPPORT_FORWARD_PREFIX = "__SUPPORT_FORWARD__";

    @Autowired
    ChatConversationMapper chatConversationMapper;

    @Autowired
    ChatMessageMapper chatMessageMapper;
    @Autowired
    ArtworkMapper artworkMapper;
    @Autowired
    AuditLogMapper auditLogMapper;
    @Autowired
    CommentMapper commentMapper;
    @Autowired
    NotificationMapper notificationMapper;
    @Autowired
    ReportMapper reportMapper;
    @Autowired
    UserMapper userMapper;
    @Autowired
    SecurityUtils securityUtils;
    @Autowired
    ObjectMapper objectMapper;

    @Value("${support-chat.user-id:0}")
    private long configuredSupportUserId;

/**
 * 作用：获取all会话。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    @Override
    public PageResult<ChatConversation> getAllConversations(long page, long pageSize) {
        Long userId = requireCurrentUserId();
        long normalizedPage = Math.max(1, page);
        long normalizedPageSize = Math.max(1, pageSize);
        LambdaQueryWrapper<ChatConversation> baseWrapper = new LambdaQueryWrapper<ChatConversation>()
                .and(w -> w.eq(ChatConversation::getUser1Id, userId)
                        .or()
                        .eq(ChatConversation::getUser2Id, userId));
        long total = chatConversationMapper.selectCount(baseWrapper);

        if (total == 0) {
            return buildPageResult(Collections.emptyList(), normalizedPage, normalizedPageSize, 0);
        }

        long offset = (normalizedPage - 1) * normalizedPageSize;
        if (offset >= total) {
            return buildPageResult(Collections.emptyList(), normalizedPage, normalizedPageSize, total);
        }

        List<ChatConversation> chatConversations = chatConversationMapper.selectList(
                new LambdaQueryWrapper<ChatConversation>()
                        .and(w -> w.eq(ChatConversation::getUser1Id, userId)
                                .or()
                                .eq(ChatConversation::getUser2Id, userId))
                        .orderByDesc(ChatConversation::getLastMessageTime)
                        .orderByDesc(ChatConversation::getCreateTime)
                        .last("limit " + offset + "," + normalizedPageSize)
        );
        return buildPageResult(chatConversations, normalizedPage, normalizedPageSize, total);
    }

/**
 * 作用：新增会话。
 * 输入：id（主键ID）。
 * 输出：无返回值。
 */
    @Override
    public void addConversation(Long id) {
        Long userId = requireCurrentUserId();
        if (userId.equals(id)) {
            throw new BusinessException(ResultCode.SQL_ERROR, "不能创建与自己的消息列表");
        }
        ChatConversation chatConversation = newConversationSkeleton(userId, id);
        int changedLines;
        try {
            changedLines = chatConversationMapper.insert(chatConversation);
        }catch (DuplicateKeyException e){
            throw new BusinessException(ResultCode.DUPLICATE_RECORD,"不能重复创建消息列表");
        }
        if (changedLines == 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"消息列表创建失败");
        }
    }

/**
 * 作用：获取消息按条件会话ID。
 * 输入：id（主键ID）；page（页码）；pageSize（每页数量）；latestFirst。
 * 输出：分页结果对象。
 */
    @Override
    public PageResult<ChatMessage> getMessagesByConversationId(Long id, long page, long pageSize, boolean latestFirst) {
        ChatConversation conversation = chatConversationMapper.selectById(id);
        Long currentUserId = requireCurrentUserId();
        if (conversation == null || !isConversationParticipant(conversation, currentUserId)) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"未找到相关消息列表");
        }

        long normalizedPage = Math.max(1, page);
        long normalizedPageSize = Math.max(1, pageSize);
        long total = chatMessageMapper.selectCount(
                new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getConversationId, id)
                        .eq(ChatMessage::getIsDeleted, 0)
        );

        if (total == 0) {
            return buildPageResult(Collections.emptyList(), normalizedPage, normalizedPageSize, 0);
        }

        long offset = (normalizedPage - 1) * normalizedPageSize;
        if (offset >= total) {
            return buildPageResult(Collections.emptyList(), normalizedPage, normalizedPageSize, total);
        }

        List<ChatMessage> messages = chatMessageMapper.selectList(
                new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getConversationId,id)
                        .eq(ChatMessage::getIsDeleted,0)
                        .orderBy(latestFirst, false, ChatMessage::getSendTime)
                        .orderBy(!latestFirst, true, ChatMessage::getSendTime)
                        .last("limit " + offset + "," + normalizedPageSize)
        );
        return buildPageResult(messages, normalizedPage, normalizedPageSize, total);
    }

/**
 * 作用：发送消息。
 * 输入：chatMessage（消息对象）。
 * 输出：无返回值。
 */
    @Override
    public void sendMessage(ChatMessage chatMessage) {
        Long currentUserId = requireCurrentUserId();
        ChatConversation conversation = chatConversationMapper.selectById(chatMessage.getConversationId());
        if (conversation == null || !isConversationParticipant(conversation, currentUserId)) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "未找到相关消息列表");
        }

        Long receiverId = getOtherUserId(conversation, currentUserId);
        if (receiverId == null) {
            throw new BusinessException(ResultCode.SQL_ERROR, "消息发送失败");
        }

        chatMessage.setSenderId(currentUserId);
        chatMessage.setReceiverId(receiverId);
        chatMessage.setIsRead((byte) 0);
        chatMessage.setIsDeleted((byte) 0);
        chatMessage.setSendTime(LocalDateTime.now());

        int changedLines = chatMessageMapper.insert(chatMessage);
        if (changedLines == 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"消息发送失败");
        }

        LambdaUpdateWrapper<ChatConversation> updateWrapper = new LambdaUpdateWrapper<ChatConversation>()
                .eq(ChatConversation::getId, conversation.getId())
                .set(ChatConversation::getLastMessage, chatMessage.getContent())
                .set(ChatConversation::getLastMessageTime, chatMessage.getSendTime());

        if (conversation.getUser1Id().equals(receiverId)) {
            updateWrapper.set(ChatConversation::getUser1Unread, conversation.getUser1Unread() + 1);
        } else {
            updateWrapper.set(ChatConversation::getUser2Unread, conversation.getUser2Unread() + 1);
        }

        if (chatConversationMapper.update(null, updateWrapper) == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR,"会话更新失败");
        }
    }

/**
 * 作用：构建分页result。
 * 输入：records；page（页码）；pageSize（每页数量）；total。
 * 输出：<T> PageResult<T> 类型结果。
 */
    private <T> PageResult<T> buildPageResult(List<T> records, long page, long pageSize, long total) {
        PageResult<T> result = new PageResult<>();
        result.setPage(page);
        result.setPageSize(pageSize);
        result.setTotal(total);
        result.setTotalPages(total == 0 ? 0 : (total + pageSize - 1) / pageSize);
        result.setRecords(records == null ? Collections.emptyList() : records);
        return result;
    }

/**
 * 作用：处理readMessageByMessageId相关逻辑。
 * 输入：id（主键ID）。
 * 输出：无返回值。
 */
    @Override
    public void readMessageByMessageId(Long id) {
        Long currentUserId = requireCurrentUserId();
        ChatMessage message = chatMessageMapper.selectById(id);
        if (message == null || !currentUserId.equals(message.getReceiverId())) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"未找到相关消息");
        }
        if (message.getIsRead() != null && message.getIsRead() == 1) {
            return;
        }

        int changedLines = chatMessageMapper.update(
                null,
                new LambdaUpdateWrapper<ChatMessage>()
                        .eq(ChatMessage::getId,id)
                        .eq(ChatMessage::getIsRead,0)
                        .set(ChatMessage::getIsRead,1)
        );
        if (changedLines == 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"消息已读发送失败");
        }

        ChatConversation conversation = chatConversationMapper.selectById(message.getConversationId());
        if (conversation == null) {
            return;
        }

        LambdaUpdateWrapper<ChatConversation> updateWrapper = new LambdaUpdateWrapper<ChatConversation>()
                .eq(ChatConversation::getId, conversation.getId());

        if (conversation.getUser1Id().equals(currentUserId)) {
            updateWrapper.setSql("user1_unread = CASE WHEN user1_unread > 0 THEN user1_unread - 1 ELSE 0 END");
        } else if (conversation.getUser2Id().equals(currentUserId)) {
            updateWrapper.setSql("user2_unread = CASE WHEN user2_unread > 0 THEN user2_unread - 1 ELSE 0 END");
        } else {
            return;
        }

        chatConversationMapper.update(null, updateWrapper);
    }

/**
 * 作用：转发通知to客服。
 * 输入：notificationId（通知ID）。
 * 输出：SupportConversationOpenResult 类型结果。
 */
    @Override
    public SupportConversationOpenResult forwardNotificationToSupport(Long notificationId) {
        if (notificationId == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "通知不存在");
        }

        Long currentUserId = requireCurrentUserId();
        Notification notification = notificationMapper.selectById(notificationId);
        if (notification == null || !currentUserId.equals(notification.getReceiverId())) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "未找到对应通知");
        }

        Long supportUserId = resolveSupportUserId();
        if (supportUserId.equals(currentUserId)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "当前账号已是客服账号");
        }

        ChatConversation conversation = findConversationBetween(currentUserId, supportUserId);
        if (conversation == null) {
            conversation = newConversationSkeleton(currentUserId, supportUserId);
            try {
                if (chatConversationMapper.insert(conversation) <= 0) {
                    throw new BusinessException(ResultCode.SQL_ERROR, "客服会话创建失败");
                }
            } catch (DuplicateKeyException e) {
                conversation = findConversationBetween(currentUserId, supportUserId);
            }
        }
        if (conversation == null) {
            throw new BusinessException(ResultCode.SQL_ERROR, "客服会话创建失败");
        }

        LocalDateTime now = LocalDateTime.now();
        SupportForwardMessagePayload payload = buildSupportForwardPayload(notification);
        String content = serializeSupportForwardMessage(payload);
        String previewText = buildSupportForwardPreview(payload);

        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setConversationId(conversation.getId());
        chatMessage.setSenderId(currentUserId);
        chatMessage.setReceiverId(supportUserId);
        chatMessage.setContent(content);
        chatMessage.setIsRead((byte) 0);
        chatMessage.setIsDeleted((byte) 0);
        chatMessage.setSendTime(now);
        if (chatMessageMapper.insert(chatMessage) <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "通知转发失败");
        }

        LambdaUpdateWrapper<ChatConversation> updateWrapper = new LambdaUpdateWrapper<ChatConversation>()
                .eq(ChatConversation::getId, conversation.getId())
                .set(ChatConversation::getLastMessage, previewText)
                .set(ChatConversation::getLastMessageTime, now);

        if (conversation.getUser1Id().equals(supportUserId)) {
            updateWrapper.set(ChatConversation::getUser1Unread, (conversation.getUser1Unread() == null ? 0 : conversation.getUser1Unread()) + 1);
        } else {
            updateWrapper.set(ChatConversation::getUser2Unread, (conversation.getUser2Unread() == null ? 0 : conversation.getUser2Unread()) + 1);
        }

        if (chatConversationMapper.update(null, updateWrapper) == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "客服会话更新失败");
        }

        SupportConversationOpenResult result = new SupportConversationOpenResult();
        result.setConversationId(conversation.getId());
        result.setSupportUserId(supportUserId);
        return result;
    }

/**
 * 作用：转发作品appealto客服。
 * 输入：artworkId（作品ID）。
 * 输出：SupportConversationOpenResult 类型结果。
 */
    @Override
    public SupportConversationOpenResult forwardArtworkAppealToSupport(Long artworkId) {
        if (artworkId == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "作品不存在");
        }

        Long currentUserId = requireCurrentUserId();
        Artwork artwork = artworkMapper.selectById(artworkId);
        if (artwork == null || !currentUserId.equals(artwork.getAuthorId())) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "未找到对应作品");
        }
        SupportForwardMessagePayload payload = new SupportForwardMessagePayload();
        payload.setTargetType((byte) 1);
        payload.setTargetId(artwork.getId());
        payload.setArtworkId(artwork.getId());
        payload.setTargetLabel(safeLabel(artwork.getTitle(), "作品"));
        if (artwork.getStatus() == ArtworkStatus.PENDING) {
            payload.setTitle("作品待审核咨询");
            payload.setContent("作品《" + safeLabel(artwork.getTitle(), "未命名作品") + "》当前仍在审核中，请客服协助确认处理进度。");
            payload.setAuditArtworkId(artwork.getId());
            payload.setAuditStatus((byte) 1);
            return sendSupportPayload(currentUserId, payload, "转发给客服失败");
        }

        if (artwork.getStatus() != ArtworkStatus.REJECTED) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "当前作品不支持转发给客服");
        }

        AuditLog latestAuditLog = auditLogMapper.selectOne(
                new LambdaQueryWrapper<AuditLog>()
                        .eq(AuditLog::getArtworkId, artworkId)
                        .orderByDesc(AuditLog::getAuditTime)
                        .orderByDesc(AuditLog::getId)
                        .last("limit 1")
        );
        if (latestAuditLog == null) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "未找到对应处理记录");
        }

        boolean reportRemoved = ReportServiceImpl.isReportAuditReason(latestAuditLog.getReason());
        String cleanedReason = ReportServiceImpl.sanitizeAuditReason(latestAuditLog.getReason());
        payload.setTitle(reportRemoved ? "作品下架申诉" : "作品审核驳回申诉");
        payload.setContent(
                (reportRemoved
                        ? "作品《" + safeLabel(artwork.getTitle(), "未命名作品") + "》当前因举报处理被下架。"
                        : "作品《" + safeLabel(artwork.getTitle(), "未命名作品") + "》当前审核未通过。")
                        + (cleanedReason == null || cleanedReason.isBlank() ? "" : " 原因：" + cleanedReason)
        );

        if (reportRemoved) {
            payload.setReportId(ReportServiceImpl.extractReportId(latestAuditLog.getReason()));
            payload.setReportStatus((byte) 1);
        } else {
            payload.setAuditArtworkId(artwork.getId());
            payload.setAuditStatus((byte) 3);
        }

        return sendSupportPayload(currentUserId, payload, "转发给客服失败");
    }

/**
 * 作用：处理isConversationParticipant相关逻辑。
 * 输入：conversation（会话对象）；userId（用户ID）。
 * 输出：布尔判断结果。
 */
    private boolean isConversationParticipant(ChatConversation conversation, Long userId) {
        return conversation.getUser1Id().equals(userId) || conversation.getUser2Id().equals(userId);
    }

/**
 * 作用：查找会话between。
 * 输入：userA；userB。
 * 输出：ChatConversation 类型结果。
 */
    private ChatConversation findConversationBetween(Long userA, Long userB) {
        long user1Id = Math.min(userA, userB);
        long user2Id = Math.max(userA, userB);
        return chatConversationMapper.selectOne(
                new LambdaQueryWrapper<ChatConversation>()
                        .eq(ChatConversation::getUser1Id, user1Id)
                        .eq(ChatConversation::getUser2Id, user2Id)
                        .last("limit 1")
        );
    }

/**
 * 作用：处理newConversationSkeleton相关逻辑。
 * 输入：userA；userB。
 * 输出：ChatConversation 类型结果。
 */
    private ChatConversation newConversationSkeleton(Long userA, Long userB) {
        ChatConversation chatConversation = new ChatConversation();
        if (userA < userB) {
            chatConversation.setUser1Id(userA);
            chatConversation.setUser2Id(userB);
        } else {
            chatConversation.setUser1Id(userB);
            chatConversation.setUser2Id(userA);
        }
        chatConversation.setUser1Unread(0);
        chatConversation.setUser2Unread(0);
        chatConversation.setCreateTime(LocalDateTime.now());
        return chatConversation;
    }

/**
 * 作用：解析并获取客服用户ID。
 * 输入：无。
 * 输出：Long 类型结果。
 */
    private Long resolveSupportUserId() {
        if (configuredSupportUserId > 0) {
            User configuredUser = userMapper.selectById(configuredSupportUserId);
            if (configuredUser != null && configuredUser.getRole() != null && configuredUser.getRole() == 1 && configuredUser.getStatus() != null && configuredUser.getStatus() == 0) {
                return configuredSupportUserId;
            }
            throw new BusinessException(ResultCode.PARAM_ERROR, "配置的客服账号必须是正常状态的管理员");
        }

        User adminUser = userMapper.selectOne(
                new LambdaQueryWrapper<User>()
                        .eq(User::getRole, (byte) 1)
                        .eq(User::getStatus, (byte) 0)
                        .orderByAsc(User::getId)
                        .last("limit 1")
        );
        if (adminUser == null) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "当前未配置客服账号");
        }
        return adminUser.getId();
    }

    private SupportConversationOpenResult sendSupportPayload(Long currentUserId,
                                                             SupportForwardMessagePayload payload,
                                                             String failureMessage) {
        Long supportUserId = resolveSupportUserId();
        if (supportUserId.equals(currentUserId)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "当前账号已是客服账号");
        }

        ChatConversation conversation = findConversationBetween(currentUserId, supportUserId);
        if (conversation == null) {
            conversation = newConversationSkeleton(currentUserId, supportUserId);
            try {
                if (chatConversationMapper.insert(conversation) <= 0) {
                    throw new BusinessException(ResultCode.SQL_ERROR, "客服会话创建失败");
                }
            } catch (DuplicateKeyException e) {
                conversation = findConversationBetween(currentUserId, supportUserId);
            }
        }
        if (conversation == null) {
            throw new BusinessException(ResultCode.SQL_ERROR, "客服会话创建失败");
        }

        LocalDateTime now = LocalDateTime.now();
        String content = serializeSupportForwardMessage(payload);
        String previewText = buildSupportForwardPreview(payload);

        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setConversationId(conversation.getId());
        chatMessage.setSenderId(currentUserId);
        chatMessage.setReceiverId(supportUserId);
        chatMessage.setContent(content);
        chatMessage.setIsRead((byte) 0);
        chatMessage.setIsDeleted((byte) 0);
        chatMessage.setSendTime(now);
        if (chatMessageMapper.insert(chatMessage) <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, failureMessage);
        }

        LambdaUpdateWrapper<ChatConversation> updateWrapper = new LambdaUpdateWrapper<ChatConversation>()
                .eq(ChatConversation::getId, conversation.getId())
                .set(ChatConversation::getLastMessage, previewText)
                .set(ChatConversation::getLastMessageTime, now);

        if (conversation.getUser1Id().equals(supportUserId)) {
            updateWrapper.set(ChatConversation::getUser1Unread, (conversation.getUser1Unread() == null ? 0 : conversation.getUser1Unread()) + 1);
        } else {
            updateWrapper.set(ChatConversation::getUser2Unread, (conversation.getUser2Unread() == null ? 0 : conversation.getUser2Unread()) + 1);
        }

        if (chatConversationMapper.update(null, updateWrapper) == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "客服会话更新失败");
        }

        SupportConversationOpenResult result = new SupportConversationOpenResult();
        result.setConversationId(conversation.getId());
        result.setSupportUserId(supportUserId);
        return result;
    }

/**
 * 作用：构建客服forwardpayload。
 * 输入：notification（通知对象）。
 * 输出：SupportForwardMessagePayload 类型结果。
 */
    private SupportForwardMessagePayload buildSupportForwardPayload(Notification notification) {
        SupportForwardMessagePayload payload = new SupportForwardMessagePayload();
        payload.setNotificationId(notification.getId());
        payload.setTitle(notification.getTitle());
        payload.setContent(notification.getContent());
        payload.setTargetType(notification.getTargetType());
        payload.setTargetId(notification.getTargetId());
        fillReportInfo(payload, notification);

        if (notification.getTargetType() == null || notification.getTargetId() == null) {
            return payload;
        }

        switch (notification.getTargetType()) {
            case 1 -> {
                Artwork artwork = artworkMapper.selectById(notification.getTargetId());
                payload.setArtworkId(notification.getTargetId());
                payload.setTargetLabel(artwork == null ? "作品" : artwork.getTitle());
            }
            case 2 -> {
                Comment comment = commentMapper.selectById(notification.getTargetId());
                if (comment != null) {
                    payload.setCommentId(comment.getId());
                    payload.setArtworkId(comment.getArtworkId());
                    payload.setTargetLabel("评论");
                }
            }
            case 3 -> {
                User user = userMapper.selectById(notification.getTargetId());
                payload.setUserId(notification.getTargetId());
                payload.setTargetLabel(user == null ? "用户" : user.getUsername());
            }
            default -> payload.setTargetLabel(formatTargetType(notification.getTargetType()));
        }
        fillAuditInfo(payload, notification);
        return payload;
    }

/**
 * 作用：填充举报info。
 * 输入：payload（消息载荷）；notification（通知对象）。
 * 输出：无返回值。
 */
    private void fillReportInfo(SupportForwardMessagePayload payload, Notification notification) {
        if (notification.getTargetType() == null || notification.getTargetId() == null) {
            return;
        }
        Report report = reportMapper.selectOne(
                new LambdaQueryWrapper<Report>()
                        .eq(Report::getTargetType, notification.getTargetType())
                        .eq(Report::getTargetId, notification.getTargetId())
                        .in(Report::getStatus, (byte) 1, (byte) 2)
                        .orderByDesc(Report::getProcessedTime)
                        .orderByDesc(Report::getCreateTime)
                        .last("limit 1")
        );
        if (report == null) {
            return;
        }
        payload.setReportId(report.getId());
        payload.setReportStatus(report.getStatus());
    }

/**
 * 作用：填充审核info。
 * 输入：payload（消息载荷）；notification（通知对象）。
 * 输出：无返回值。
 */
    private void fillAuditInfo(SupportForwardMessagePayload payload, Notification notification) {
        if (notification.getTargetType() == null || notification.getTargetId() == null) {
            return;
        }
        if (notification.getTargetType() != 1) {
            return;
        }

        String title = notification.getTitle() == null ? "" : notification.getTitle().trim();
        if ("作品审核通过".equals(title)) {
            payload.setAuditArtworkId(notification.getTargetId());
            payload.setAuditStatus((byte) 2);
            return;
        }
        if ("作品审核驳回".equals(title)) {
            payload.setAuditArtworkId(notification.getTargetId());
            payload.setAuditStatus((byte) 3);
            return;
        }
        if ("作品审核已撤销".equals(title)) {
            payload.setAuditArtworkId(notification.getTargetId());
            payload.setAuditStatus((byte) 1);
        }
    }

/**
 * 作用：处理serializeSupportForwardMessage相关逻辑。
 * 输入：payload（消息载荷）。
 * 输出：String 类型结果。
 */
    private String serializeSupportForwardMessage(SupportForwardMessagePayload payload) {
        try {
            return SUPPORT_FORWARD_PREFIX + objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new BusinessException(ResultCode.SQL_ERROR, "通知转发失败");
        }
    }

/**
 * 作用：构建客服forward预览。
 * 输入：payload（消息载荷）。
 * 输出：String 类型结果。
 */
    private String buildSupportForwardPreview(SupportForwardMessagePayload payload) {
        String title = payload.getTitle() == null || payload.getTitle().isBlank() ? "一条通知" : payload.getTitle().trim();
        return "已转发通知给客服：" + title;
    }

/**
 * 作用：格式化通知action。
 * 输入：actionType。
 * 输出：String 类型结果。
 */
    private String formatNotificationAction(Byte actionType) {
        if (actionType == null) {
            return "系统通知";
        }
        return switch (actionType) {
            case 1 -> "点赞通知";
            case 2 -> "收藏通知";
            case 3 -> "评论通知";
            case 4 -> "关注通知";
            case 5 -> "系统通知";
            default -> "通知";
        };
    }

/**
 * 作用：格式化target类型。
 * 输入：targetType。
 * 输出：String 类型结果。
 */
    private String formatTargetType(Byte targetType) {
        if (targetType == null) {
            return "内容";
        }
        return switch (targetType) {
            case 1 -> "作品";
            case 2 -> "评论";
            case 3 -> "用户";
            case 4 -> "系统";
            default -> "内容";
        };
    }

/**
 * 作用：处理safeLabel相关逻辑。
 * 输入：value；fallback。
 * 输出：String 类型结果。
 */
    private String safeLabel(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

/**
 * 作用：获取other用户ID。
 * 输入：conversation（会话对象）；userId（用户ID）。
 * 输出：Long 类型结果。
 */
    private Long getOtherUserId(ChatConversation conversation, Long userId) {
        if (conversation.getUser1Id().equals(userId)) {
            return conversation.getUser2Id();
        }
        if (conversation.getUser2Id().equals(userId)) {
            return conversation.getUser1Id();
        }
        return null;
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
