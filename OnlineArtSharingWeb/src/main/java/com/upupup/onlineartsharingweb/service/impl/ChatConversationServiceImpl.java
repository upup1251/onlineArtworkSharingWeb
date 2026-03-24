package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.except.BusinessException;
import com.upupup.onlineartsharingweb.mapper.ChatMessageMapper;
import com.upupup.onlineartsharingweb.mapper.UserFollowMapper;
import com.upupup.onlineartsharingweb.pojo.ChatConversation;
import com.upupup.onlineartsharingweb.mapper.ChatConversationMapper;
import com.upupup.onlineartsharingweb.pojo.ChatMessage;
import com.upupup.onlineartsharingweb.service.IChatConversationService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upupup.onlineartsharingweb.utils.UserContext;
import org.apache.logging.log4j.message.Message;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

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
    @Autowired
    ChatConversationMapper chatConversationMapper;

    @Autowired
    ChatMessageMapper chatMessageMapper;

    @Override
    public List<ChatConversation> getAllConversations() {
        Long userId = UserContext.getUserID();
        List<ChatConversation> chatConversations = chatConversationMapper.selectList(
                new LambdaQueryWrapper<ChatConversation>()
                        .and(w -> w.eq(ChatConversation::getUser1Id, userId)
                                .or()
                                .eq(ChatConversation::getUser2Id, userId))
        );

        if (chatConversations.isEmpty()) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "没有查询到任何相关消息列表");
        }
        return chatConversations;
    }

    @Override
    public void addConversation(Long id) {
        Long userId = UserContext.getUserID();
        ChatConversation chatConversation = new ChatConversation();
        if (userId < id) {
            chatConversation.setUser1Id(userId);
            chatConversation.setUser2Id(id);
        } else if (userId == id) {
            throw new BusinessException(ResultCode.SQL_ERROR, "不能创建与自己的消息列表");
        } else {
            chatConversation.setUser1Id(id);
            chatConversation.setUser2Id(userId);
        }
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

    @Override
    public List<ChatMessage> getMessagesByConversationId(Long id) {
        List<ChatMessage> messages = chatMessageMapper.selectList(
                new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getConversationId,id)
        );
        if (messages.isEmpty()){
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"未找到任何相关消息");
        }
        return messages;
    }

    @Override
    public void sendMessage(ChatMessage chatMessage) {
        int changedLines = chatMessageMapper.insert(chatMessage);
        if (changedLines == 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"消息发送失败");
        }
    }

    @Override
    public void readMessageByMessageId(Long id) {
        int chanedLines = chatMessageMapper.update(
                new LambdaUpdateWrapper<ChatMessage>()
                        .eq(ChatMessage::getId,id)
                        .set(ChatMessage::getIsRead,1)
        );
        if (chanedLines == 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"消息已读发送失败");
        }
    }
}
