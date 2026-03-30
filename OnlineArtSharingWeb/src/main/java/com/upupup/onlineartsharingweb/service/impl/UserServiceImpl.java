package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.conditions.update.LambdaUpdateChainWrapper;
import com.upupup.onlineartsharingweb.dto.LoginDTO;
import com.upupup.onlineartsharingweb.dto.CreatorDashboardDto;
import com.upupup.onlineartsharingweb.dto.CreatorTrendPointDto;
import com.upupup.onlineartsharingweb.dto.PageResult;
import com.upupup.onlineartsharingweb.enums.ArtworkStatus;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.except.BusinessException;
import com.upupup.onlineartsharingweb.mapper.*;
import com.upupup.onlineartsharingweb.pojo.*;
import com.upupup.onlineartsharingweb.security.SecurityUtils;
import org.springframework.beans.factory.annotation.Value;
import com.upupup.onlineartsharingweb.service.IUserService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upupup.onlineartsharingweb.utils.JwtUtil;
import com.upupup.onlineartsharingweb.utils.Result;
import com.upupup.onlineartsharingweb.utils.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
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
    private static final String DEFAULT_AVATAR_NAME = "default.png";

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
    @Autowired
    NotificationMapper notificationMapper;
    @Autowired
    ArtworkViewMapper artworkViewMapper;
    @Autowired
    ArtworkResourceMapper artworkResourceMapper;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    SecurityUtils securityUtils;

    // 从yml文件中获取文件存储位置
    @Value("${path.avatar}")
    private String avatarDir;

/**
 * 作用：处理changeUserMessage相关逻辑。
 * 输入：user（用户对象）。
 * 输出：无返回值。
 */
    @Override
    public void changeUserMessage(User user) {
        int changeLines = userMapper.updateById(user);
        if (changeLines == 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"更新失败");
        }
    }


/**
 * 作用：删除用户按条件ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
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

/**
 * 作用：处理register相关逻辑。
 * 输入：user（用户对象）。
 * 输出：统一结果对象。
 */
    @Override
    public Result<String> register(User user) {
        // 防止前端传入id
        user.setId(null);
        if (user.getAvatar() == null || user.getAvatar().isBlank()) {
            user.setAvatar(DEFAULT_AVATAR_NAME);
        }
        // 密码加密处理
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        // 插入
        int changeLines = userMapper.insert(user);
        if (changeLines == 1){
            return Result.success(null);
        }
        else{
            return Result.error(ResultCode.DUPLICATE_RECORD,"重复记录");
        }
    }

/**
 * 作用：处理login相关逻辑。
 * 输入：loginDTO。
 * 输出：统一结果对象。
 */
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
        boolean matched = passwordEncoder.matches(loginDTO.getPassword(), user.getPassword());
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

/**
 * 作用：处理uploadAvatar相关逻辑。
 * 输入：file（上传文件）。
 * 输出：统一结果对象。
 */
    @Override
    public Result<String> uploadAvatar(MultipartFile file) throws IOException {
        Long userId = securityUtils.getCurrentUserId();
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


/**
 * 作用：获取当前用户。
 * 输入：无。
 * 输出：统一结果对象。
 */
    @Override
    public Result<User> getCurrentUser() {
        Long userId = requireCurrentUserId();
        User user = userMapper.selectById(userId);
        if (user == null){
            return Result.error(ResultCode.USER_ID_NOT_EXSIT,"查询不到当前用户信息");
        }else {
            normalizeUserAvatar(user);
            return Result.success(user);
        }
    }

/**
 * 作用：处理followCountUp相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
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

/**
 * 作用：处理followCountDown相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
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

/**
 * 作用：处理likeReceivedCountUp相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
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

/**
 * 作用：处理likeReceivedCountDown相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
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

/**
 * 作用：处理favoriteCountUp相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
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

/**
 * 作用：处理favoriteCountDown相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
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

/**
 * 作用：处理artworkCountUp相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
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

/**
 * 作用：处理artworkCountDown相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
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

/**
 * 作用：处理fanUp相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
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

/**
 * 作用：处理fanDown相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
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


/**
 * 作用：处理weatherFollowed相关逻辑。
 * 输入：id（主键ID）。
 * 输出：布尔判断结果。
 */
    @Override
    public Boolean weatherFollowed(Long id) {
        Long currentUserId = requireCurrentUserId();
        Long count = userFollowMapper.selectCount(
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowedId,id)
                        .eq(UserFollow::getFollowerId,currentUserId)
        );
        return count != 0;
    }

/**
 * 作用：提交followed。
 * 输入：id（主键ID）。
 * 输出：无返回值。
 */
    @Override
    @Transactional
    public void postFollowed(Long id) {
        Long currentUserId = requireCurrentUserId();
        // 不能关注自己
        if (id.equals(currentUserId)){
            throw new BusinessException(ResultCode.PARAM_ERROR,"不能关注自己");
        }
        // 在用户关注表中插入数据
        UserFollow userFollow = new UserFollow();
        userFollow.setFollowedId(id);
        userFollow.setFollowerId(currentUserId);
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
                        .eq(User::getId,currentUserId)
                        .setSql("follow_count = follow_count + 1")
        );
        if (changedLines == 0){
            throw new BusinessException(ResultCode.DUPLICATE_RECORD,"关注失败");
        }

        if (!currentUserId.equals(id)) {
            Notification notification = new Notification();
            notification.setReceiverId(id);
            notification.setSenderId(currentUserId);
            notification.setActionType((byte) 4);
            notification.setTitle("关注");
            notification.setContent("关注了你");
            notification.setTargetType((byte) 3);
            notification.setTargetId(id);
            changedLines = notificationMapper.insert(notification);
            if (changedLines == 0) {
                throw new BusinessException(ResultCode.SQL_ERROR, "关注通知插入失败");
            }
        }
    }

/**
 * 作用：删除followed。
 * 输入：id（主键ID）。
 * 输出：无返回值。
 */
    @Override
    public void delFollowed(Long id) {
        Long currentUserId = requireCurrentUserId();
        // 在用户关注表中删除数据
        int changedLines = userFollowMapper.delete(
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowedId,id)
                        .eq(UserFollow::getFollowerId,currentUserId)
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
                        .eq(User::getId,currentUserId)
                        .setSql("follow_count = follow_count - 1")
        );
        if (changedLines == 0){
            throw new BusinessException(ResultCode.DUPLICATE_RECORD,"取关失败");
        }
    }

/**
 * 作用：获取allfolloweds。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    @Override
    public PageResult<User> getAllFolloweds(long page, long pageSize) {
        Long userId = requireCurrentUserId();
        return paginateUsersByFollowRelation(
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowerId, userId)
                        .orderByDesc(UserFollow::getCreateTime)
                        .orderByDesc(UserFollow::getId),
                true,
                page,
                pageSize
        );
    }

/**
 * 作用：获取allfollowers。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    @Override
    public PageResult<User> getAllFollowers(long page, long pageSize) {
        Long userId = requireCurrentUserId();
        return paginateUsersByFollowRelation(
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowedId, userId)
                        .orderByDesc(UserFollow::getCreateTime)
                        .orderByDesc(UserFollow::getId),
                false,
                page,
                pageSize
        );
    }

/**
 * 作用：获取用户作品。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    @Override
    public PageResult<Artwork> getUserArtworks(long page, long pageSize) {
        Long currentUserId = requireCurrentUserId();
        return paginateArtworksByQuery(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getAuthorId,currentUserId)
                        .orderByDesc(Artwork::getCreateTime),
                page,
                pageSize
        );
    }

/**
 * 作用：获取用户作品按条件用户ID。
 * 输入：userId（用户ID）；page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    @Override
    public PageResult<Artwork> getUserArtworksByUserId(Long userId, long page, long pageSize) {
        return paginateArtworksByQuery(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getAuthorId, userId)
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                        .orderByDesc(Artwork::getCreateTime),
                page,
                pageSize
        );
    }

/**
 * 作用：获取用户点赞作品。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    @Override
    public PageResult<Artwork> getUserLikeArtworks(long page, long pageSize) {
        Long currentUserId = requireCurrentUserId();
        return paginateArtworksByRelationIds(
                artworkLikeMapper.selectCount(
                        new LambdaQueryWrapper<ArtworkLike>()
                                .eq(ArtworkLike::getUserId, currentUserId)
                ),
                artworkLikeMapper.selectList(
                        relationPageWrapper(
                                new LambdaQueryWrapper<ArtworkLike>()
                                        .eq(ArtworkLike::getUserId,currentUserId)
                                        .orderByDesc(ArtworkLike::getCreateTime)
                                        .orderByDesc(ArtworkLike::getId),
                                page,
                                pageSize
                        )
                ).stream().map(ArtworkLike::getArtworkId).toList(),
                page,
                pageSize
        );
    }

/**
 * 作用：获取用户收藏作品。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    @Override
    public PageResult<Artwork> getUserFavoriteArtworks(long page, long pageSize) {
        Long currentUserId = requireCurrentUserId();
        return paginateArtworksByRelationIds(
                artworkFavoriteMapper.selectCount(
                        new LambdaQueryWrapper<ArtworkFavorite>()
                                .eq(ArtworkFavorite::getUserId, currentUserId)
                ),
                artworkFavoriteMapper.selectList(
                        relationPageWrapper(
                                new LambdaQueryWrapper<ArtworkFavorite>()
                                        .eq(ArtworkFavorite::getUserId,currentUserId)
                                        .orderByDesc(ArtworkFavorite::getCreateTime)
                                        .orderByDesc(ArtworkFavorite::getId),
                                page,
                                pageSize
                        )
                ).stream().map(ArtworkFavorite::getArtworkId).toList(),
                page,
                pageSize
        );
    }

/**
 * 作用：获取用户viewed作品。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    @Override
    public PageResult<Artwork> getUserViewedArtworks(long page, long pageSize) {
        Long currentUserId = requireCurrentUserId();
        long total = artworkViewMapper.selectCount(
                new LambdaQueryWrapper<ArtworkView>()
                        .eq(ArtworkView::getUserId, currentUserId)
        );
        List<Long> ids = artworkViewMapper.selectList(
                relationPageWrapper(
                        new LambdaQueryWrapper<ArtworkView>()
                                .eq(ArtworkView::getUserId, currentUserId)
                                .orderByDesc(ArtworkView::getViewTime)
                                .orderByDesc(ArtworkView::getId),
                        page,
                        pageSize
                )
        ).stream().map(ArtworkView::getArtworkId).distinct().toList();
        return paginateArtworksByRelationIds(total, ids, page, pageSize);
    }

/**
 * 作用：搜索用户按条件keyword。
 * 输入：keyword（关键词）；page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    @Override
    public PageResult<User> searchUsersByKeyword(String keyword, long page, long pageSize) {
        LambdaQueryWrapper<User> baseWrapper = new LambdaQueryWrapper<User>()
                .like(User::getUsername, keyword);
        long total = userMapper.selectCount(baseWrapper);
        List<User> users = total == 0
                ? Collections.emptyList()
                : userMapper.selectList(
                        relationPageWrapper(
                                new LambdaQueryWrapper<User>()
                                        .like(User::getUsername, keyword)
                                        .select(User::getId, User::getUsername, User::getAvatar, User::getBio, User::getEmail)
                                        .orderByDesc(User::getId),
                                page,
                                pageSize
                        )
                );
        normalizeUserAvatars(users);
        return buildPageResult(users, page, pageSize, total);
    }

/**
 * 作用：获取用户summaries按条件ID集合。
 * 输入：userIds。
 * 输出：列表数据。
 */
    @Override
    public List<User> getUserSummariesByIds(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> distinctIds = userIds.stream()
                .filter(id -> id != null && id > 0)
                .collect(Collectors.collectingAndThen(Collectors.toCollection(LinkedHashSet::new), List::copyOf));
        if (distinctIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<User> users = userMapper.selectList(
                new LambdaQueryWrapper<User>()
                        .in(User::getId, distinctIds)
                        .select(User::getId, User::getUsername, User::getAvatar)
        );
        normalizeUserAvatars(users);
        return users;
    }

/**
 * 作用：获取creator总览。
 * 输入：无。
 * 输出：CreatorDashboardDto 类型结果。
 */
    @Override
    public CreatorDashboardDto getCreatorDashboard() {
        Long currentUserId = requireCurrentUserId();
        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getAuthorId, currentUserId)
                        .select(
                                Artwork::getId,
                                Artwork::getStatus,
                                Artwork::getViewCount,
                                Artwork::getLikeCount,
                                Artwork::getFavoriteCount,
                                Artwork::getCreateTime
                        )
        );

        CreatorDashboardDto dto = new CreatorDashboardDto();
        dto.setTotalArtworks(artworks.size());
        dto.setPendingArtworks(artworks.stream().filter(item -> item.getStatus() == ArtworkStatus.PENDING).count());
        dto.setApprovedArtworks(artworks.stream().filter(item -> item.getStatus() == ArtworkStatus.APPROVED).count());
        dto.setRejectedArtworks(artworks.stream().filter(item -> item.getStatus() == ArtworkStatus.REJECTED).count());
        dto.setTotalViews(artworks.stream().mapToLong(item -> item.getViewCount() == null ? 0 : item.getViewCount()).sum());
        dto.setTotalLikes(artworks.stream().mapToLong(item -> item.getLikeCount() == null ? 0 : item.getLikeCount()).sum());
        dto.setTotalFavorites(artworks.stream().mapToLong(item -> item.getFavoriteCount() == null ? 0 : item.getFavoriteCount()).sum());
        dto.setRecentTrends(buildCreatorTrends(artworks));
        return dto;
    }

/**
 * 作用：构建creatortrends。
 * 输入：artworks（作品集合）。
 * 输出：列表数据。
 */
    private List<CreatorTrendPointDto> buildCreatorTrends(List<Artwork> artworks) {
        Map<LocalDate, Long> artworkCountMap = artworks.stream()
                .filter(item -> item.getCreateTime() != null)
                .collect(Collectors.groupingBy(item -> item.getCreateTime().toLocalDate(), Collectors.counting()));

        List<CreatorTrendPointDto> trends = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            CreatorTrendPointDto point = new CreatorTrendPointDto();
            point.setLabel(String.format("%02d-%02d", day.getMonthValue(), day.getDayOfMonth()));
            point.setArtworks(artworkCountMap.getOrDefault(day, 0L));
            trends.add(point);
        }
        return trends;
    }

/**
 * 作用：处理relationPageWrapper相关逻辑。
 * 输入：wrapper；page（页码）；pageSize（每页数量）。
 * 输出：<T> LambdaQueryWrapper<T> 类型结果。
 */
    private <T> LambdaQueryWrapper<T> relationPageWrapper(LambdaQueryWrapper<T> wrapper, long page, long pageSize) {
        long normalizedPage = Math.max(1, page);
        long normalizedPageSize = Math.max(1, pageSize);
        long offset = (normalizedPage - 1) * normalizedPageSize;
        return wrapper.last("limit " + offset + "," + normalizedPageSize);
    }

    private PageResult<User> paginateUsersByFollowRelation(LambdaQueryWrapper<UserFollow> relationWrapper,
                                                           boolean useFollowedId,
                                                           long page,
                                                           long pageSize) {
        long total = userFollowMapper.selectCount(relationWrapper);
        List<Long> ids = total == 0
                ? Collections.emptyList()
                : userFollowMapper.selectList(relationPageWrapper(relationWrapper, page, pageSize)).stream()
                .map(item -> useFollowedId ? item.getFollowedId() : item.getFollowerId())
                .toList();
        List<User> users = loadUsersInOrder(ids);
        return buildPageResult(users, page, pageSize, total);
    }

/**
 * 作用：处理paginateArtworksByQuery相关逻辑。
 * 输入：wrapper；page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    private PageResult<Artwork> paginateArtworksByQuery(LambdaQueryWrapper<Artwork> wrapper, long page, long pageSize) {
        long total = artworkMapper.selectCount(wrapper);
        List<Artwork> artworks = total == 0
                ? Collections.emptyList()
                : artworkMapper.selectList(relationPageWrapper(wrapper, page, pageSize));
        return buildPageResult(artworks, page, pageSize, total);
    }

    private PageResult<Artwork> paginateArtworksByRelationIds(long total,
                                                              List<Long> artworkIds,
                                                              long page,
                                                              long pageSize) {
        List<Artwork> artworks = loadArtworksInOrder(artworkIds);
        return buildPageResult(artworks, page, pageSize, total);
    }

/**
 * 作用：加载用户inorder。
 * 输入：userIds。
 * 输出：列表数据。
 */
    private List<User> loadUsersInOrder(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<User> users = userMapper.selectBatchIds(userIds);
        if (users.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Integer> orderMap = new HashMap<>();
        for (int i = 0; i < userIds.size(); i++) {
            orderMap.put(userIds.get(i), i);
        }
        users.sort(Comparator.comparingInt(item -> orderMap.getOrDefault(item.getId(), Integer.MAX_VALUE)));
        normalizeUserAvatars(users);
        return users;
    }

/**
 * 作用：规范化用户avatars。
 * 输入：users。
 * 输出：无返回值。
 */
    private void normalizeUserAvatars(List<User> users) {
        if (users == null || users.isEmpty()) {
            return;
        }
        for (User user : users) {
            normalizeUserAvatar(user);
        }
    }

/**
 * 作用：规范化用户头像。
 * 输入：user（用户对象）。
 * 输出：无返回值。
 */
    private void normalizeUserAvatar(User user) {
        if (user == null) {
            return;
        }
        String avatar = user.getAvatar();
        if (avatar == null || avatar.isBlank()) {
            user.setAvatar(DEFAULT_AVATAR_NAME);
        }
    }

/**
 * 作用：加载作品inorder。
 * 输入：artworkIds。
 * 输出：列表数据。
 */
    private List<Artwork> loadArtworksInOrder(List<Long> artworkIds) {
        if (artworkIds == null || artworkIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Artwork> artworks = artworkMapper.selectByIds(artworkIds);
        if (artworks.isEmpty()) {
            return Collections.emptyList();
        }
        fillCoverAspectRatios(artworks);
        Map<Long, Integer> orderMap = new HashMap<>();
        for (int i = 0; i < artworkIds.size(); i++) {
            orderMap.put(artworkIds.get(i), i);
        }
        artworks.sort(Comparator.comparingInt(item -> orderMap.getOrDefault(item.getId(), Integer.MAX_VALUE)));
        return artworks;
    }

/**
 * 作用：填充封面aspectratios。
 * 输入：artworks（作品集合）。
 * 输出：无返回值。
 */
    private void fillCoverAspectRatios(List<Artwork> artworks) {
        if (artworks == null || artworks.isEmpty()) {
            return;
        }

        List<Long> coverResourceIds = artworks.stream()
                .map(Artwork::getCoverResourceId)
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();
        if (coverResourceIds.isEmpty()) {
            return;
        }

        Map<Long, ArtworkResource> resourceMap = artworkResourceMapper.selectBatchIds(coverResourceIds).stream()
                .collect(Collectors.toMap(ArtworkResource::getId, item -> item, (left, right) -> left));

        for (Artwork artwork : artworks) {
            Long coverResourceId = artwork.getCoverResourceId();
            if (coverResourceId == null) {
                continue;
            }
            ArtworkResource resource = resourceMap.get(coverResourceId);
            if (resource == null) {
                continue;
            }
            Integer mediaWidth = resource.getMediaWidth();
            Integer mediaHeight = resource.getMediaHeight();
            if (mediaWidth != null && mediaHeight != null && mediaWidth > 0 && mediaHeight > 0) {
                artwork.setCoverAspectRatio((double) mediaWidth / mediaHeight);
            }
        }
    }

/**
 * 作用：构建分页result。
 * 输入：records；page（页码）；pageSize（每页数量）；total。
 * 输出：<T> PageResult<T> 类型结果。
 */
    private <T> PageResult<T> buildPageResult(List<T> records, long page, long pageSize, long total) {
        long normalizedPage = Math.max(1, page);
        long normalizedPageSize = Math.max(1, pageSize);
        PageResult<T> result = new PageResult<>();
        result.setPage(normalizedPage);
        result.setPageSize(normalizedPageSize);
        result.setTotal(total);
        result.setTotalPages(total == 0 ? 0 : (total + normalizedPageSize - 1) / normalizedPageSize);
        result.setRecords(records == null ? Collections.emptyList() : records);
        return result;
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
