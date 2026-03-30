package com.upupup.onlineartsharingweb.controller;

import com.upupup.onlineartsharingweb.dto.PageResult;
import com.upupup.onlineartsharingweb.dto.SupportConversationOpenResult;
import com.upupup.onlineartsharingweb.pojo.ChatConversation;
import com.upupup.onlineartsharingweb.pojo.ChatMessage;
import com.upupup.onlineartsharingweb.service.impl.ChatConversationServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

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
    public Result<PageResult<ChatConversation>> getAllConversations(@RequestParam(defaultValue = "1") long page,
                                                                    @RequestParam(defaultValue = "20") long pageSize){
        return Result.success(chatConversationService.getAllConversations(page, pageSize));
    }

    // 创建与指定用户的会话
/**
 * 作用：新增会话。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PostMapping("/{id}")
    public Result<String> addConversation(@PathVariable Long id){
        chatConversationService.addConversation(id);
        return Result.success("创建会话成功");
    }

/**
 * 作用：转发通知to客服。
 * 输入：notificationId（通知ID）。
 * 输出：统一结果对象。
 */
    @PostMapping("/support/notifications/{notificationId}")
    public Result<SupportConversationOpenResult> forwardNotificationToSupport(@PathVariable Long notificationId) {
        return Result.success(chatConversationService.forwardNotificationToSupport(notificationId));
    }

/**
 * 作用：转发作品appealto客服。
 * 输入：artworkId（作品ID）。
 * 输出：统一结果对象。
 */
    @PostMapping("/support/artworks/{artworkId}")
    public Result<SupportConversationOpenResult> forwardArtworkAppealToSupport(@PathVariable Long artworkId) {
        return Result.success(chatConversationService.forwardArtworkAppealToSupport(artworkId));
    }

    @GetMapping("/messages/{id}")
    public Result<PageResult<ChatMessage>> getMessagesByConversationId(@PathVariable Long id,
                                                                       @RequestParam(defaultValue = "1") long page,
                                                                       @RequestParam(defaultValue = "20") long pageSize,
                                                                       @RequestParam(defaultValue = "false") boolean latestFirst){
        return Result.success(chatConversationService.getMessagesByConversationId(id, page, pageSize, latestFirst));
    }

/**
 * 作用：发送消息。
 * 输入：message。
 * 输出：统一结果对象。
 */
    @PostMapping("/messages")
    public Result<String> sendMessage(@RequestBody ChatMessage message){
        chatConversationService.sendMessage(message);
        return Result.success("消息发送成功");
    }

/**
 * 作用：处理readMessageByMessageId相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PatchMapping("/messages/{id}")
    public Result<String> readMessageByMessageId(@PathVariable Long id){
        chatConversationService.readMessageByMessageId(id);
        return Result.success("消息已读成功");
    }




}
