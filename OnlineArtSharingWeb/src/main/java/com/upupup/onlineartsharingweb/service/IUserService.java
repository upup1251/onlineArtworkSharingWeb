package com.upupup.onlineartsharingweb.service;

import com.upupup.onlineartsharingweb.dto.LoginDTO;
import com.upupup.onlineartsharingweb.dto.CreatorDashboardDto;
import com.upupup.onlineartsharingweb.dto.PageResult;
import com.upupup.onlineartsharingweb.pojo.Artwork;
import com.upupup.onlineartsharingweb.pojo.User;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * <p>
 * 用户表 服务类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
public interface IUserService extends IService<User> {

    void changeUserMessage(User user);

    Result<String> deleteUserById(long id);

    Result<User> getCurrentUser();

    Result<String> login(LoginDTO loginDTO);

    Result<String> register(User user);

    Result<String> uploadAvatar(MultipartFile file) throws IOException;

    Result<String> followCountUp(long id);
    Result<String> followCountDown(long id);
    Result<String> fanUp(long id);
    Result<String> fanDown(long id);
    Result<String> likeReceivedCountUp(long id);
    Result<String> likeReceivedCountDown(long id);
    Result<String> favoriteCountUp(long id);
    Result<String> favoriteCountDown(long id);
    Result<String> artworkCountUp(long id);
    Result<String> artworkCountDown(long id);


    // 查看是否关注了目标用户
    Boolean weatherFollowed(Long id);
    // 关注用户
    void postFollowed(Long id);
    // 取关用户
    void delFollowed(Long id);
    // 获取关注列表
    PageResult<User> getAllFolloweds(long page, long pageSize);
    // 获取粉丝列表
    PageResult<User> getAllFollowers(long page, long pageSize);

    // 获取用户作品
    PageResult<Artwork> getUserArtworks(long page, long pageSize);
    // 获取指定用户作品
    PageResult<Artwork> getUserArtworksByUserId(Long userId, long page, long pageSize);
    // 获取用户点赞作品
    PageResult<Artwork> getUserLikeArtworks(long page, long pageSize);
    // 获取用户收藏作品
    PageResult<Artwork> getUserFavoriteArtworks(long page, long pageSize);
    // 获取用户浏览记录作品
    PageResult<Artwork> getUserViewedArtworks(long page, long pageSize);

    PageResult<User> searchUsersByKeyword(String keyword, long page, long pageSize);

    List<User> getUserSummariesByIds(List<Long> userIds);

    CreatorDashboardDto getCreatorDashboard();
}
