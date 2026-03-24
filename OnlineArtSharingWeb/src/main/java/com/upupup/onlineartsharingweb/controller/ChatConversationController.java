package com.upupup.onlineartsharingweb.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.mapper.ChatConversationMapper;
import com.upupup.onlineartsharingweb.mapper.ChatMessageMapper;
import com.upupup.onlineartsharingweb.pojo.ChatConversation;
import com.upupup.onlineartsharingweb.pojo.ChatMessage;
import com.upupup.onlineartsharingweb.service.impl.ChatConversationServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import org.apache.logging.log4j.message.Message;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.security.MessageDigest;
import java.security.interfaces.RSAKey;
import java.util.List;

/**
 * <p>
 * 私信会话表 前端控制器
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@RestController
@RequestMapping("/conversations")
public class ChatConversationController {

    @Autowired
    ChatConversationServiceImpl chatConversationService;

    // 获取当前用户的消息列表
    @GetMapping
    public List<ChatConversation> getAllConversations(){
        return chatConversationService.getAllConversations();
    }

    // 创建与指定用户的会话
    @PostMapping("/{id}")
    public Result<String> addConversation(@PathVariable Long id){
        chatConversationService.addConversation(id);
        return Result.success("创建会话成功");
    }

    @GetMapping("/messages/{id}")
    public Result<List<ChatMessage>> getMessagesByConversationId(@PathVariable Long id){
        return Result.success(chatConversationService.getMessagesByConversationId(id));
    }

    @PostMapping("/messages")
    public Result<String> sendMessage(@RequestBody ChatMessage message){
        chatConversationService.sendMessage(message);
        return Result.success("消息发送成功");
    }

    @PatchMapping("/messages/{id}")
    public Result<String> readMessageByMessageId(@PathVariable Long id){
        chatConversationService.readMessageByMessageId(id);
        return Result.success("消息已读成功");
    }




}
