package com.upupup.onlineartsharingweb.controller;

import com.upupup.onlineartsharingweb.dto.LoginDTO;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.mapper.UserFollowMapper;
import com.upupup.onlineartsharingweb.mapper.UserMapper;
import com.upupup.onlineartsharingweb.pojo.Artwork;
import com.upupup.onlineartsharingweb.pojo.User;
import com.upupup.onlineartsharingweb.service.impl.ArtworkServiceImpl;
import com.upupup.onlineartsharingweb.service.impl.UserServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import com.upupup.onlineartsharingweb.utils.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * <p>
 * 用户表 前端控制器
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@RestController
@RequestMapping("/users")
public class UserController {

    @Autowired
    private UserServiceImpl userService;


    // 获取指定用户信息
    @GetMapping("/{id}")
    public User getUserById(@PathVariable long id){
        return userService.getById(id);
    }

    // 获取当前用户信息
    @GetMapping("/me")
    public Result<User> getCurrentUser(){
        return userService.getCurrentUser();
    }

    @GetMapping
    public List<User> getUsers(){
        return userService.list();
    }

    // 修改用户信息接口
    @PatchMapping
    public Result<String> changeUserMessages(@RequestBody User user){
        userService.changeUserMessage(user);
        return Result.success("更新成功");
    }


    @DeleteMapping("delete/{id}")
    public Result<String> deleteUserById(@PathVariable long id){
        return userService.deleteUserById(id);
    }

    // 用户登陆接口
    @PostMapping("/login")
    public Result<String> login(@RequestBody LoginDTO loginDTO){
        Result<String> result = userService.login(loginDTO);
        return result;
    }

    // 用户注册接口
    @PostMapping("/register")
    public Result<String> addUser(@RequestBody User user){
        return userService.register(user);
    }

    @PostMapping("/avatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) throws IOException {
        return userService.uploadAvatar(file);
    }

    @PatchMapping("/followCountUp/{id}")
    public Result<String> followUp(@PathVariable long id){
        return userService.followCountUp(id);
    }

    @PatchMapping("/followCountDown/{id}")
    public Result<String> followDown(@PathVariable long id){
        return userService.followCountDown(id);
    }
    @PatchMapping("/fanCountUp/{id}")
    public Result<String> fanCountUp(@PathVariable long id){
        return userService.fanUp(id);
    }
    @PatchMapping("/fanCountDown/{id}")
    public Result<String> fanCountDown(@PathVariable long id){
        return userService.fanDown(id);
    }
    @PatchMapping("/likeReceivedCountUp/{id}")
    public Result<String> likeReceivedCountUp(@PathVariable long id){
        return userService.likeReceivedCountUp(id);
    }
    @PatchMapping("/likeReceivedCountDown/{id}")
    public Result<String> likeReceivedCountDown(@PathVariable long id){
        return userService.likeReceivedCountDown(id);
    }
    @PatchMapping("/favoriteCountUp/{id}")
    public Result<String> favoriteCountUp(@PathVariable long id){
        return userService.favoriteCountUp(id);
    }
    @PatchMapping("/favoriteCountDown/{id}")
    public Result<String> favoriteCountDown(@PathVariable long id){
        return userService.favoriteCountDown(id);
    }
    @PatchMapping("/artworkCountUp/{id}")
    public Result<String> artworkCountUp(@PathVariable long id){
        return userService.artworkCountUp(id);
    }

    @PatchMapping("/artworkCountDown/{id}")
    public Result<String> artworkCountDown(@PathVariable long id){
        return userService.artworkCountDown(id);
    }

    @GetMapping("/follow/{id}")
    public Result<Boolean> weatherFollowed(@PathVariable Long id){
        return Result.success(userService.weatherFollowed(id));
    }

    // 关注用户
    @PostMapping("/follow/{id}")
    public Result<String> postFollowed(@PathVariable Long id){
        userService.postFollowed(id);
        return Result.success("关注成功");
    }

    // 取关用户
    @DeleteMapping("/follow/{id}")
    public Result<String> delFollowed(@PathVariable Long id){
        userService.delFollowed(id);
        return Result.success("取关成功");
    }

    // 获取关注列表
    @GetMapping("/followed")
    public Result<List<User>> selectAllFollowed(){
        List<User> users = userService.getAllFolloweds();
        if (users == null){
            return Result.error(ResultCode.NO_RECORD_FOUND,"未找到关注用户");
        }else {
            return Result.success(users);
        }
    }

    // 获取粉丝列表
    @GetMapping("/follower")
    public Result<List<User>> selectAllFollower(){
        List<User> users = userService.getAllFollowers();
        if (users == null){
            return Result.error(ResultCode.NO_RECORD_FOUND,"未找到粉丝");
        }else {
            return Result.success(users);
        }
    }

    // 获取用户作品
    @GetMapping("/artworks")
    public Result<List<Artwork>> getUserArtworks() {
        return Result.success(userService.getUserArtworks());
    }

    // 获取用户点赞作品
    @GetMapping("/likes")
    public Result<List<Artwork>> getUserLikeArtworks() {
        return Result.success(userService.getUserLikeArtworks());
    }
    // 获取用户收藏作品
    @GetMapping("/favorite")
    public Result<List<Artwork>> getUserFavoeiteArtworks() {
        return Result.success(userService.getUserFavoriteArtworks());
    }
}
