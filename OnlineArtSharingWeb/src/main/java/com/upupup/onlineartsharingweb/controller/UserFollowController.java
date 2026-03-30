package com.upupup.onlineartsharingweb.controller;

import com.upupup.onlineartsharingweb.mapper.UserFollowMapper;
import com.upupup.onlineartsharingweb.pojo.User;
import com.upupup.onlineartsharingweb.service.impl.UserFollowServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 用户关注表 前端控制器
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@RestController
@RequestMapping("/userFollow")
public class UserFollowController {

    @Autowired
    private UserFollowServiceImpl userFollowService;

/**
 * 作用：新增关注relationship。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PostMapping("/{id}")
    public Result<String> addFollowRelationship(@PathVariable Long id){
        return userFollowService.addFollowRelationship(id);
    }

/**
 * 作用：删除关注relationship。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @DeleteMapping("/{id}")
    public Result<String> deleteFollowRelationship(@PathVariable Long id){
        return userFollowService.deleteFollowRelationship(id);
    }

/**
 * 作用：选择followed用户。
 * 输入：无。
 * 输出：列表数据。
 */
    @GetMapping("/followed")
    public List<User> selectFollowedUser(){
        return userFollowService.selectFollowedUser();
    }

/**
 * 作用：选择关注者用户。
 * 输入：无。
 * 输出：列表数据。
 */
    @GetMapping("/follower")
    public List<User> selectFollowerUser(){
        return userFollowService.selectFollowerUser();
    }

}
