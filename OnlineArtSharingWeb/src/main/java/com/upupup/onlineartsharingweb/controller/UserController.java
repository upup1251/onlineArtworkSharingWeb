package com.upupup.onlineartsharingweb.controller;

import com.upupup.onlineartsharingweb.dto.LoginDTO;
import com.upupup.onlineartsharingweb.dto.CreatorDashboardDto;
import com.upupup.onlineartsharingweb.dto.PageResult;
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
/**
 * 作用：获取用户按条件ID。
 * 输入：id（主键ID）。
 * 输出：User 类型结果。
 */
    @GetMapping("/{id}")
    public User getUserById(@PathVariable long id){
        return userService.getById(id);
    }

/**
 * 作用：获取用户summaries按条件ID集合。
 * 输入：ids（ID集合）。
 * 输出：统一结果对象。
 */
    @GetMapping("/batch/summary")
    public Result<List<User>> getUserSummariesByIds(@RequestParam List<Long> ids) {
        return Result.success(userService.getUserSummariesByIds(ids));
    }

    // 获取当前用户信息
/**
 * 作用：获取当前用户。
 * 输入：无。
 * 输出：统一结果对象。
 */
    @GetMapping("/me")
    public Result<User> getCurrentUser(){
        return userService.getCurrentUser();
    }

/**
 * 作用：获取creator总览。
 * 输入：无。
 * 输出：统一结果对象。
 */
    @GetMapping("/creator/dashboard")
    public Result<CreatorDashboardDto> getCreatorDashboard() {
        return Result.success(userService.getCreatorDashboard());
    }

/**
 * 作用：获取用户。
 * 输入：无。
 * 输出：列表数据。
 */
    @GetMapping
    public List<User> getUsers(){
        return userService.list();
    }

    @GetMapping("/search")
    public Result<PageResult<User>> searchUsers(@RequestParam String keyword,
                                                @RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(userService.searchUsersByKeyword(keyword, page, pageSize));
    }

    // 修改用户信息接口
/**
 * 作用：处理changeUserMessages相关逻辑。
 * 输入：user（用户对象）。
 * 输出：统一结果对象。
 */
    @PatchMapping
    public Result<String> changeUserMessages(@RequestBody User user){
        userService.changeUserMessage(user);
        return Result.success("更新成功");
    }


/**
 * 作用：删除用户按条件ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @DeleteMapping("delete/{id}")
    public Result<String> deleteUserById(@PathVariable long id){
        return userService.deleteUserById(id);
    }

    // 用户登陆接口
/**
 * 作用：处理login相关逻辑。
 * 输入：loginDTO。
 * 输出：统一结果对象。
 */
    @PostMapping("/login")
    public Result<String> login(@RequestBody LoginDTO loginDTO){
        Result<String> result = userService.login(loginDTO);
        return result;
    }

    // 用户注册接口
/**
 * 作用：新增用户。
 * 输入：user（用户对象）。
 * 输出：统一结果对象。
 */
    @PostMapping("/register")
    public Result<String> addUser(@RequestBody User user){
        return userService.register(user);
    }

/**
 * 作用：处理uploadAvatar相关逻辑。
 * 输入：file（上传文件）。
 * 输出：统一结果对象。
 */
    @PostMapping("/avatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) throws IOException {
        return userService.uploadAvatar(file);
    }

/**
 * 作用：处理followUp相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PatchMapping("/followCountUp/{id}")
    public Result<String> followUp(@PathVariable long id){
        return userService.followCountUp(id);
    }

/**
 * 作用：处理followDown相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PatchMapping("/followCountDown/{id}")
    public Result<String> followDown(@PathVariable long id){
        return userService.followCountDown(id);
    }
/**
 * 作用：处理fanCountUp相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PatchMapping("/fanCountUp/{id}")
    public Result<String> fanCountUp(@PathVariable long id){
        return userService.fanUp(id);
    }
/**
 * 作用：处理fanCountDown相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PatchMapping("/fanCountDown/{id}")
    public Result<String> fanCountDown(@PathVariable long id){
        return userService.fanDown(id);
    }
/**
 * 作用：处理likeReceivedCountUp相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PatchMapping("/likeReceivedCountUp/{id}")
    public Result<String> likeReceivedCountUp(@PathVariable long id){
        return userService.likeReceivedCountUp(id);
    }
/**
 * 作用：处理likeReceivedCountDown相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PatchMapping("/likeReceivedCountDown/{id}")
    public Result<String> likeReceivedCountDown(@PathVariable long id){
        return userService.likeReceivedCountDown(id);
    }
/**
 * 作用：处理favoriteCountUp相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PatchMapping("/favoriteCountUp/{id}")
    public Result<String> favoriteCountUp(@PathVariable long id){
        return userService.favoriteCountUp(id);
    }
/**
 * 作用：处理favoriteCountDown相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PatchMapping("/favoriteCountDown/{id}")
    public Result<String> favoriteCountDown(@PathVariable long id){
        return userService.favoriteCountDown(id);
    }
/**
 * 作用：处理artworkCountUp相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PatchMapping("/artworkCountUp/{id}")
    public Result<String> artworkCountUp(@PathVariable long id){
        return userService.artworkCountUp(id);
    }

/**
 * 作用：处理artworkCountDown相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PatchMapping("/artworkCountDown/{id}")
    public Result<String> artworkCountDown(@PathVariable long id){
        return userService.artworkCountDown(id);
    }

/**
 * 作用：处理weatherFollowed相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @GetMapping("/follow/{id}")
    public Result<Boolean> weatherFollowed(@PathVariable Long id){
        return Result.success(userService.weatherFollowed(id));
    }

    // 关注用户
/**
 * 作用：提交followed。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PostMapping("/follow/{id}")
    public Result<String> postFollowed(@PathVariable Long id){
        userService.postFollowed(id);
        return Result.success("关注成功");
    }

    // 取关用户
/**
 * 作用：删除followed。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @DeleteMapping("/follow/{id}")
    public Result<String> delFollowed(@PathVariable Long id){
        userService.delFollowed(id);
        return Result.success("取关成功");
    }

    // 获取关注列表
    @GetMapping("/followed")
    public Result<PageResult<User>> selectAllFollowed(@RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "10") long pageSize){
        return Result.success(userService.getAllFolloweds(page, pageSize));
    }

    // 获取粉丝列表
    @GetMapping("/follower")
    public Result<PageResult<User>> selectAllFollower(@RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "10") long pageSize){
        return Result.success(userService.getAllFollowers(page, pageSize));
    }

    // 获取用户作品
    @GetMapping("/artworks")
    public Result<PageResult<Artwork>> getUserArtworks(@RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "12") long pageSize) {
        return Result.success(userService.getUserArtworks(page, pageSize));
    }

    // 获取指定用户作品
    @GetMapping("/{id}/artworks")
    public Result<PageResult<Artwork>> getUserArtworksByUserId(@PathVariable Long id,
                                                               @RequestParam(defaultValue = "1") long page,
                                                               @RequestParam(defaultValue = "12") long pageSize) {
        return Result.success(userService.getUserArtworksByUserId(id, page, pageSize));
    }

    // 获取用户点赞作品
    @GetMapping("/likes")
    public Result<PageResult<Artwork>> getUserLikeArtworks(@RequestParam(defaultValue = "1") long page,
                                                           @RequestParam(defaultValue = "12") long pageSize) {
        return Result.success(userService.getUserLikeArtworks(page, pageSize));
    }
    // 获取用户收藏作品
    @GetMapping("/favorite")
    public Result<PageResult<Artwork>> getUserFavoeiteArtworks(@RequestParam(defaultValue = "1") long page,
                                                               @RequestParam(defaultValue = "12") long pageSize) {
        return Result.success(userService.getUserFavoriteArtworks(page, pageSize));
    }

    // 获取用户浏览记录作品
    @GetMapping("/views")
    public Result<PageResult<Artwork>> getUserViewedArtworks(@RequestParam(defaultValue = "1") long page,
                                                             @RequestParam(defaultValue = "12") long pageSize) {
        return Result.success(userService.getUserViewedArtworks(page, pageSize));
    }
}
