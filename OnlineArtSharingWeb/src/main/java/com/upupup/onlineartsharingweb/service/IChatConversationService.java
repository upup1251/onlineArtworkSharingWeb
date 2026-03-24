package com.upupup.onlineartsharingweb.service;

import com.upupup.onlineartsharingweb.pojo.ChatConversation;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upupup.onlineartsharingweb.pojo.ChatMessage;
import org.apache.logging.log4j.message.Message;

import java.util.List;

/**
 * <p>
 * 私信会话表 服务类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
public interface IChatConversationService extends IService<ChatConversation> {

    public List<ChatConversation> getAllConversations();
    public void addConversation(Long id);

    public List<ChatMessage> getMessagesByConversationId(Long id);

    public void sendMessage(ChatMessage chatMessage);

    public void readMessageByMessageId(Long id);
}
