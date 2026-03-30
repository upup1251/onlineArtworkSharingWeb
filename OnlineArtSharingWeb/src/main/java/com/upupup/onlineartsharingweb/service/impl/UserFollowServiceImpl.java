package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.except.BusinessException;
import com.upupup.onlineartsharingweb.mapper.UserMapper;
import com.upupup.onlineartsharingweb.pojo.User;
import com.upupup.onlineartsharingweb.pojo.UserFollow;
import com.upupup.onlineartsharingweb.mapper.UserFollowMapper;
import com.upupup.onlineartsharingweb.security.SecurityUtils;
import com.upupup.onlineartsharingweb.service.IUserFollowService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import com.upupup.onlineartsharingweb.utils.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.SecurityProperties;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 用户关注表 服务实现类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Service
public class UserFollowServiceImpl extends ServiceImpl<UserFollowMapper, UserFollow> implements IUserFollowService {

    @Autowired
    UserFollowMapper userFollowMapper;
    @Autowired
    UserMapper userMapper;
    @Autowired
    SecurityUtils securityUtils;


/**
 * 作用：新增关注relationship。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @Override
    @Transactional
    public Result<String> addFollowRelationship(Long id) {
        Long userId = requireCurrentUserId();

        // 查询用户是否存在
        User follower = userMapper.selectById(userId);
        User followed = userMapper.selectById(id);

        if(follower == null || followed == null){
            return Result.error(ResultCode.PARAM_ERROR,"未找到指定id的用户");
        }

        // 构建关注关系
        UserFollow userFollow = new UserFollow();
        userFollow.setFollowerId(userId);
        userFollow.setFollowedId(id);

        try {
            userFollowMapper.insert(userFollow);  // 唯一索引防止重复关注
        } catch (DuplicateKeyException e){
            return Result.error(ResultCode.DUPLICATE_RECORD,"已经关注过了");
        }

        // 更新关注数和粉丝数
        follower.setFollowCount(follower.getFollowCount() + 1);
        followed.setFanCount(followed.getFanCount() + 1);
        userMapper.updateById(follower);
        userMapper.updateById(followed);

        return Result.success("关注成功");
    }

/**
 * 作用：删除关注relationship。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @Override
    @Transactional
    public Result<String> deleteFollowRelationship(Long id) {
        Long userId = requireCurrentUserId();

        // 查询用户是否存在
        User follower = userMapper.selectById(userId);
        User followed = userMapper.selectById(id);

        if(follower == null || followed == null){
            return Result.error(ResultCode.PARAM_ERROR,"未找到指定id的用户");
        }

        // 删除关注关系
        int changeLines = userFollowMapper.delete(
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowerId,userId)
                        .eq(UserFollow::getFollowedId,id)
        );

        if(changeLines == 0){
            return Result.error(ResultCode.PARAM_ERROR,"没有找到该关注消息");
        }

        // 更新关注数和粉丝数
        follower.setFollowCount(follower.getFollowCount()-1);
        followed.setFanCount(followed.getFanCount()-1);
        userMapper.updateById(follower);
        userMapper.updateById(followed);

        return Result.success("取关成功");
    }

/**
 * 作用：选择followed用户。
 * 输入：无。
 * 输出：列表数据。
 */
    @Override
    public List<User> selectFollowedUser() {
        Long userId = requireCurrentUserId();


        // 查出所有关注关系
        List<UserFollow> follows = userFollowMapper.selectList(
                new LambdaQueryWrapper<UserFollow>().eq(UserFollow::getFollowerId,userId)
        );
        if (follows.isEmpty()){
            return Collections.emptyList();
        }

        // 批量查询，关注用户ID
        List<Long> followedIds = follows.stream()
                .map(UserFollow::getFollowedId)
                .collect(Collectors.toList());

        // 批量查询user表
        List<User> followeds = userMapper.selectList(
                new LambdaQueryWrapper<User>()
                        .select(User::getId,User::getAvatar,User::getBio,User::getUsername)
                        .in(User::getId,followedIds)
        );

        return followeds;
    }

/**
 * 作用：选择关注者用户。
 * 输入：无。
 * 输出：列表数据。
 */
    @Override
    public List<User> selectFollowerUser() {
        Long userId = requireCurrentUserId();


        // 查出所有关注关系
        List<UserFollow> follows = userFollowMapper.selectList(
                new LambdaQueryWrapper<UserFollow>().eq(UserFollow::getFollowedId,userId)
        );
        if (follows.isEmpty()){
            return Collections.emptyList();
        }

        // 批量查询，关注用户ID
        List<Long> followerIds = follows.stream()
                .map(UserFollow::getFollowerId)
                .collect(Collectors.toList());

        // 批量查询user表
        List<User> followers = userMapper.selectList(
                new LambdaQueryWrapper<User>()
                        .select(User::getId,User::getAvatar,User::getBio,User::getUsername)
                        .in(User::getId,followerIds)
        );

        return followers;
    }

/**
 * 作用：处理requireCurrentUserId相关逻辑。
 * 输入：无。
 * 输出：Long 类型结果。
 */
    private Long requireCurrentUserId() {
        Long currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new BusinessException(ResultCode.NOT_LOGIN, "请先登录");
        }
        return currentUserId;
    }
}
