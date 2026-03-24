package com.upupup.onlineartsharingweb.service.impl;

import com.upupup.onlineartsharingweb.pojo.ChatMessage;
import com.upupup.onlineartsharingweb.mapper.ChatMessageMapper;
import com.upupup.onlineartsharingweb.service.IChatMessageService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 私信消息表 服务实现类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Service
public class ChatMessageServiceImpl extends ServiceImpl<ChatMessageMapper, ChatMessage> implements IChatMessageService {

}
