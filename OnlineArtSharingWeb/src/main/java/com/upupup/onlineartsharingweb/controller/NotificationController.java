package com.upupup.onlineartsharingweb.controller;

import com.upupup.onlineartsharingweb.dto.NotificationDto;
import com.upupup.onlineartsharingweb.service.impl.NotificationServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.security.interfaces.RSAKey;
import java.util.List;

/**
 * <p>
 * 系统通知表 前端控制器
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@RestController
@RequestMapping("/notifications")
public class NotificationController {

    @Autowired
    NotificationServiceImpl notificationService;

    @GetMapping("/comment")
    public Result<List<NotificationDto>> getCommentNotifications(){
        return Result.success(notificationService.getCommentNotifications());
    }

    @GetMapping("/likeAndFavorite")
    public Result<List<NotificationDto>> getlikeAndFavoriteNotifications(){
        return Result.success(notificationService.getLikeAndFavoriteNotifications());
    }

    @GetMapping("/follow")
    public Result<List<NotificationDto>> getFollowNotification(){
        return Result.success(notificationService.getfollowNotifications());
    }


    @GetMapping("/unread-count")
    public Result<Long> getUnreadNotificationCount(){
        return Result.success(notificationService.getUnreadNotificationCount());
    }

    @PatchMapping("/read/{id}")
    public Result<String> readNotificationById(@PathVariable Long id){
        notificationService.readNotificationById(id);
        return Result.success("已读通知成功");
    }
}
