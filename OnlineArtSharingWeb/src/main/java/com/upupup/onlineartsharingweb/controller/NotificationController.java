package com.upupup.onlineartsharingweb.controller;

import com.upupup.onlineartsharingweb.dto.NotificationDto;
import com.upupup.onlineartsharingweb.dto.NotificationOverviewDto;
import com.upupup.onlineartsharingweb.dto.PageResult;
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
    public Result<PageResult<NotificationDto>> getCommentNotifications(@RequestParam(defaultValue = "1") long page,
                                                                       @RequestParam(defaultValue = "20") long pageSize){
        return Result.success(notificationService.getCommentNotifications(page, pageSize));
    }

    @GetMapping("/likeAndFavorite")
    public Result<PageResult<NotificationDto>> getlikeAndFavoriteNotifications(@RequestParam(defaultValue = "1") long page,
                                                                               @RequestParam(defaultValue = "20") long pageSize){
        return Result.success(notificationService.getLikeAndFavoriteNotifications(page, pageSize));
    }

    @GetMapping("/follow")
    public Result<PageResult<NotificationDto>> getFollowNotification(@RequestParam(defaultValue = "1") long page,
                                                                     @RequestParam(defaultValue = "20") long pageSize){
        return Result.success(notificationService.getfollowNotifications(page, pageSize));
    }

    @GetMapping("/system")
    public Result<PageResult<NotificationDto>> getSystemNotification(@RequestParam(defaultValue = "1") long page,
                                                                     @RequestParam(defaultValue = "20") long pageSize){
        return Result.success(notificationService.getSystemNotifications(page, pageSize));
    }

/**
 * 作用：获取通知overview。
 * 输入：无。
 * 输出：统一结果对象。
 */
    @GetMapping("/overview")
    public Result<NotificationOverviewDto> getNotificationOverview() {
        return Result.success(notificationService.getNotificationOverview());
    }


/**
 * 作用：获取unread通知数量。
 * 输入：无。
 * 输出：统一结果对象。
 */
    @GetMapping("/unread-count")
    public Result<Long> getUnreadNotificationCount(){
        return Result.success(notificationService.getUnreadNotificationCount());
    }

/**
 * 作用：处理readNotificationById相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PatchMapping("/read/{id}")
    public Result<String> readNotificationById(@PathVariable Long id){
        notificationService.readNotificationById(id);
        return Result.success("已读通知成功");
    }

/**
 * 作用：处理readNotificationsByIds相关逻辑。
 * 输入：ids（ID集合）。
 * 输出：统一结果对象。
 */
    @PatchMapping("/read/batch")
    public Result<String> readNotificationsByIds(@RequestBody List<Long> ids) {
        notificationService.readNotificationsByIds(ids);
        return Result.success("批量已读成功");
    }
}
