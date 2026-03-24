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

    @PostMapping("/{id}")
    public Result<String> addFollowRelationship(@PathVariable Long id){
        return userFollowService.addFollowRelationship(id);
    }

    @DeleteMapping("/{id}")
    public Result<String> deleteFollowRelationship(@PathVariable Long id){
        return userFollowService.deleteFollowRelationship(id);
    }

    @GetMapping("/followed")
    public List<User> selectFollowedUser(){
        return userFollowService.selectFollowedUser();
    }

    @GetMapping("/follower")
    public List<User> selectFollowerUser(){
        return userFollowService.selectFollowerUser();
    }

}
