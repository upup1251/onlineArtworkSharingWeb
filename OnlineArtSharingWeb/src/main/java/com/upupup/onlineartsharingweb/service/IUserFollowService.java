package com.upupup.onlineartsharingweb.service;

import com.upupup.onlineartsharingweb.pojo.User;
import com.upupup.onlineartsharingweb.pojo.UserFollow;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upupup.onlineartsharingweb.utils.Result;

import java.util.List;

/**
 * <p>
 * 用户关注表 服务类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
public interface IUserFollowService extends IService<UserFollow> {
    Result<String> addFollowRelationship(Long id);
    Result<String> deleteFollowRelationship(Long id);

    List<User> selectFollowedUser();
    List<User> selectFollowerUser();
}
