package com.upupup.onlineartsharingweb.service;

import com.upupup.onlineartsharingweb.dto.PageResult;
import com.upupup.onlineartsharingweb.dto.SupportConversationOpenResult;
import com.upupup.onlineartsharingweb.pojo.ChatConversation;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upupup.onlineartsharingweb.pojo.ChatMessage;

/**
 * <p>
 * 私信会话表 服务类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
public interface IChatConversationService extends IService<ChatConversation> {

    PageResult<ChatConversation> getAllConversations(long page, long pageSize);
/**
 * 作用：新增会话。
 * 输入：id（主键ID）。
 * 输出：无返回值。
 */
    public void addConversation(Long id);

    PageResult<ChatMessage> getMessagesByConversationId(Long id, long page, long pageSize, boolean latestFirst);

/**
 * 作用：发送消息。
 * 输入：chatMessage（消息对象）。
 * 输出：无返回值。
 */
    public void sendMessage(ChatMessage chatMessage);

/**
 * 作用：处理readMessageByMessageId相关逻辑。
 * 输入：id（主键ID）。
 * 输出：无返回值。
 */
    public void readMessageByMessageId(Long id);

    SupportConversationOpenResult forwardNotificationToSupport(Long notificationId);

    SupportConversationOpenResult forwardArtworkAppealToSupport(Long artworkId);
}
