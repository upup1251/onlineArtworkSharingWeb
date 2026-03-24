package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.conditions.update.LambdaUpdateChainWrapper;
import com.upupup.onlineartsharingweb.dto.LoginDTO;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.except.BusinessException;
import com.upupup.onlineartsharingweb.mapper.*;
import com.upupup.onlineartsharingweb.pojo.*;
import org.springframework.beans.factory.annotation.Value;
import com.upupup.onlineartsharingweb.service.IUserService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upupup.onlineartsharingweb.utils.JwtUtil;
import com.upupup.onlineartsharingweb.utils.Result;
import com.upupup.onlineartsharingweb.utils.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 用户表 服务实现类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    @Autowired
    UserMapper userMapper;

    @Autowired
    UserFollowMapper userFollowMapper;
    @Autowired
    ArtworkMapper artworkMapper;
    @Autowired
    ArtworkLikeMapper artworkLikeMapper;
    @Autowired
    ArtworkFavoriteMapper artworkFavoriteMapper;

    // 从yml文件中获取文件存储位置
    @Value("${path.avatar}")
    private String avatarDir;

    @Override
    public void changeUserMessage(User user) {
        int changeLines = userMapper.updateById(user);
        if (changeLines == 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"更新失败");
        }
    }


    @Override
    public Result<String> deleteUserById(long id) {
        int changeLines = userMapper.deleteById(id);
        if(changeLines ==1){
            return Result.success(null);
        }
        else{
            return Result.error(ResultCode.USER_ID_NOT_EXSIT,"用户ID不存在");
        }
    }

    @Override
    public Result<String> register(User user) {
        // 防止前端传入id
        user.setId(null);
        // 密码加密处理
        BCryptPasswordEncoder bCryptPasswordEncoder = new BCryptPasswordEncoder();
        user.setPassword(bCryptPasswordEncoder.encode(user.getPassword()));
        // 插入
        int changeLines = userMapper.insert(user);
        if (changeLines == 1){
            return Result.success(null);
        }
        else{
            return Result.error(ResultCode.DUPLICATE_RECORD,"重复记录");
        }
    }

    @Override
    public Result<String> login(LoginDTO loginDTO) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(User::getId,User::getUsername,User::getEmail,User::getPassword)
                .eq(User::getUsername,loginDTO.getAccount())
                .or()
                .eq(User::getEmail,loginDTO.getAccount()
        );
        User user = userMapper.selectOne(wrapper);
        if(user==null){
            return Result.error(ResultCode.USER_ID_NOT_EXSIT,"用户不存在");
        }
        BCryptPasswordEncoder bCryptPasswordEncoder = new BCryptPasswordEncoder();
        boolean matched = bCryptPasswordEncoder.matches(loginDTO.getPassword(), user.getPassword());
        if (matched){
            // 创建jwt token
            String token = JwtUtil.createToken(user.getId());
            UserContext.setUserId(user.getId());
            // 更新最近登陆时间
            user.setLastLoginTime(LocalDateTime.now());
            userMapper.updateById(user);
            return Result.success(token);
        }
        else{
            return Result.error(ResultCode.PASSWORD_ERROR,"用户密码错误");
        }
    }

    @Override
    public Result<String> uploadAvatar(MultipartFile file) throws IOException {
        Long userId = UserContext.getUserID();
        if (userId == null)return Result.error(ResultCode.NOT_LOGIN,"用户未登陆");
        // 获取文件后缀
        String originalFileName = file.getOriginalFilename();   // 获取文件名
        String suffix = originalFileName.substring(originalFileName.lastIndexOf("."));
        if(!suffix.equals(".jpg") && !suffix.equals(".png")){
            return Result.error(ResultCode.PASSWORD_ERROR,"只能上传.jpg或.png类型的图片");
        }
        System.out.println(avatarDir);
        // 获取头像目录
        File dir = new File(avatarDir);
        if(!dir.exists()){
            dir.mkdirs();
        }
        // 删除旧头像
        File oldFileJpg = new File(avatarDir+userId+".jpg");
        if(oldFileJpg.exists())oldFileJpg.delete();
        File oldFilePng = new File(avatarDir+userId+".png");
        if(oldFilePng.exists())oldFilePng.delete();


        // 创建新文件
        File dest = new File(avatarDir+"/"+userId+suffix);
        file.transferTo(dest);

        // 将更改更新到数据库
        User user = new User();
        user.setAvatar(userId+suffix);
        user.setId(userId);
        int changeLines = userMapper.updateById(user);
        if (changeLines == 0){
            return Result.error(ResultCode.PARAM_ERROR,"上传失败");
        }
        else{
            return Result.success("上传成功");
        }
    }


    @Override
    public Result<User> getCurrentUser() {
        Long userId = UserContext.getUserID();
        User user = userMapper.selectById(userId);
        if (user == null){
            return Result.error(ResultCode.USER_ID_NOT_EXSIT,"查询不到当前用户信息");
        }else {
            return Result.success(user);
        }
    }

    @Override
    public Result<String> followCountUp(long id) {
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId,id)
                .setSql("follow_count = follow_count + 1");
        int changeLines = userMapper.update(wrapper);
        if (changeLines==0){
            return Result.error(ResultCode.USER_ID_NOT_EXSIT,"未查找到指定ID用户");
        }
        else{
            return Result.success("关注成功");
        }
    }

    @Override
    public Result<String> followCountDown(long id) {
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId,id)
                .setSql("follow_count = follow_count - 1");
        int changeLines = userMapper.update(wrapper);
        if (changeLines==0){
            return Result.error(ResultCode.USER_ID_NOT_EXSIT,"未查找到指定ID用户");
        }
        else{
            return Result.success("关注取消成功");
        }
    }

    @Override
    public Result<String> likeReceivedCountUp(long id) {
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId,id)
                .setSql("like_received_count = like_received_count + 1");
        int changeLines = userMapper.update(wrapper);
        if (changeLines==0){
            return Result.error(ResultCode.USER_ID_NOT_EXSIT,"未查找到指定ID用户");
        }
        else{
            return Result.success("点赞成功");
        }
    }

    @Override
    public Result<String> likeReceivedCountDown(long id) {
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId,id)
                .setSql("like_received_count = like_received_count - 1");
        int changeLines = userMapper.update(wrapper);
        if (changeLines==0){
            return Result.error(ResultCode.USER_ID_NOT_EXSIT,"未查找到指定ID用户");
        }
        else{
            return Result.success("点赞取消成功");
        }
    }

    @Override
    public Result<String> favoriteCountUp(long id) {

        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId,id)
                .setSql("favorite_count = favorite_count + 1");
        int changeLines = userMapper.update(wrapper);
        if (changeLines==0){
            return Result.error(ResultCode.USER_ID_NOT_EXSIT,"未查找到指定ID用户");
        }
        else{
            return Result.success("收藏成功");
        }
    }

    @Override
    public Result<String> favoriteCountDown(long id) {
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId,id)
                .setSql("favorite_count = favorite_count - 1");
        int changeLines = userMapper.update(wrapper);
        if (changeLines==0){
            return Result.error(ResultCode.USER_ID_NOT_EXSIT,"未查找到指定ID用户");
        }
        else{
            return Result.success("收藏取消成功");
        }
    }

    @Override
    public Result<String> artworkCountUp(long id) {
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId,id)
                .setSql("artwork_count = artwork_count + 1");
        int changeLines = userMapper.update(wrapper);
        if (changeLines==0){
            return Result.error(ResultCode.USER_ID_NOT_EXSIT,"未查找到指定ID用户");
        }
        else{
            return Result.success("作品添加成功");
        }
    }

    @Override
    public Result<String> artworkCountDown(long id) {
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId,id)
                .setSql("artwork_count = artwork_count - 1");
        int changeLines = userMapper.update(wrapper);
        if (changeLines==0){
            return Result.error(ResultCode.USER_ID_NOT_EXSIT,"未查找到指定ID用户");
        }
        else{
            return Result.success("作品减少成功");
        }
    }

    @Override
    public Result<String> fanUp(long id) {
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId,id)
                .setSql("fan_count = fan_count + 1");
        int changeLines = userMapper.update(wrapper);
        if (changeLines==0){
            return Result.error(ResultCode.USER_ID_NOT_EXSIT,"未查找到指定ID用户");
        }
        else{
            return Result.success("粉丝添加成功");
        }
    }

    @Override
    public Result<String> fanDown(long id) {
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId,id)
                .setSql("fan_count = fan_count - 1");
        int changeLines = userMapper.update(wrapper);
        if (changeLines==0){
            return Result.error(ResultCode.USER_ID_NOT_EXSIT,"未查找到指定ID用户");
        }
        else{
            return Result.success("粉丝减少成功");
        }
    }


    @Override
    public Boolean weatherFollowed(Long id) {
        Long count = userFollowMapper.selectCount(
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowedId,id)
                        .eq(UserFollow::getFollowerId,UserContext.getUserID())
        );
        return count != 0;
    }

    @Override
    @Transactional
    public void postFollowed(Long id) {
        // 不能关注自己
        if (id.equals(UserContext.getUserID())){
            throw new BusinessException(ResultCode.PARAM_ERROR,"不能关注自己");
        }
        // 在用户关注表中插入数据
        UserFollow userFollow = new UserFollow();
        userFollow.setFollowedId(id);
        userFollow.setFollowerId(UserContext.getUserID());
        int changedLines = userFollowMapper.insert(userFollow);
        if (changedLines == 0){
            throw new BusinessException(ResultCode.DUPLICATE_RECORD,"关注失败");
        }
        // 更新用户属性：关注数量/粉丝数量
        changedLines = userMapper.update(
                new LambdaUpdateWrapper<User>()
                        .eq(User::getId,id)
                        .setSql("fan_count = fan_count + 1")
        );
        if (changedLines == 0){
            throw new BusinessException(ResultCode.DUPLICATE_RECORD,"关注失败");
        }
        changedLines = userMapper.update(
                new LambdaUpdateWrapper<User>()
                        .eq(User::getId,UserContext.getUserID())
                        .setSql("follow_count = follow_count + 1")
        );
        if (changedLines == 0){
            throw new BusinessException(ResultCode.DUPLICATE_RECORD,"关注失败");
        }
    }

    @Override
    public void delFollowed(Long id) {
        // 在用户关注表中删除数据
        int changedLines = userFollowMapper.delete(
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowedId,id)
                        .eq(UserFollow::getFollowerId,UserContext.getUserID())
        );
        if (changedLines == 0){
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"当前未关注目标用户");
        }
        // 更新用户属性：关注数量/粉丝数量
        changedLines = userMapper.update(
                new LambdaUpdateWrapper<User>()
                        .eq(User::getId,id)
                        .setSql("fan_count = fan_count - 1")
        );
        if (changedLines == 0){
            throw new BusinessException(ResultCode.DUPLICATE_RECORD,"取关失败");
        }
        changedLines = userMapper.update(
                new LambdaUpdateWrapper<User>()
                        .eq(User::getId,UserContext.getUserID())
                        .setSql("follow_count = follow_count - 1")
        );
        if (changedLines == 0){
            throw new BusinessException(ResultCode.DUPLICATE_RECORD,"取关失败");
        }
    }

    @Override
    public List<User> getAllFolloweds() {

        Long userId = UserContext.getUserID();

        // 1 查询关注关系
        List<UserFollow> follows = userFollowMapper.selectList(
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowerId, userId)
        );

        // 2 提取关注用户ID
        List<Long> followedIds = follows.stream()
                .map(UserFollow::getFollowedId)
                .toList();

        if (followedIds.isEmpty()) {
            return Collections.emptyList();
        }

        // 3 根据ID查询用户
        return userMapper.selectBatchIds(followedIds);
    }

    @Override
    public List<User> getAllFollowers() {
        Long userId = UserContext.getUserID();

        // 1 查询关注关系
        List<UserFollow> follows = userFollowMapper.selectList(
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowedId, userId)
        );

        // 2 提取关注用户ID
        List<Long> followedIds = follows.stream()
                .map(UserFollow::getFollowerId)
                .toList();

        if (followedIds.isEmpty()) {
            return Collections.emptyList();
        }

        // 3 根据ID查询用户
        return userMapper.selectBatchIds(followedIds);
    }

    @Override
    public List<Artwork> getUserArtworks() {
        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getAuthorId,UserContext.getUserID())
        );
        if (artworks.isEmpty()){
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"未找到任何相关作品");
        }
        return artworks;

    }

    @Override
    public List<Artwork> getUserLikeArtworks() {
        List<Long> ids = artworkLikeMapper.selectList(
                new LambdaQueryWrapper<ArtworkLike>()
                        .eq(ArtworkLike::getUserId,UserContext.getUserID())
        ).stream().map(ArtworkLike::getArtworkId).collect(Collectors.toList());
        List<Artwork> artworks = artworkMapper.selectByIds(ids);
        if (artworks.isEmpty()){
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"未找到任何相关作品");
        }
        return artworks;
    }

    @Override
    public List<Artwork> getUserFavoriteArtworks() {
        List<Long> ids = artworkFavoriteMapper.selectList(
                new LambdaQueryWrapper<ArtworkFavorite>()
                        .eq(ArtworkFavorite::getUserId,UserContext.getUserID())
        ).stream().map(ArtworkFavorite::getArtworkId).collect(Collectors.toList());
        List<Artwork> artworks = artworkMapper.selectByIds(ids);
        if (artworks.isEmpty()){
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"未找到任何相关作品");
        }
        return artworks;
    }
}
