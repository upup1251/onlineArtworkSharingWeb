package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fasterxml.jackson.core.sym.CharsToNameCanonicalizer;
import com.upupup.onlineartsharingweb.cache.HotArtworkCacheService;
import com.upupup.onlineartsharingweb.dto.ArtworkDuplicateCandidateDto;
import com.upupup.onlineartsharingweb.dto.ArtworkResourceUploadResult;
import com.upupup.onlineartsharingweb.dto.PageResult;
import com.upupup.onlineartsharingweb.enums.ArtworkStatus;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.except.BusinessException;
import com.upupup.onlineartsharingweb.mapper.*;
import com.upupup.onlineartsharingweb.pojo.*;
import com.upupup.onlineartsharingweb.security.SecurityUtils;
import com.upupup.onlineartsharingweb.service.IArtworkService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import com.upupup.onlineartsharingweb.utils.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.kafka.SslBundleSslEngineFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.multipart.MultipartFile;


import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.util.Collections;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * <p>
 * 作品表 服务实现类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Service
public class ArtworkServiceImpl extends ServiceImpl<ArtworkMapper, Artwork> implements IArtworkService {
    private static final long PUBLIC_RESOURCE_CACHE_SECONDS = 86400;
    private static final long PRIVATE_RESOURCE_CACHE_SECONDS = 300;
    private static final int VIDEO_MAX_WIDTH = 1280;
    private static final int VIDEO_CRF = 28;
    private static final String VIDEO_PRESET = "veryfast";
    private static final long VIDEO_TRANSCODE_THRESHOLD_BYTES = 30L * 1024 * 1024;
    private final Map<String, WatermarkedPreview> previewResourceCache = new ConcurrentHashMap<>();
    private final Map<String, WatermarkedPreview> rawResourceCache = new ConcurrentHashMap<>();

    @Autowired
    ArtworkMapper artworkMapper;

    @Autowired
    ArtworkResourceMapper artworkResourceMapper;

    @Autowired
    ArtworkViewMapper artworkViewMapper;

    @Autowired
    ArtworkLikeMapper artworkLikeMapper;

    @Autowired
    ArtworkFavoriteMapper artworkFavoriteMapper;

    @Autowired
    CommentMapper commentMapper;

    @Autowired
    CommentLikeMapper commentLikeMapper;

    @Autowired
    ArtworkTagMapper artworkTagMapper;

    @Autowired
    CategoryMapper categoryMapper;

    @Autowired
    NotificationMapper notificationMapper;

    @Autowired
    TagMapper tagMapper;

    @Autowired
    AuditLogMapper auditLogMapper;

    @Autowired
    UserMapper userMapper;

    @Autowired
    UserFollowMapper userFollowMapper;

    @Autowired
    HotArtworkCacheService hotArtworkCacheService;

    @Autowired
    SecurityUtils securityUtils;


    @Value("${path.artwork-resource}")
    private String artworkResourceDir;

    @Value("${hot-score.weights.approve:20}")
    private int approveHeatWeight;

    @Value("${hot-score.weights.view:1}")
    private int viewHeatWeight;

    @Value("${hot-score.weights.like:10}")
    private int likeHeatWeight;

    @Value("${hot-score.weights.favorite:12}")
    private int favoriteHeatWeight;

    @Value("${hot-score.weights.comment:8}")
    private int commentHeatWeight;

    @Value("${hot-score.weights.comment-like:3}")
    private int commentLikeHeatWeight;

    @Value("${hot-score.ranking.author-max-count:2}")
    private int hotRankingAuthorMaxCount;

    @Value("${hot-score.ranking.fresh-days:7}")
    private int hotRankingFreshDays;

    @Value("${hot-score.ranking.fresh-bonus-max:15}")
    private int hotRankingFreshBonusMax;

    @Value("${hot-score.ranking.default-window:all}")
    private String hotRankingDefaultWindow;

    @Value("${hot-score.view-cooldown-minutes:30}")
    private long hotViewCooldownMinutes;

    @Value("${recommend.weights.liked-artwork:5}")
    private double recommendLikedArtworkWeight;

    @Value("${recommend.weights.favorite-artwork:7}")
    private double recommendFavoriteArtworkWeight;

    @Value("${recommend.weights.viewed-artwork:2}")
    private double recommendViewedArtworkWeight;

    @Value("${recommend.weights.followed-author:8}")
    private double recommendFollowedAuthorWeight;

    @Value("${recommend.weights.same-author:6}")
    private double recommendSameAuthorWeight;

    @Value("${recommend.weights.same-category:4}")
    private double recommendSameCategoryWeight;

    @Value("${recommend.weights.same-tag:3}")
    private double recommendSameTagWeight;

    @Value("${recommend.weights.hot-score-factor:0.08}")
    private double recommendHotScoreFactor;

    @Value("${recommend.weights.fresh-bonus-max:10}")
    private double recommendFreshBonusMax;

    @Value("${recommend.max-view-history:40}")
    private int recommendMaxViewHistory;

    @Value("${copyright.preview-watermark.platform:OnlineArt}")
    private String watermarkPlatformName;

/**
 * 作用：处理ArtworkServiceImpl相关逻辑。
 * 输入：无。
 * 输出：public 类型结果。
 */
    public ArtworkServiceImpl() {
        super();
    }

/**
 * 作用：提交作品。
 * 输入：artwork（作品对象）。
 * 输出：无返回值。
 */
    @Override
    public void postArtwork(Artwork artwork) {
        // 防止用户传入id（数据库自增）
        artwork.setId(null);
        // 前端不会传入authorid
        artwork.setAuthorId(requireCurrentUserId());
        if (artwork.getCopyrightType() == null) {
            artwork.setCopyrightType((byte) 0);
        }
        int changedLines = artworkMapper.insert(artwork);
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "作品上传失败");
        }
    }

/**
 * 作用：提交作品draft。
 * 输入：artwork（作品对象）。
 * 输出：Long 类型结果。
 */
    @Override
    public Long postArtworkDraft(Artwork artwork) {
        // 防止用户传入id（数据库自增）
        artwork.setId(null);
        // 前端不会传入authorid
        artwork.setAuthorId(requireCurrentUserId());
        if (artwork.getCopyrightType() == null) {
            artwork.setCopyrightType((byte) 0);
        }
        // 设置作品状态为草稿
        artwork.setStatus(ArtworkStatus.DRAFT);
        int changedLines = artworkMapper.insert(artwork);
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "作品上传失败");
        }
        return artwork.getId();
    }

/**
 * 作用：发布作品fromdraft。
 * 输入：id（主键ID）。
 * 输出：无返回值。
 */
    @Override
    public void publishArtworkFromDraft(Long id) {
        int changedLines = artworkMapper.update(
                new LambdaUpdateWrapper<Artwork>()
                        .eq(Artwork::getId, id)
                        .set(Artwork::getStatus, ArtworkStatus.PENDING)
        );
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "作品发布失败");
        }
    }

/**
 * 作用：获取资源name按条件ID。
 * 输入：id（主键ID）。
 * 输出：String 类型结果。
 */
    @Override
    public String getResourcesNameById(Long id) {
        String artworkResourceCoverUrl = artworkResourceMapper.selectOne(
                new LambdaQueryWrapper<ArtworkResource>()
                        .eq(ArtworkResource::getId,id)
        ).getResourceUrl();
        if (artworkResourceCoverUrl == null){
            return "default.png";
        }
        return artworkResourceCoverUrl;
    }

/**
 * 作用：提交作品资源。
 * 输入：artworkResource；file（上传文件）。
 * 输出：统一结果对象。
 */
    @Transactional
    @Override
    public Result<ArtworkResourceUploadResult> postArtworkResources(ArtworkResource artworkResource, MultipartFile file) {
        artworkResource.setId(null);
        if (artworkResource.getArtworkId() == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "作品ID不能为空");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "上传文件不能为空");
        }

        Artwork artwork = artworkMapper.selectById(artworkResource.getArtworkId());
        if (artwork == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "指定作品不存在");
        }

        Long currentUserId = requireCurrentUserId();
        if (!currentUserId.equals(artwork.getAuthorId()) && !isAdmin(currentUserId)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "无权上传该作品资源");
        }

        validateArtworkResourceType(artworkResource, file);
        // 获取原始文件名
        String originalFileName = file.getOriginalFilename(); // e.g. "pic.png"
        // 获取后缀
        String suffix = "";
        if (originalFileName != null && originalFileName.contains(".")) {
            suffix = originalFileName.substring(originalFileName.lastIndexOf("."));
        }

        // 设置文件保存位置
        String fileName = artworkResource.getArtworkId().toString() + artworkResource.getSortOrder().toString() + suffix;
        Path filePath = Paths.get(artworkResourceDir+'/' + fileName);
        artworkResource.setResourceUrl(fileName);

        try {
            // 确保目录存在
            Files.createDirectories(filePath.getParent());
            // 保存文件并同步记录SHA-256摘要，作为版权留证
            artworkResource.setFileHash(saveFileAndComputeHash(file, filePath));
            transcodeVideoResourceIfNeeded(artworkResource, filePath);
            fillMediaDimensions(artworkResource, filePath);

            // 存到数据库相关操作
            int changedLines = artworkResourceMapper.insert(artworkResource);
            if (changedLines <= 0) {
                // 插入失败，删除文件
                deleteResourceWithPoster(artworkResource);
                return Result.error(ResultCode.SQL_ERROR, "作品资源上传失败");
            }
            // 如果是封面，更新作品表
            if (artworkResource.getSortOrder() == 0) {
                artwork.setCoverResourceId(artworkResource.getId());
                changedLines = artworkMapper.updateById(artwork);
                if (changedLines <= 0) {
                    // 更新失败：删除文件+事务回滚
                    deleteResourceWithPoster(artworkResource);
                    throw new RuntimeException("作品封面更新失败");
                }
            }
            refreshArtworkType(artworkResource.getArtworkId());
            evictArtworkResourceCaches();
            ArtworkResourceUploadResult uploadResult = new ArtworkResourceUploadResult();
            uploadResult.setMessage("作品资源上传成功");
            uploadResult.setFileHash(artworkResource.getFileHash());
            if (artwork.getStatus() != ArtworkStatus.DRAFT) {
                List<ArtworkDuplicateCandidateDto> duplicateCandidates = findDuplicateCandidates(
                        artworkResource.getArtworkId(),
                        artworkResource.getFileHash()
                );
                uploadResult.setDuplicateCandidates(duplicateCandidates);
                uploadResult.setDuplicateCandidateCount(duplicateCandidates.size());
            } else {
                uploadResult.setDuplicateCandidates(Collections.emptyList());
                uploadResult.setDuplicateCandidateCount(0);
            }
            return Result.success(uploadResult);
        } catch (IOException e) {
            throw new BusinessException(ResultCode.FILE_ERROR, "文件保存失败");
        }
    }

/**
 * 作用：获取作品。
 * 输入：无。
 * 输出：统一结果对象。
 */
    @Override
    public Result<List<Artwork>> getArtworks() {
        List<Long> cachedArtworkIds = hotArtworkCacheService.getLatestArtworkIds();
        if (cachedArtworkIds != null) {
            return Result.success(loadArtworksByIdsInOrder(cachedArtworkIds));
        }

        List<Artwork> artworks = queryLatestArtworks();
        hotArtworkCacheService.cacheLatestArtworkIds(artworks.stream().map(Artwork::getId).toList());
        return Result.success(artworks);
    }

/**
 * 作用：获取关注作品。
 * 输入：无。
 * 输出：统一结果对象。
 */
    @Override
    public Result<List<Artwork>> getFollowingArtworks() {
        Long currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId == null) {
            return Result.success(Collections.emptyList());
        }

        List<Long> followedIds = userFollowMapper.selectList(
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowerId, currentUserId)
        ).stream().map(UserFollow::getFollowedId).distinct().toList();

        if (followedIds.isEmpty()) {
            return Result.success(Collections.emptyList());
        }

        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                        .in(Artwork::getAuthorId, followedIds)
                        .orderByDesc(Artwork::getCreateTime)
        );
        return Result.success(artworks);
    }

/**
 * 作用：获取热门作品。
 * 输入：window（时间窗口）。
 * 输出：统一结果对象。
 */
    @Override
    public Result<List<Artwork>> getHotArtworks(String window) {
        List<Long> cachedArtworkIds = hotArtworkCacheService.getHotArtworkIds(window);
        if (cachedArtworkIds != null) {
            return Result.success(loadArtworksByIdsInOrder(cachedArtworkIds));
        }

        LocalDateTime windowStart = resolveHotWindowStart(window);
        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
        ).stream()
                .filter(artwork -> matchesWindow(artwork, windowStart))
                .sorted(
                        Comparator.<Artwork>comparingDouble(artwork -> calculateHotRankingScore(artwork, windowStart)).reversed()
                                .thenComparing(Artwork::getLastActiveTime, Comparator.nullsLast(Comparator.reverseOrder()))
                                .thenComparing(Artwork::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder()))
                )
                .toList();
        hotArtworkCacheService.cacheHotArtworkIds(window, artworks.stream().map(Artwork::getId).toList());
        return Result.success(artworks);
    }

/**
 * 作用：获取推荐作品。
 * 输入：无。
 * 输出：统一结果对象。
 */
    @Override
    public Result<List<Artwork>> getRecommendedArtworks() {
        Long currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId == null) {
            return getHotArtworks("all");
        }

        RecommendationProfile profile = buildRecommendationProfile(currentUserId);
        if (profile.preferenceStrength <= 0) {
            return getHotArtworks("all");
        }

        List<Artwork> recommended = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
        ).stream()
                .filter(artwork -> !currentUserId.equals(artwork.getAuthorId()))
                .filter(artwork -> !profile.excludedArtworkIds.contains(artwork.getId()))
                .map(artwork -> buildScoredArtwork(artwork, profile))
                .filter(item -> item.score > 0)
                .sorted(
                        Comparator.comparingDouble((ScoredArtwork item) -> item.score).reversed()
                                .thenComparing(item -> item.artwork.getLastActiveTime(), Comparator.nullsLast(Comparator.reverseOrder()))
                                .thenComparing(item -> item.artwork.getCreateTime(), Comparator.nullsLast(Comparator.reverseOrder()))
                )
                .map(item -> item.artwork)
                .toList();

        if (recommended.isEmpty()) {
            return getHotArtworks("all");
        }
        return Result.success(recommended);
    }

/**
 * 作用：搜索作品。
 * 输入：keyword（关键词）。
 * 输出：统一结果对象。
 */
    @Override
    public Result<List<Artwork>> searchArtworks(String keyword) {
        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                        .like(Artwork::getTitle, keyword)
                        .orderByDesc(Artwork::getCreateTime)
        );
        return Result.success(artworks);
    }

/**
 * 作用：搜索作品按条件分类。
 * 输入：keyword（关键词）。
 * 输出：统一结果对象。
 */
    @Override
    public Result<List<Artwork>> searchArtworksByCategory(String keyword) {
        List<Long> categoryIds = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>()
                        .like(Category::getName, keyword)
        ).stream().map(Category::getId).toList();

        if (categoryIds.isEmpty()) {
            return Result.success(Collections.emptyList());
        }

        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                        .in(Artwork::getCategoryId, categoryIds)
                        .orderByDesc(Artwork::getCreateTime)
        );
        return Result.success(artworks);
    }

/**
 * 作用：搜索作品按条件标签。
 * 输入：keyword（关键词）。
 * 输出：统一结果对象。
 */
    @Override
    public Result<List<Artwork>> searchArtworksByTag(String keyword) {
        List<Long> tagIds = tagMapper.selectList(
                new LambdaQueryWrapper<Tag>()
                        .like(Tag::getName, keyword)
        ).stream().map(Tag::getId).toList();

        if (tagIds.isEmpty()) {
            return Result.success(Collections.emptyList());
        }

        List<Long> artworkIds = artworkTagMapper.selectList(
                new LambdaQueryWrapper<ArtworkTag>()
                        .in(ArtworkTag::getTagId, tagIds)
        ).stream().map(ArtworkTag::getArtworkId).distinct().toList();

        if (artworkIds.isEmpty()) {
            return Result.success(Collections.emptyList());
        }

        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                        .in(Artwork::getId, artworkIds)
                        .orderByDesc(Artwork::getCreateTime)
        );
        return Result.success(artworks);
    }

/**
 * 作用：获取作品按条件ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @Override
    public Result<Artwork> getArtworkById(Long id) {
        Artwork artwork = artworkMapper.selectById(id);
        if (artwork == null) {
            return Result.error(ResultCode.PARAM_ERROR, "指定ID作品不存在");
        }
        if (!canAccessArtwork(artwork)) {
            return Result.error(ResultCode.NO_RECORD_FOUND, "指定作品暂不可查看");
        }
        fillReportRemovedFlags(Collections.singletonList(artwork));
        fillCoverAspectRatios(Collections.singletonList(artwork));
        return Result.success(artwork);
    }

/**
 * 作用：获取待处理作品。
 * 输入：无。
 * 输出：统一结果对象。
 */
    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<Artwork>> getPendingArtworks() {
        List<Artwork> artworks = queryAuditArtworksByStatus(ArtworkStatus.PENDING);
        artworks.forEach(this::fillDuplicateSummary);
        return Result.success(artworks);
    }

/**
 * 作用：获取审核作品。
 * 输入：status（状态值）。
 * 输出：统一结果对象。
 */
    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<Artwork>> getAuditArtworks(Byte status) {
        ArtworkStatus artworkStatus = parseAuditArtworkStatus(status);
        List<Artwork> artworks = queryAuditArtworksByStatus(artworkStatus);
        if (artworkStatus == ArtworkStatus.PENDING) {
            artworks.forEach(this::fillDuplicateSummary);
        }
        return Result.success(artworks);
    }

/**
 * 作用：获取待处理作品数量。
 * 输入：无。
 * 输出：Long 类型结果。
 */
    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public Long getPendingArtworkCount() {
        return artworkMapper.selectCount(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.PENDING)
        );
    }

/**
 * 作用：审核通过作品。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public Result<String> approveArtwork(Long id) {
        Artwork artwork = artworkMapper.selectById(id);
        if (artwork == null) {
            return Result.error(ResultCode.PARAM_ERROR, "指定作品不存在");
        }
        int changedLines = artworkMapper.update(
                new LambdaUpdateWrapper<Artwork>()
                        .eq(Artwork::getId, id)
                        .set(Artwork::getStatus, ArtworkStatus.APPROVED)
        );
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "审核通过失败");
        }
        boostArtworkHeat(id, approveHeatWeight, true);
        evictHotArtworkCaches();
        evictLatestArtworkCache();
        saveAuditLog(id, (byte) 1, null);
        saveAuditNotification(artwork, true, null);
        saveFollowerPublishNotifications(artwork);
        return Result.success("审核通过");
    }

/**
 * 作用：审核驳回作品。
 * 输入：id（主键ID）；reason（原因说明）。
 * 输出：统一结果对象。
 */
    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public Result<String> rejectArtwork(Long id, String reason) {
        Artwork artwork = artworkMapper.selectById(id);
        if (artwork == null) {
            return Result.error(ResultCode.PARAM_ERROR, "指定作品不存在");
        }
        int changedLines = artworkMapper.update(
                new LambdaUpdateWrapper<Artwork>()
                        .eq(Artwork::getId, id)
                        .set(Artwork::getStatus, ArtworkStatus.REJECTED)
        );
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "审核驳回失败");
        }
        evictHotArtworkCaches();
        evictLatestArtworkCache();
        saveAuditLog(id, (byte) 2, reason);
        saveAuditNotification(artwork, false, reason);
        return Result.success("审核驳回成功");
    }

/**
 * 作用：撤销审核作品。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public Result<String> undoAuditArtwork(Long id) {
        Artwork artwork = artworkMapper.selectById(id);
        if (artwork == null) {
            return Result.error(ResultCode.PARAM_ERROR, "指定作品不存在");
        }
        if (artwork.getStatus() != ArtworkStatus.APPROVED && artwork.getStatus() != ArtworkStatus.REJECTED) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "当前作品不在可撤销的审核状态");
        }

        ArtworkStatus previousStatus = artwork.getStatus();
        int changedLines = artworkMapper.update(
                new LambdaUpdateWrapper<Artwork>()
                        .eq(Artwork::getId, id)
                        .set(Artwork::getStatus, ArtworkStatus.PENDING)
        );
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "撤销审核失败");
        }

        if (previousStatus == ArtworkStatus.APPROVED) {
            boostArtworkHeat(id, -approveHeatWeight, false);
            evictLatestArtworkCache();
        } else {
            evictHotArtworkCaches();
            evictLatestArtworkCache();
        }
        saveAuditLog(id, (byte) 0, "撤销审核结论，重新进入待审核");
        saveAuditUndoNotification(artwork);
        return Result.success("已撤销审核结论");
    }

/**
 * 作用：获取作品资源按条件ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @Override
    public Result<List<ArtworkResource>> getArtworkResourcesById(Long id) {
        Artwork artwork = artworkMapper.selectById(id);
        if (artwork == null || !canAccessArtwork(artwork)) {
            return Result.error(ResultCode.NO_RECORD_FOUND, "没有找到指定作品的相关资源");
        }
        List<ArtworkResource> artworkResources = artworkResourceMapper.selectList(
                new LambdaQueryWrapper<ArtworkResource>()
                        .eq(ArtworkResource::getArtworkId, id)
                        .orderByAsc(ArtworkResource::getSortOrder)
        );
        if (artworkResources == null) {
            return Result.error(ResultCode.SQL_ERROR, "没有找到指定作品的相关资源");
        } else {
            return Result.success(artworkResources);
        }
    }

/**
 * 作用：删除作品按条件ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @Override
    public Result<String> delArtworkById(Long id) {
        Artwork existingArtwork = artworkMapper.selectById(id);
        if (existingArtwork == null) {
            return Result.error(ResultCode.PARAM_ERROR, "指定作品不存在");
        }

        Long currentUserId = requireCurrentUserId();
        if (currentUserId == null || (!currentUserId.equals(existingArtwork.getAuthorId()) && !isAdmin(currentUserId))) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "无权删除该作品");
        }

        clearArtworkResources(id);

        artworkTagMapper.delete(
                new LambdaQueryWrapper<ArtworkTag>()
                        .eq(ArtworkTag::getArtworkId, id)
        );

        int changedLines = artworkMapper.deleteById(id);
        if (changedLines <= 0) {
            return Result.error(ResultCode.SQL_ERROR, "无法删除指定作品");
        }
        evictArtworkResourceCaches();
        evictHotArtworkCaches();
        evictLatestArtworkCache();
        return Result.success("删除成功");
    }

/**
 * 作用：更新作品按条件ID。
 * 输入：artwork（作品对象）。
 * 输出：统一结果对象。
 */
    @Override
    public Result<String> updateArtworkById(Artwork artwork) {
        if (artwork.getId() == null) {
            return Result.error(ResultCode.PARAM_ERROR, "作品ID不能为空");
        }

        Artwork existingArtwork = artworkMapper.selectById(artwork.getId());
        if (existingArtwork == null) {
            return Result.error(ResultCode.PARAM_ERROR, "指定作品不存在");
        }

        Long currentUserId = requireCurrentUserId();
        if (currentUserId == null || (!currentUserId.equals(existingArtwork.getAuthorId()) && !isAdmin(currentUserId))) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "无权修改该作品");
        }

        Artwork updateArtwork = new Artwork();
        updateArtwork.setId(artwork.getId());
        updateArtwork.setTitle(artwork.getTitle());
        updateArtwork.setDescription(artwork.getDescription());
        updateArtwork.setCategoryId(artwork.getCategoryId());
        updateArtwork.setVisibility(artwork.getVisibility());
        updateArtwork.setCopyrightType(artwork.getCopyrightType());

        int changedLines = artworkMapper.updateById(updateArtwork);
        if (changedLines > 0) {
            evictArtworkResourceCaches();
            evictLatestArtworkCache();
            return Result.success("修改成功");
        } else {
            return Result.error(ResultCode.SQL_ERROR, "修改失败");
        }
    }

/**
 * 作用：获取水印预览。
 * 输入：resourceId（资源ID）；mode（模式）。
 * 输出：WatermarkedPreview 类型结果。
 */
    public WatermarkedPreview getWatermarkedPreview(Long resourceId, String mode) {
        ArtworkResource resource = artworkResourceMapper.selectById(resourceId);
        if (resource == null) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "指定资源不存在");
        }

        Artwork artwork = artworkMapper.selectById(resource.getArtworkId());
        if (artwork == null || !canAccessArtwork(artwork)) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "指定作品资源暂不可查看");
        }

        Path filePath = resolveResourcePath(resource.getResourceUrl());
        if (!Files.exists(filePath)) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "作品资源文件不存在");
        }

        String previewCacheKey = buildPreviewCacheKey(resource, artwork, mode);
        WatermarkedPreview cachedPreview = previewResourceCache.get(previewCacheKey);
        if (cachedPreview != null) {
            return cachedPreview;
        }

        Path previewPath = filePath;
        String previewName = resource.getResourceUrl();
        if (resource.getType() != null && resource.getType() == 1) {
            ensureVideoPoster(resource, filePath);
            Path posterPath = resolveVideoPosterPath(resource);
            if (posterPath == null || !Files.exists(posterPath)) {
                throw new BusinessException(ResultCode.FILE_ERROR, "视频封面文件不存在");
            }
            previewPath = posterPath;
            previewName = posterPath.getFileName().toString();
        }

        String format = resolveImageFormat(previewName);
        try {
            BufferedImage source = ImageIO.read(previewPath.toFile());
            if (source == null) {
                throw new BusinessException(ResultCode.FILE_ERROR, "资源解析失败");
            }
            User author = userMapper.selectById(artwork.getAuthorId());
            BufferedImage watermarked = applyWatermark(source, artwork, author, mode);
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            ImageIO.write(watermarked, format, outputStream);
            WatermarkedPreview preview = new WatermarkedPreview(
                    outputStream.toByteArray(),
                    resolveContentType(format),
                    resolveCacheSeconds(artwork),
                    resolveCacheControl(artwork)
            );
            previewResourceCache.put(previewCacheKey, preview);
            return preview;
        } catch (IOException e) {
            throw new BusinessException(ResultCode.FILE_ERROR, "水印预览生成失败");
        }
    }

/**
 * 作用：获取原始资源。
 * 输入：resourceId（资源ID）。
 * 输出：WatermarkedPreview 类型结果。
 */
    public WatermarkedPreview getRawResource(Long resourceId) {
        ArtworkResource resource = artworkResourceMapper.selectById(resourceId);
        if (resource == null) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "指定资源不存在");
        }

        Artwork artwork = artworkMapper.selectById(resource.getArtworkId());
        if (artwork == null || !canAccessArtwork(artwork)) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "指定作品资源暂不可查看");
        }

        Path filePath = resolveResourcePath(resource.getResourceUrl());
        if (!Files.exists(filePath)) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "作品资源文件不存在");
        }

        String rawCacheKey = buildRawCacheKey(resource, artwork);
        WatermarkedPreview cachedPreview = rawResourceCache.get(rawCacheKey);
        if (cachedPreview != null) {
            return cachedPreview;
        }

        try {
            WatermarkedPreview preview = new WatermarkedPreview(
                    Files.readAllBytes(filePath),
                    detectContentType(filePath, resource.getResourceUrl()),
                    resolveCacheSeconds(artwork),
                    resolveCacheControl(artwork)
            );
            rawResourceCache.put(rawCacheKey, preview);
            return preview;
        } catch (IOException e) {
            throw new BusinessException(ResultCode.FILE_ERROR, "资源读取失败");
        }
    }

/**
 * 作用：清空作品资源。
 * 输入：artworkId（作品ID）。
 * 输出：统一结果对象。
 */
    @Override
    @Transactional
    public Result<String> clearArtworkResources(Long artworkId) {
        Artwork existingArtwork = artworkMapper.selectById(artworkId);
        if (existingArtwork == null) {
            return Result.error(ResultCode.PARAM_ERROR, "指定作品不存在");
        }

        Long currentUserId = requireCurrentUserId();
        if (currentUserId == null || (!currentUserId.equals(existingArtwork.getAuthorId()) && !isAdmin(currentUserId))) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "无权修改该作品资源");
        }

        List<ArtworkResource> resources = artworkResourceMapper.selectList(
                new LambdaQueryWrapper<ArtworkResource>()
                        .eq(ArtworkResource::getArtworkId, artworkId)
        );

        for (ArtworkResource resource : resources) {
            if (resource.getResourceUrl() == null || resource.getResourceUrl().isBlank()) {
                continue;
            }
            try {
                deleteResourceWithPoster(resource);
            } catch (IOException e) {
                throw new BusinessException(ResultCode.FILE_ERROR, "旧资源删除失败");
            }
        }

        artworkResourceMapper.delete(
                new LambdaQueryWrapper<ArtworkResource>()
                        .eq(ArtworkResource::getArtworkId, artworkId)
        );

        artworkMapper.update(
                new LambdaUpdateWrapper<Artwork>()
                        .eq(Artwork::getId, artworkId)
                        .set(Artwork::getCoverResourceId, null)
                        .set(Artwork::getType, (byte) 0)
        );
        evictArtworkResourceCaches();

        return Result.success("作品资源清空成功");
    }

/**
 * 作用：清理作品资源caches。
 * 输入：无。
 * 输出：无返回值。
 */
    private void evictArtworkResourceCaches() {
        previewResourceCache.clear();
        rawResourceCache.clear();
    }

/**
 * 作用：构建预览cachekey。
 * 输入：resource（资源对象）；artwork（作品对象）；mode（模式）。
 * 输出：String 类型结果。
 */
    private String buildPreviewCacheKey(ArtworkResource resource, Artwork artwork, String mode) {
        return String.join(":",
                "preview",
                String.valueOf(resource.getId()),
                mode == null ? "detail" : mode,
                resource.getFileHash() == null ? "" : resource.getFileHash(),
                String.valueOf(artwork.getUpdateTime())
        );
    }

/**
 * 作用：构建原始cachekey。
 * 输入：resource（资源对象）；artwork（作品对象）。
 * 输出：String 类型结果。
 */
    private String buildRawCacheKey(ArtworkResource resource, Artwork artwork) {
        return String.join(":",
                "raw",
                String.valueOf(resource.getId()),
                resource.getFileHash() == null ? "" : resource.getFileHash(),
                String.valueOf(artwork.getUpdateTime())
        );
    }

/**
 * 作用：解析并获取资源path。
 * 输入：resourceUrl。
 * 输出：Path 类型结果。
 */
    private Path resolveResourcePath(String resourceUrl) {
        return Paths.get(artworkResourceDir, resourceUrl);
    }

/**
 * 作用：构建videoposterfilename。
 * 输入：resourceUrl。
 * 输出：String 类型结果。
 */
    private String buildVideoPosterFileName(String resourceUrl) {
        return resourceUrl + ".poster.jpg";
    }

/**
 * 作用：解析并获取videoposterpath。
 * 输入：resource（资源对象）。
 * 输出：Path 类型结果。
 */
    private Path resolveVideoPosterPath(ArtworkResource resource) {
        if (resource == null || resource.getResourceUrl() == null || resource.getResourceUrl().isBlank()) {
            return null;
        }
        return resolveResourcePath(buildVideoPosterFileName(resource.getResourceUrl()));
    }

/**
 * 作用：删除资源withposter。
 * 输入：resource（资源对象）。
 * 输出：无返回值。
 */
    private void deleteResourceWithPoster(ArtworkResource resource) throws IOException {
        if (resource == null || resource.getResourceUrl() == null || resource.getResourceUrl().isBlank()) {
            return;
        }
        Files.deleteIfExists(resolveResourcePath(resource.getResourceUrl()));
        if (resource.getType() != null && resource.getType() == 1) {
            Path posterPath = resolveVideoPosterPath(resource);
            if (posterPath != null) {
                Files.deleteIfExists(posterPath);
            }
        }
    }

/**
 * 作用：解析并获取cacheseconds。
 * 输入：artwork（作品对象）。
 * 输出：long 类型结果。
 */
    private long resolveCacheSeconds(Artwork artwork) {
        if (artwork != null && artwork.getStatus() == ArtworkStatus.APPROVED && (artwork.getVisibility() == null || artwork.getVisibility() == 0)) {
            return PUBLIC_RESOURCE_CACHE_SECONDS;
        }
        return PRIVATE_RESOURCE_CACHE_SECONDS;
    }

/**
 * 作用：解析并获取cachecontrol。
 * 输入：artwork（作品对象）。
 * 输出：String 类型结果。
 */
    private String resolveCacheControl(Artwork artwork) {
        if (artwork != null && artwork.getStatus() == ArtworkStatus.APPROVED && (artwork.getVisibility() == null || artwork.getVisibility() == 0)) {
            return "public, max-age=" + PUBLIC_RESOURCE_CACHE_SECONDS;
        }
        return "private, max-age=" + PRIVATE_RESOURCE_CACHE_SECONDS;
    }

/**
 * 作用：校验作品资源类型。
 * 输入：artworkResource；file（上传文件）。
 * 输出：无返回值。
 */
    private void validateArtworkResourceType(ArtworkResource artworkResource, MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType == null || contentType.isBlank()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "无法识别上传文件类型");
        }

        byte actualType;
        if (contentType.startsWith("image/")) {
            actualType = 0;
        } else if (contentType.startsWith("video/")) {
            actualType = 1;
        } else {
            throw new BusinessException(ResultCode.PARAM_ERROR, "仅支持上传图片或视频文件");
        }

        if (artworkResource.getType() == null) {
            artworkResource.setType(actualType);
            return;
        }

        if (!artworkResource.getType().equals(actualType)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "资源类型与实际上传文件不一致");
        }
    }

/**
 * 作用：保存fileandcomputehash。
 * 输入：file（上传文件）；filePath。
 * 输出：String 类型结果。
 */
    private String saveFileAndComputeHash(MultipartFile file, Path filePath) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream rawInput = file.getInputStream();
                 DigestInputStream digestInputStream = new DigestInputStream(rawInput, digest)) {
                Files.copy(digestInputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
            }
            return bytesToHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new BusinessException(ResultCode.SERVER_ERROR, "文件摘要算法不可用");
        }
    }

/**
 * 作用：处理bytesToHex相关逻辑。
 * 输入：bytes。
 * 输出：String 类型结果。
 */
    private String bytesToHex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            builder.append(String.format("%02x", value));
        }
        return builder.toString();
    }

/**
 * 作用：转码video资源ifneeded。
 * 输入：artworkResource；filePath。
 * 输出：无返回值。
 */
    private void transcodeVideoResourceIfNeeded(ArtworkResource artworkResource, Path filePath) {
        if (artworkResource == null || artworkResource.getType() == null || artworkResource.getType() != 1 || filePath == null) {
            return;
        }

        Path tempPath = filePath.resolveSibling(filePath.getFileName() + ".compressed.mp4");
        try {
            long originalSize = Files.size(filePath);
            if (originalSize <= VIDEO_TRANSCODE_THRESHOLD_BYTES) {
                return;
            }
            ProcessBuilder processBuilder = new ProcessBuilder(
                    "ffmpeg",
                    "-y",
                    "-i", filePath.toString(),
                    "-vf", "scale='min(" + VIDEO_MAX_WIDTH + ",iw)':-2",
                    "-c:v", "libx264",
                    "-preset", VIDEO_PRESET,
                    "-crf", String.valueOf(VIDEO_CRF),
                    "-movflags", "+faststart",
                    "-c:a", "aac",
                    "-b:a", "128k",
                    tempPath.toString()
            );
            processBuilder.redirectErrorStream(true);
            Process process = processBuilder.start();
            try (InputStream inputStream = process.getInputStream()) {
                inputStream.transferTo(OutputStream.nullOutputStream());
            }
            boolean finished = process.waitFor(5, TimeUnit.MINUTES);
            if (!finished) {
                process.destroyForcibly();
                Files.deleteIfExists(tempPath);
                return;
            }
            if (process.exitValue() != 0 || !Files.exists(tempPath)) {
                Files.deleteIfExists(tempPath);
                return;
            }

            long compressedSize = Files.size(tempPath);
            if (compressedSize > 0 && compressedSize < originalSize) {
                Files.move(tempPath, filePath, StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.deleteIfExists(tempPath);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            try {
                Files.deleteIfExists(tempPath);
            } catch (IOException ignored) {
            }
        } catch (IOException e) {
            try {
                Files.deleteIfExists(tempPath);
            } catch (IOException ignored) {
            }
        }
    }

/**
 * 作用：确保videoposter。
 * 输入：artworkResource；videoPath。
 * 输出：无返回值。
 */
    private void ensureVideoPoster(ArtworkResource artworkResource, Path videoPath) {
        if (artworkResource == null || artworkResource.getType() == null || artworkResource.getType() != 1 || videoPath == null) {
            return;
        }
        Path posterPath = resolveVideoPosterPath(artworkResource);
        if (posterPath == null || Files.exists(posterPath)) {
            return;
        }
        try {
            Files.createDirectories(posterPath.getParent());
            ProcessBuilder processBuilder = new ProcessBuilder(
                    "ffmpeg",
                    "-y",
                    "-ss", "00:00:00.100",
                    "-i", videoPath.toString(),
                    "-frames:v", "1",
                    "-q:v", "4",
                    posterPath.toString()
            );
            processBuilder.redirectErrorStream(true);
            Process process = processBuilder.start();
            try (InputStream inputStream = process.getInputStream()) {
                inputStream.transferTo(OutputStream.nullOutputStream());
            }
            boolean finished = process.waitFor(20, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new BusinessException(ResultCode.FILE_ERROR, "视频封面生成超时");
            }
            if (process.exitValue() != 0 || !Files.exists(posterPath)) {
                throw new BusinessException(ResultCode.FILE_ERROR, "视频封面生成失败");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ResultCode.FILE_ERROR, "视频封面生成被中断");
        } catch (IOException e) {
            throw new BusinessException(ResultCode.FILE_ERROR, "视频封面生成失败");
        }
    }

/**
 * 作用：填充媒体dimensions。
 * 输入：artworkResource；filePath。
 * 输出：无返回值。
 */
    private void fillMediaDimensions(ArtworkResource artworkResource, Path filePath) {
        if (artworkResource == null || filePath == null) {
            return;
        }
        if (artworkResource.getType() != null && artworkResource.getType() == 0) {
            try {
                BufferedImage image = ImageIO.read(filePath.toFile());
                if (image != null) {
                    artworkResource.setMediaWidth(image.getWidth());
                    artworkResource.setMediaHeight(image.getHeight());
                }
            } catch (IOException ignored) {
            }
            return;
        }
        if (artworkResource.getType() != null && artworkResource.getType() == 1) {
            ensureVideoPoster(artworkResource, filePath);
            Path posterPath = resolveVideoPosterPath(artworkResource);
            if (posterPath == null || !Files.exists(posterPath)) {
                return;
            }
            try {
                BufferedImage image = ImageIO.read(posterPath.toFile());
                if (image != null) {
                    artworkResource.setMediaWidth(image.getWidth());
                    artworkResource.setMediaHeight(image.getHeight());
                }
            } catch (IOException ignored) {
            }
            return;
        }
        if (artworkResource.getType() != null && artworkResource.getType() == 1) {
            ensureVideoPoster(artworkResource, filePath);
            Path posterPath = resolveVideoPosterPath(artworkResource);
            if (posterPath == null || !Files.exists(posterPath)) {
                return;
            }
            try {
                BufferedImage image = ImageIO.read(posterPath.toFile());
                if (image != null) {
                    artworkResource.setMediaWidth(image.getWidth());
                    artworkResource.setMediaHeight(image.getHeight());
                }
            } catch (IOException ignored) {
            }
        }
    }

/**
 * 作用：刷新作品类型。
 * 输入：artworkId（作品ID）。
 * 输出：无返回值。
 */
    private void refreshArtworkType(Long artworkId) {
        List<ArtworkResource> resources = artworkResourceMapper.selectList(
                new LambdaQueryWrapper<ArtworkResource>()
                        .eq(ArtworkResource::getArtworkId, artworkId)
        );

        byte artworkType = 0;
        if (resources.stream().anyMatch(resource -> resource.getType() != null && resource.getType() == 1)) {
            artworkType = 2;
        } else if (resources.size() > 1) {
            artworkType = 1;
        }

        artworkMapper.update(
                new LambdaUpdateWrapper<Artwork>()
                        .eq(Artwork::getId, artworkId)
                        .set(Artwork::getType, artworkType)
        );
    }

/**
 * 作用：提交作品浏览record。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @Override
    @Transactional
    public Result<String> postArtworkBrowserRecord(Long id) {
        Artwork artwork = artworkMapper.selectById(id);
        if (artwork == null) {
            return Result.error(ResultCode.PARAM_ERROR, "指定ID作品不存在");
        }
        ensureApprovedForInteraction(artwork);

        LocalDateTime now = LocalDateTime.now();
        Long currentUserId = requireCurrentUserId();
        ArtworkView artworkView = artworkViewMapper.selectOne(
                new LambdaQueryWrapper<ArtworkView>()
                        .eq(ArtworkView::getArtworkId, id)
                        .eq(ArtworkView::getUserId, currentUserId)
        );
        boolean shouldBoostHeat = shouldBoostViewHeat(artworkView, now);
        if (artworkView == null) {
            artworkView = new ArtworkView();
            artworkView.setArtworkId(id);
            artworkView.setUserId(currentUserId);
            artworkView.setViewCount(1);
            artworkView.setViewTime(now);
            int changedLines = artworkViewMapper.insert(artworkView);
            if (changedLines <= 0) {
                return Result.error(ResultCode.SQL_ERROR, "浏览记录添加失败");
            }
        } else {
            // 更新查看数量
            artworkView.setViewCount(artworkView.getViewCount() + 1);
            artworkView.setViewTime(now);
            int changedLines = artworkViewMapper.updateById(artworkView);
            if (changedLines <= 0) {
                return Result.error(ResultCode.SQL_ERROR, "浏览记录更新失败");
            }
        }

        int changedLines = artworkMapper.update(
                new LambdaUpdateWrapper<Artwork>()
                        .eq(Artwork::getId, id)
                        .setSql("view_count = COALESCE(view_count, 0) + 1")
        );
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "浏览量更新失败");
        }

        if (shouldBoostHeat) {
            boostArtworkHeat(id, viewHeatWeight, true);
        }

        return Result.success("浏览记录更新成功");
    }

/**
 * 作用：新增作品点赞数量。
 * 输入：id（主键ID）。
 * 输出：无返回值。
 */
    @Override
    @Transactional
    public void addArtworkLikeCount(Long id) {
        Long userId = requireCurrentUserId();
        Artwork artwork = artworkMapper.selectById(id);
        if (artwork == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "指定作品不存在");
        }
        ensureApprovedForInteraction(artwork);
        // 查看是否已经点过赞了
        ArtworkLike artworkLike = artworkLikeMapper.selectOne(
                new LambdaQueryWrapper<ArtworkLike>()
                        .eq(ArtworkLike::getArtworkId, id)
                        .eq(ArtworkLike::getUserId, userId)
        );
        if (artworkLike != null) {
            throw new BusinessException(ResultCode.DUPLICATE_RECORD, "已经点过赞了");
        }
        // 将次点赞更新到作品点赞表中
        artworkLike = new ArtworkLike();
        artworkLike.setUserId(userId);
        artworkLike.setArtworkId(id);
        int changedLines = artworkLikeMapper.insert(artworkLike);
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "作品点赞失败");
        }
        // 更新作品点赞数量
        changedLines = artworkMapper.update(
                new LambdaUpdateWrapper<Artwork>()
                        .eq(Artwork::getId, id)
                        .setSql("like_count = like_count + 1")
        );
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "作品点赞失败");
        }

        changedLines = userMapper.update(
                new LambdaUpdateWrapper<User>()
                        .eq(User::getId, artwork.getAuthorId())
                        .setSql("like_received_count = like_received_count + 1")
        );
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "作者获赞数更新失败");
        }
        boostArtworkHeat(id, likeHeatWeight, true);
        // 将更新插入到通知表中
        Long receivedUserId = artworkMapper.selectById(id).getAuthorId();
        if (!userId.equals(receivedUserId)) {
            Notification notification = new Notification();
            notification.setReceiverId(receivedUserId);
            notification.setSenderId(userId);
            notification.setActionType((byte) 1);
            notification.setTitle("点赞");
            notification.setContent("点赞了你的作品");
            notification.setTargetType((byte) 1);
            notification.setTargetId(id);
            changedLines = notificationMapper.insert(notification);
            if (changedLines <= 0){
                throw new BusinessException(ResultCode.SQL_ERROR,"作品点赞通知插入失败");
            }
        }
    }

/**
 * 作用：处理reduceArtworkLikeCount相关逻辑。
 * 输入：id（主键ID）。
 * 输出：无返回值。
 */
    @Override
    @Transactional
    public void reduceArtworkLikeCount(Long id) {
        Long userId = requireCurrentUserId();
        Artwork artwork = artworkMapper.selectById(id);
        if (artwork == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "指定作品不存在");
        }
        ensureApprovedForInteraction(artwork);
        // 删除作品点赞表中的指定数据
        int changedLines = artworkLikeMapper.delete(
                new LambdaQueryWrapper<ArtworkLike>()
                        .eq(ArtworkLike::getArtworkId, id)
                        .eq(ArtworkLike::getUserId, userId)
        );
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "未曾对指定作品进行点赞");
        }
        // 更新作品点赞数量
        changedLines = artworkMapper.update(
                new LambdaUpdateWrapper<Artwork>()
                        .eq(Artwork::getId, id)
                        .setSql("like_count = like_count - 1")
        );
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "作品点赞失败");
        }

        changedLines = userMapper.update(
                new LambdaUpdateWrapper<User>()
                        .eq(User::getId, artwork.getAuthorId())
                        .setSql("like_received_count = like_received_count - 1")
        );
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "作者获赞数更新失败");
        }
        boostArtworkHeat(id, -likeHeatWeight, true);
    }

/**
 * 作用：处理weatherLikeArtwork相关逻辑。
 * 输入：id（主键ID）。
 * 输出：布尔判断结果。
 */
    @Override
    public Boolean weatherLikeArtwork(Long id) {
        Long userId = requireCurrentUserId();
        Long count = artworkLikeMapper.selectCount(
                new LambdaQueryWrapper<ArtworkLike>()
                        .eq(ArtworkLike::getArtworkId, id)
                        .eq(ArtworkLike::getUserId, userId)
        );
        return count > 0;
    }

/**
 * 作用：处理weatherLikeArtworks相关逻辑。
 * 输入：ids（ID集合）。
 * 输出：映射结果。
 */
    @Override
    public Map<Long, Boolean> weatherLikeArtworks(List<Long> ids) {
        Long userId = requireCurrentUserId();
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> artworkIds = ids.stream()
                .filter(id -> id != null && id > 0)
                .collect(Collectors.collectingAndThen(Collectors.toCollection(LinkedHashSet::new), ArrayList::new));
        if (artworkIds.isEmpty()) {
            return Collections.emptyMap();
        }

        List<ArtworkLike> likes = artworkLikeMapper.selectList(
                new LambdaQueryWrapper<ArtworkLike>()
                        .select(ArtworkLike::getArtworkId)
                        .eq(ArtworkLike::getUserId, userId)
                        .in(ArtworkLike::getArtworkId, artworkIds)
        );
        Set<Long> likedIds = likes.stream()
                .map(ArtworkLike::getArtworkId)
                .collect(Collectors.toSet());

        Map<Long, Boolean> result = new LinkedHashMap<>();
        for (Long artworkId : artworkIds) {
            result.put(artworkId, likedIds.contains(artworkId));
        }
        return result;
    }

/**
 * 作用：新增作品收藏数量。
 * 输入：id（主键ID）。
 * 输出：无返回值。
 */
    @Override
    @Transactional
    public void addArtworkFavoriteCount(Long id) {
        Long userId = requireCurrentUserId();
        Artwork artwork = artworkMapper.selectById(id);
        if (artwork == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "指定作品不存在");
        }
        ensureApprovedForInteraction(artwork);

        ArtworkFavorite artworkFavorite = new ArtworkFavorite();
        artworkFavorite.setUserId(userId);
        artworkFavorite.setArtworkId(id);

        int changedLines = artworkFavoriteMapper.insert(artworkFavorite);

        if (changedLines <= 0) {
            // 利用唯一索引解决重复收藏问题
            throw new BusinessException(ResultCode.SQL_ERROR, "作品收藏失败");
        }

        changedLines = artworkMapper.update(
                new LambdaUpdateWrapper<Artwork>()
                        .eq(Artwork::getId, id)
                        .setSql("favorite_count = favorite_count + 1")
        );
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "作品收藏失败");
        }

        changedLines = userMapper.update(
                new LambdaUpdateWrapper<User>()
                        .eq(User::getId, artwork.getAuthorId())
                        .setSql("favorite_count = favorite_count + 1")
        );
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "作者被收藏数更新失败");
        }
        boostArtworkHeat(id, favoriteHeatWeight, true);


        // 将更新插入到通知表中
        Long receivedUserId = artworkMapper.selectById(id).getAuthorId();
        if (!userId.equals(receivedUserId)) {
            Notification notification = new Notification();
            notification.setReceiverId(receivedUserId);
            notification.setSenderId(userId);
            notification.setActionType((byte) 2);
            notification.setTitle("收藏");
            notification.setContent("收藏了你的作品");
            notification.setTargetType((byte) 1);
            notification.setTargetId(id);
            changedLines = notificationMapper.insert(notification);
            if (changedLines <= 0){
                throw new BusinessException(ResultCode.SQL_ERROR,"作品收藏通知插入失败");
            }
        }
    }

/**
 * 作用：处理reduceArtworkFavoriteCount相关逻辑。
 * 输入：id（主键ID）。
 * 输出：无返回值。
 */
    @Override
    @Transactional
    public void reduceArtworkFavoriteCount(Long id) {
        Long userId = requireCurrentUserId();
        Artwork artwork = artworkMapper.selectById(id);
        if (artwork == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "指定作品不存在");
        }
        ensureApprovedForInteraction(artwork);

        // 从作品收藏表中删除记录
        int changedLines = artworkFavoriteMapper.delete(
                new LambdaQueryWrapper<ArtworkFavorite>()
                        .eq(ArtworkFavorite::getUserId, userId)
                        .eq(ArtworkFavorite::getArtworkId, id)
        );
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "未曾收藏过指定作品");
        }

        // 更新作品的收藏数
        changedLines = artworkMapper.update(
                new LambdaUpdateWrapper<Artwork>()
                        .eq(Artwork::getId, id)
                        .setSql("favorite_count = favorite_count - 1")
        );
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "取消收藏失败");
        }

        changedLines = userMapper.update(
                new LambdaUpdateWrapper<User>()
                        .eq(User::getId, artwork.getAuthorId())
                        .setSql("favorite_count = favorite_count - 1")
        );
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "作者被收藏数更新失败");
        }
        boostArtworkHeat(id, -favoriteHeatWeight, true);
    }

/**
 * 作用：处理weatherFavoeiteArtwork相关逻辑。
 * 输入：id（主键ID）。
 * 输出：布尔判断结果。
 */
    @Override
    public Boolean weatherFavoeiteArtwork(Long id) {
        Long currentUserId = requireCurrentUserId();
        Long count = artworkFavoriteMapper.selectCount(
                new LambdaQueryWrapper<ArtworkFavorite>()
                        .eq(ArtworkFavorite::getArtworkId, id)
                        .eq(ArtworkFavorite::getUserId, currentUserId)
        );
        return count > 0;
    }

/**
 * 作用：获取作品按条件标签ID。
 * 输入：id（主键ID）。
 * 输出：列表数据。
 */
    @Override
    public List<Artwork> getArtworksByTagId(Long id) {
        List<Long> ids = artworkTagMapper.selectList(
                new LambdaQueryWrapper<ArtworkTag>()
                        .eq(ArtworkTag::getTagId, id)
        ).stream().map(ArtworkTag::getArtworkId).collect(Collectors.toList());
        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .in(!ids.isEmpty(), Artwork::getId, ids)
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
        );
        if (artworks == null || artworks.isEmpty()) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "没有找到该标签下的任何作品");
        }
        return artworks;
    }

/**
 * 作用：处理setArtworkTag相关逻辑。
 * 输入：artworkid；tagId（标签ID）。
 * 输出：无返回值。
 */
    @Override
    public void setArtworkTag(Long artworkid,Long tagId) {
        ArtworkTag artworkTag = new ArtworkTag();
        artworkTag.setArtworkId(artworkid);
        artworkTag.setTagId(tagId);
        int changedLines = artworkTagMapper.insert(artworkTag);
        if (changedLines==0){
            throw new BusinessException(ResultCode.PARAM_ERROR,"作品tag添加失败");
        }
    }

/**
 * 作用：获取标签按条件作品ID。
 * 输入：id（主键ID）。
 * 输出：列表数据。
 */
    @Override
    public List<Tag> getTagsByArtworkId(Long id) {
        List<ArtworkTag> artworkTags = artworkTagMapper.selectList(
                new LambdaQueryWrapper<ArtworkTag>()
                        .eq(ArtworkTag::getArtworkId,id)
        );
        List<Long> ids = artworkTags.stream().map(ArtworkTag::getTagId).collect(Collectors.toList());
        if (ids.isEmpty()){
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"没有找到相关标签");
        }
        return tagMapper.selectByIds(ids);
    }

/**
 * 作用：获取作品按条件分类ID。
 * 输入：id（主键ID）。
 * 输出：列表数据。
 */
    @Override
    public List<Artwork> getArtworksByCategoriesId(Long id) {
        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getCategoryId, id)
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
        );
        if (artworks == null) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "没有找到该分类下的任何作品");
        }
        return artworks;
    }

/**
 * 作用：获取我的arwork。
 * 输入：filter（筛选条件）。
 * 输出：列表数据。
 */
    @Override
    public List<Artwork> getMyArwork(String filter) {
        Long currentUserId = requireCurrentUserId();
        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getAuthorId,currentUserId)
                        .orderByDesc(Artwork::getCreateTime)
        );
        fillReportRemovedFlags(artworks);
        artworks = filterMyArtworkList(artworks, filter);
        if (artworks.isEmpty()){
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"没有找到相关作品");
        }
        return artworks;
    }

/**
 * 作用：获取我的收藏arwork。
 * 输入：无。
 * 输出：列表数据。
 */
    @Override
    public List<Artwork> getMyFavoriteArwork() {
        Long currentUserId = requireCurrentUserId();
        List<Long> artworksIds = artworkFavoriteMapper.selectList(
                new LambdaQueryWrapper<ArtworkFavorite>()
                        .eq(ArtworkFavorite::getUserId,currentUserId)
        ).stream().map(ArtworkFavorite::getArtworkId).collect(Collectors.toList());
        if (artworksIds.isEmpty()){
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"没有找到相关作品");
        }
        List<Artwork> artworks = artworkMapper.selectByIds(artworksIds);

        if (artworks.isEmpty()){
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"没有找到相关作品");
        }
        return artworks;
    }

/**
 * 作用：获取我的likedarwork。
 * 输入：无。
 * 输出：列表数据。
 */
    @Override
    public List<Artwork> getMyLikedArwork() {
        Long currentUserId = requireCurrentUserId();
        List<Long> artworksIds = artworkLikeMapper.selectList(
                new LambdaQueryWrapper<ArtworkLike>()
                        .eq(ArtworkLike::getUserId,currentUserId)
        ).stream().map(ArtworkLike::getArtworkId).collect(Collectors.toList());
        if (artworksIds.isEmpty()){
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"没有找到相关作品");
        }
        List<Artwork> artworks = artworkMapper.selectByIds(artworksIds);

        if (artworks.isEmpty()){
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"没有找到相关作品");
        }
        return artworks;
    }

/**
 * 作用：处理canAccessArtwork相关逻辑。
 * 输入：artwork（作品对象）。
 * 输出：布尔判断结果。
 */
    private boolean canAccessArtwork(Artwork artwork) {
        if (artwork.getStatus() == ArtworkStatus.APPROVED) {
            return true;
        }
        Long currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId == null) {
            return false;
        }
        return currentUserId.equals(artwork.getAuthorId()) || isAdmin(currentUserId);
    }

/**
 * 作用：填充举报removedflags。
 * 输入：artworks（作品集合）。
 * 输出：无返回值。
 */
    private void fillReportRemovedFlags(List<Artwork> artworks) {
        if (artworks == null || artworks.isEmpty()) {
            return;
        }
        artworks.forEach(artwork -> artwork.setReportRemoved(Boolean.FALSE));

        List<Long> rejectedArtworkIds = artworks.stream()
                .filter(artwork -> artwork.getStatus() == ArtworkStatus.REJECTED)
                .map(Artwork::getId)
                .toList();
        if (rejectedArtworkIds.isEmpty()) {
            return;
        }

        List<AuditLog> auditLogs = auditLogMapper.selectList(
                new LambdaQueryWrapper<AuditLog>()
                        .in(AuditLog::getArtworkId, rejectedArtworkIds)
                        .orderByDesc(AuditLog::getAuditTime)
                        .orderByDesc(AuditLog::getId)
        );

        Map<Long, AuditLog> latestAuditLogMap = new HashMap<>();
        for (AuditLog auditLog : auditLogs) {
            latestAuditLogMap.putIfAbsent(auditLog.getArtworkId(), auditLog);
        }

        artworks.forEach(artwork -> {
            AuditLog latestAuditLog = latestAuditLogMap.get(artwork.getId());
            artwork.setReportRemoved(latestAuditLog != null && ReportServiceImpl.isReportAuditReason(latestAuditLog.getReason()));
        });
    }

/**
 * 作用：处理filterMyArtworkList相关逻辑。
 * 输入：artworks（作品集合）；filter（筛选条件）。
 * 输出：列表数据。
 */
    private List<Artwork> filterMyArtworkList(List<Artwork> artworks, String filter) {
        String normalizedFilter = filter == null ? "all" : filter.trim().toLowerCase();
        return switch (normalizedFilter) {
            case "", "all" -> artworks;
            case "pending" -> artworks.stream()
                    .filter(artwork -> artwork.getStatus() == ArtworkStatus.PENDING)
                    .toList();
            case "approved" -> artworks.stream()
                    .filter(artwork -> artwork.getStatus() == ArtworkStatus.APPROVED)
                    .toList();
            case "rejected" -> artworks.stream()
                    .filter(artwork -> artwork.getStatus() == ArtworkStatus.REJECTED)
                    .filter(artwork -> !Boolean.TRUE.equals(artwork.getReportRemoved()))
                    .toList();
            case "removed" -> artworks.stream()
                    .filter(artwork -> artwork.getStatus() == ArtworkStatus.REJECTED)
                    .filter(artwork -> Boolean.TRUE.equals(artwork.getReportRemoved()))
                    .toList();
            default -> artworks;
        };
    }

/**
 * 作用：处理isAdmin相关逻辑。
 * 输入：userId（用户ID）。
 * 输出：布尔判断结果。
 */
    private boolean isAdmin(Long userId) {
        return userId != null && securityUtils.hasRole("ADMIN");
    }

/**
 * 作用：应用watermark。
 * 输入：source；artwork（作品对象）；author；mode（模式）。
 * 输出：BufferedImage 类型结果。
 */
    private BufferedImage applyWatermark(BufferedImage source, Artwork artwork, User author, String mode) {
        BufferedImage result = new BufferedImage(
                source.getWidth(),
                source.getHeight(),
                source.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB
        );

        Graphics2D graphics = result.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.drawImage(source, 0, 0, null);

        String authorName = author == null || author.getUsername() == null || author.getUsername().isBlank()
                ? "未知作者"
                : author.getUsername();
        String watermarkText = watermarkPlatformName + "  @" + authorName + "  #" + artwork.getId();

        int width = source.getWidth();
        int height = source.getHeight();
        boolean thumbnailMode = "thumb".equalsIgnoreCase(mode);
        int fontSize = thumbnailMode
                ? Math.max(11, Math.min(width, height) / 18)
                : Math.max(18, Math.min(width, height) / 22);

        graphics.setFont(new Font("SansSerif", Font.BOLD, fontSize));
        graphics.rotate(Math.toRadians(-24), width / 2.0, height / 2.0);
        graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, thumbnailMode ? 0.08f : 0.07f));
        graphics.setColor(new Color(255, 255, 255, 235));
        if (thumbnailMode) {
            graphics.drawString(watermarkText, width / 5, height / 2);
        } else {
            graphics.drawString(watermarkText, width / 8, height / 4);
            graphics.drawString(watermarkText, width / 3, height / 2);
            graphics.drawString(watermarkText, width / 2, (height * 3) / 4);
        }

        graphics.rotate(Math.toRadians(24), width / 2.0, height / 2.0);

        graphics.dispose();
        return result;
    }

/**
 * 作用：解析并获取imageformat。
 * 输入：resourceUrl。
 * 输出：String 类型结果。
 */
    private String resolveImageFormat(String resourceUrl) {
        if (resourceUrl == null) {
            return "png";
        }
        String lowerCase = resourceUrl.toLowerCase();
        if (lowerCase.endsWith(".jpg") || lowerCase.endsWith(".jpeg")) {
            return "jpg";
        }
        return "png";
    }

/**
 * 作用：解析并获取content类型。
 * 输入：format。
 * 输出：String 类型结果。
 */
    private String resolveContentType(String format) {
        return "jpg".equals(format) ? MediaType.IMAGE_JPEG_VALUE : MediaType.IMAGE_PNG_VALUE;
    }

/**
 * 作用：检测content类型。
 * 输入：filePath；resourceUrl。
 * 输出：String 类型结果。
 */
    private String detectContentType(Path filePath, String resourceUrl) {
        try {
            String probed = Files.probeContentType(filePath);
            if (probed != null && !probed.isBlank()) {
                return probed;
            }
        } catch (IOException ignored) {
        }

        String lowerCase = resourceUrl == null ? "" : resourceUrl.toLowerCase();
        if (lowerCase.endsWith(".mp4")) {
            return "video/mp4";
        }
        if (lowerCase.endsWith(".jpg") || lowerCase.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG_VALUE;
        }
        if (lowerCase.endsWith(".png")) {
            return MediaType.IMAGE_PNG_VALUE;
        }
        return MediaType.APPLICATION_OCTET_STREAM_VALUE;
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

/**
 * 作用：保存审核记录。
 * 输入：artworkId（作品ID）；status（状态值）；reason（原因说明）。
 * 输出：无返回值。
 */
    private void saveAuditLog(Long artworkId, Byte status, String reason) {
        AuditLog auditLog = new AuditLog();
        auditLog.setArtworkId(artworkId);
        auditLog.setAdminId(requireCurrentUserId());
        auditLog.setStatus(status);
        auditLog.setReason(reason);
        auditLog.setAuditTime(LocalDateTime.now());
        int changedLines = auditLogMapper.insert(auditLog);
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "审核记录保存失败");
        }
    }

/**
 * 作用：重置作品标签。
 * 输入：artworkId（作品ID）；tagIds（标签ID集合）。
 * 输出：统一结果对象。
 */
    @Transactional
    public Result<String> resetArtworkTags(Long artworkId, List<Long> tagIds) {
        Artwork existingArtwork = artworkMapper.selectById(artworkId);
        if (existingArtwork == null) {
            return Result.error(ResultCode.PARAM_ERROR, "指定作品不存在");
        }

        Long currentUserId = requireCurrentUserId();
        if (currentUserId == null || (!currentUserId.equals(existingArtwork.getAuthorId()) && !isAdmin(currentUserId))) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "无权修改该作品标签");
        }

        artworkTagMapper.delete(
                new LambdaQueryWrapper<ArtworkTag>()
                        .eq(ArtworkTag::getArtworkId, artworkId)
        );

        if (tagIds != null) {
            for (Long tagId : tagIds.stream().distinct().toList()) {
                ArtworkTag artworkTag = new ArtworkTag();
                artworkTag.setArtworkId(artworkId);
                artworkTag.setTagId(tagId);
                int changedLines = artworkTagMapper.insert(artworkTag);
                if (changedLines <= 0) {
                    throw new BusinessException(ResultCode.SQL_ERROR, "作品标签更新失败");
                }
            }
        }

        return Result.success("作品标签更新成功");
    }

/**
 * 作用：保存审核通知。
 * 输入：artwork（作品对象）；approved；reason（原因说明）。
 * 输出：无返回值。
 */
    private void saveAuditNotification(Artwork artwork, boolean approved, String reason) {
        Notification notification = new Notification();
        notification.setReceiverId(artwork.getAuthorId());
        notification.setSenderId(requireCurrentUserId());
        notification.setActionType((byte) 5);
        notification.setTitle(approved ? "作品审核通过" : "作品审核驳回");
        notification.setContent(approved
                ? "你的作品《" + artwork.getTitle() + "》已审核通过"
                : "你的作品《" + artwork.getTitle() + "》未通过审核" + (reason == null || reason.isBlank() ? "" : "，原因：" + reason));
        notification.setTargetType((byte) 1);
        notification.setTargetId(artwork.getId());
        notification.setIsRead((byte) 0);
        int changedLines = notificationMapper.insert(notification);
        if (changedLines <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "审核通知发送失败");
        }
    }

/**
 * 作用：保存审核undo通知。
 * 输入：artwork（作品对象）。
 * 输出：无返回值。
 */
    private void saveAuditUndoNotification(Artwork artwork) {
        Notification notification = new Notification();
        notification.setReceiverId(artwork.getAuthorId());
        notification.setSenderId(requireCurrentUserId());
        notification.setActionType((byte) 5);
        notification.setTitle("作品审核已撤销");
        notification.setContent("你的作品《" + artwork.getTitle() + "》的审核结论已撤销，作品重新进入待审核状态");
        notification.setTargetType((byte) 1);
        notification.setTargetId(artwork.getId());
        notification.setIsRead((byte) 0);
        if (notificationMapper.insert(notification) <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "审核撤销通知发送失败");
        }
    }

/**
 * 作用：查询审核作品按条件状态。
 * 输入：status（状态值）。
 * 输出：列表数据。
 */
    private List<Artwork> queryAuditArtworksByStatus(ArtworkStatus status) {
        return artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, status)
                        .orderByDesc(Artwork::getUpdateTime)
                        .orderByDesc(Artwork::getCreateTime)
        );
    }

/**
 * 作用：解析审核作品状态。
 * 输入：status（状态值）。
 * 输出：ArtworkStatus 类型结果。
 */
    private ArtworkStatus parseAuditArtworkStatus(Byte status) {
        if (status == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "审核状态不能为空");
        }
        return switch (status) {
            case 1 -> ArtworkStatus.PENDING;
            case 2 -> ArtworkStatus.APPROVED;
            case 3 -> ArtworkStatus.REJECTED;
            default -> throw new BusinessException(ResultCode.PARAM_ERROR, "审核状态不合法");
        };
    }

/**
 * 作用：保存关注者publish通知。
 * 输入：artwork（作品对象）。
 * 输出：无返回值。
 */
    private void saveFollowerPublishNotifications(Artwork artwork) {
        List<UserFollow> followers = userFollowMapper.selectList(
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowedId, artwork.getAuthorId())
        );

        if (followers == null || followers.isEmpty()) {
            return;
        }

        for (UserFollow follower : followers) {
            Long receiverId = follower.getFollowerId();
            if (receiverId == null || receiverId.equals(artwork.getAuthorId())) {
                continue;
            }

            Notification notification = new Notification();
            notification.setReceiverId(receiverId);
            notification.setSenderId(artwork.getAuthorId());
            notification.setActionType((byte) 4);
            notification.setTitle("发布了新作品");
            notification.setContent("发布了新作品《" + artwork.getTitle() + "》");
            notification.setTargetType((byte) 1);
            notification.setTargetId(artwork.getId());
            notification.setIsRead((byte) 0);

            if (notificationMapper.insert(notification) <= 0) {
                throw new BusinessException(ResultCode.SQL_ERROR, "粉丝动态通知发送失败");
            }
        }
    }

/**
 * 作用：确保approvedforinteraction。
 * 输入：artwork（作品对象）。
 * 输出：无返回值。
 */
    private void ensureApprovedForInteraction(Artwork artwork) {
        if (artwork.getStatus() != ArtworkStatus.APPROVED) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "作品未审核通过，暂不支持该操作");
        }
    }

/**
 * 作用：获取评论热度weight。
 * 输入：无。
 * 输出：int 类型结果。
 */
    public int getCommentHeatWeight() {
        return commentHeatWeight;
    }

/**
 * 作用：获取评论点赞热度weight。
 * 输入：无。
 * 输出：int 类型结果。
 */
    public int getCommentLikeHeatWeight() {
        return commentLikeHeatWeight;
    }

/**
 * 作用：刷新all热门作品caches。
 * 输入：无。
 * 输出：无返回值。
 */
    public void refreshAllHotArtworkCaches() {
        for (String window : hotArtworkCacheService.getSupportedWindows()) {
            hotArtworkCacheService.cacheHotArtworkIds(window, calculateHotArtworkIds(window));
        }
    }

/**
 * 作用：处理boostArtworkHeat相关逻辑。
 * 输入：artworkId（作品ID）；delta；refreshLastActiveTime。
 * 输出：无返回值。
 */
    public void boostArtworkHeat(Long artworkId, int delta, boolean refreshLastActiveTime) {
        LambdaUpdateWrapper<Artwork> wrapper = new LambdaUpdateWrapper<Artwork>()
                .eq(Artwork::getId, artworkId)
                .setSql("hot_score = GREATEST(COALESCE(hot_score, 0) + (" + delta + "), 0)");

        if (refreshLastActiveTime) {
            wrapper.set(Artwork::getLastActiveTime, LocalDateTime.now());
        }

        if (artworkMapper.update(null, wrapper) <= 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "作品热度更新失败");
        }
        evictHotArtworkCaches();
    }

/**
 * 作用：处理shouldBoostViewHeat相关逻辑。
 * 输入：artworkView；now。
 * 输出：布尔判断结果。
 */
    private boolean shouldBoostViewHeat(ArtworkView artworkView, LocalDateTime now) {
        if (artworkView == null || artworkView.getViewTime() == null) {
            return true;
        }
        return artworkView.getViewTime().isBefore(now.minusMinutes(hotViewCooldownMinutes));
    }

/**
 * 作用：计算热门rankingscore。
 * 输入：artwork（作品对象）；windowStart。
 * 输出：double 类型结果。
 */
    private double calculateHotRankingScore(Artwork artwork, LocalDateTime windowStart) {
        double baseScore = windowStart == null
                ? (artwork.getHotScore() == null ? 0 : artwork.getHotScore())
                : calculateWindowHotScore(artwork, windowStart);
        return baseScore + calculateFreshBonus(artwork);
    }

/**
 * 作用：计算freshbonus。
 * 输入：artwork（作品对象）。
 * 输出：double 类型结果。
 */
    private double calculateFreshBonus(Artwork artwork) {
        if (artwork.getCreateTime() == null || hotRankingFreshDays <= 0 || hotRankingFreshBonusMax <= 0) {
            return 0;
        }
        long validHours = (long) hotRankingFreshDays * 24;
        long hoursSinceCreate = ChronoUnit.HOURS.between(artwork.getCreateTime(), LocalDateTime.now());
        if (hoursSinceCreate <= 0) {
            return hotRankingFreshBonusMax;
        }
        if (hoursSinceCreate >= validHours) {
            return 0;
        }
        double ratio = 1 - (hoursSinceCreate / (double) validHours);
        return hotRankingFreshBonusMax * ratio;
    }

/**
 * 作用：计算recommendationscore。
 * 输入：artwork（作品对象）；profile。
 * 输出：double 类型结果。
 */
    private double calculateRecommendationScore(Artwork artwork, RecommendationProfile profile) {
        double score = 0;
        if (profile.followedAuthorIds.contains(artwork.getAuthorId())) {
            score += recommendFollowedAuthorWeight;
        }
        score += profile.authorWeights.getOrDefault(artwork.getAuthorId(), 0.0) * recommendSameAuthorWeight;
        if (artwork.getCategoryId() != null) {
            score += profile.categoryWeights.getOrDefault(artwork.getCategoryId(), 0.0) * recommendSameCategoryWeight;
        }

        Set<Long> tagIds = getArtworkTagIds(artwork.getId());
        for (Long tagId : tagIds) {
            score += profile.tagWeights.getOrDefault(tagId, 0.0) * recommendSameTagWeight;
        }

        score += (artwork.getHotScore() == null ? 0 : artwork.getHotScore()) * recommendHotScoreFactor;
        score += calculateRecommendFreshBonus(artwork);
        return score;
    }

/**
 * 作用：构建scored作品。
 * 输入：artwork（作品对象）；profile。
 * 输出：ScoredArtwork 类型结果。
 */
    private ScoredArtwork buildScoredArtwork(Artwork artwork, RecommendationProfile profile) {
        List<String> reasons = new ArrayList<>();
        double score = 0;

        if (profile.followedAuthorIds.contains(artwork.getAuthorId())) {
            score += recommendFollowedAuthorWeight;
            reasons.add("来自你关注的创作者");
        }

        double sameAuthorScore = profile.authorWeights.getOrDefault(artwork.getAuthorId(), 0.0) * recommendSameAuthorWeight;
        if (sameAuthorScore > 0) {
            score += sameAuthorScore;
            reasons.add("作者风格和你最近互动作品相近");
        }

        if (artwork.getCategoryId() != null) {
            double categoryScore = profile.categoryWeights.getOrDefault(artwork.getCategoryId(), 0.0) * recommendSameCategoryWeight;
            if (categoryScore > 0) {
                score += categoryScore;
                reasons.add("匹配你偏好的分类");
            }
        }

        Set<Long> tagIds = getArtworkTagIds(artwork.getId());
        long matchedTagCount = tagIds.stream().filter(profile.tagWeights::containsKey).count();
        if (matchedTagCount > 0) {
            double tagScore = tagIds.stream()
                    .mapToDouble(tagId -> profile.tagWeights.getOrDefault(tagId, 0.0) * recommendSameTagWeight)
                    .sum();
            score += tagScore;
            reasons.add(matchedTagCount > 1 ? "命中多个你常看的标签" : "命中你常看的标签");
        }

        double hotScore = (artwork.getHotScore() == null ? 0 : artwork.getHotScore()) * recommendHotScoreFactor;
        if (hotScore > 0) {
            score += hotScore;
        }

        double freshBonus = calculateRecommendFreshBonus(artwork);
        if (freshBonus > 0) {
            score += freshBonus;
            reasons.add("近期新作");
        }

        if (reasons.isEmpty() && hotScore > 0) {
            reasons.add("当前热度较高");
        }

        artwork.setRecommendReason(String.join(" · ", reasons.stream().limit(2).toList()));
        return new ScoredArtwork(artwork, score);
    }

/**
 * 作用：计算推荐freshbonus。
 * 输入：artwork（作品对象）。
 * 输出：double 类型结果。
 */
    private double calculateRecommendFreshBonus(Artwork artwork) {
        if (artwork.getCreateTime() == null || hotRankingFreshDays <= 0 || recommendFreshBonusMax <= 0) {
            return 0;
        }
        long validHours = (long) hotRankingFreshDays * 24;
        long hoursSinceCreate = ChronoUnit.HOURS.between(artwork.getCreateTime(), LocalDateTime.now());
        if (hoursSinceCreate <= 0) {
            return recommendFreshBonusMax;
        }
        if (hoursSinceCreate >= validHours) {
            return 0;
        }
        double ratio = 1 - (hoursSinceCreate / (double) validHours);
        return recommendFreshBonusMax * ratio;
    }

/**
 * 作用：应用authordiversity。
 * 输入：artworks（作品集合）。
 * 输出：列表数据。
 */
    private List<Artwork> applyAuthorDiversity(List<Artwork> artworks) {
        if (artworks.isEmpty() || hotRankingAuthorMaxCount <= 0) {
            return artworks;
        }

        Map<Long, Integer> authorCounts = new HashMap<>();
        List<Artwork> prioritized = new ArrayList<>();
        List<Artwork> overflow = new ArrayList<>();

        for (Artwork artwork : artworks) {
            Long authorId = artwork.getAuthorId();
            int count = authorCounts.getOrDefault(authorId, 0);
            if (count < hotRankingAuthorMaxCount) {
                prioritized.add(artwork);
                authorCounts.put(authorId, count + 1);
            } else {
                overflow.add(artwork);
            }
        }

        prioritized.addAll(overflow);
        return prioritized;
    }

/**
 * 作用：计算热门作品ID集合。
 * 输入：window（时间窗口）。
 * 输出：列表数据。
 */
    private List<Long> calculateHotArtworkIds(String window) {
        LocalDateTime windowStart = resolveHotWindowStart(window);
        return artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
        ).stream()
                .filter(artwork -> matchesWindow(artwork, windowStart))
                .sorted(
                        Comparator.<Artwork>comparingDouble(artwork -> calculateHotRankingScore(artwork, windowStart)).reversed()
                                .thenComparing(Artwork::getLastActiveTime, Comparator.nullsLast(Comparator.reverseOrder()))
                                .thenComparing(Artwork::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder()))
                )
                .map(Artwork::getId)
                .toList();
    }

/**
 * 作用：加载作品按条件ID集合inorder。
 * 输入：artworkIds。
 * 输出：列表数据。
 */
    private List<Artwork> loadArtworksByIdsInOrder(List<Long> artworkIds) {
        if (artworkIds == null || artworkIds.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Artwork> artworkMap = artworkMapper.selectByIds(artworkIds)
                .stream()
                .collect(Collectors.toMap(Artwork::getId, artwork -> artwork));
        List<Artwork> artworks = artworkIds.stream()
                .map(artworkMap::get)
                .filter(artwork -> artwork != null)
                .collect(Collectors.toList());
        fillReportRemovedFlags(artworks);
        fillCoverAspectRatios(artworks);
        return artworks;
    }

/**
 * 作用：清理热门作品caches。
 * 输入：无。
 * 输出：无返回值。
 */
    private void evictHotArtworkCaches() {
        hotArtworkCacheService.evictAllHotArtworkCaches();
    }

/**
 * 作用：清理最新作品cache。
 * 输入：无。
 * 输出：无返回值。
 */
    private void evictLatestArtworkCache() {
        hotArtworkCacheService.evictLatestArtworkCache();
    }

/**
 * 作用：查询最新作品。
 * 输入：无。
 * 输出：列表数据。
 */
    private List<Artwork> queryLatestArtworks() {
        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                        .orderByDesc(Artwork::getCreateTime)
        );
        fillCoverAspectRatios(artworks);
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
        List<Long> coverIds = artworks.stream()
                .map(Artwork::getCoverResourceId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (coverIds.isEmpty()) {
            return;
        }
        Map<Long, ArtworkResource> resourceMap = artworkResourceMapper.selectByIds(coverIds)
                .stream()
                .collect(Collectors.toMap(ArtworkResource::getId, resource -> resource));
        artworks.forEach(artwork -> {
            ArtworkResource resource = resourceMap.get(artwork.getCoverResourceId());
            if (resource == null) {
                return;
            }
            Integer width = resource.getMediaWidth();
            Integer height = resource.getMediaHeight();
            if (width != null && height != null && width > 0 && height > 0) {
                artwork.setCoverAspectRatio(width.doubleValue() / height.doubleValue());
            }
        });
    }

/**
 * 作用：计算当前热门score。
 * 输入：artworkId（作品ID）。
 * 输出：int 类型结果。
 */
    public int calculateCurrentHotScore(Long artworkId) {
        Artwork artwork = artworkMapper.selectById(artworkId);
        if (artwork == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "指定作品不存在");
        }
        return calculateCurrentHotScore(artwork);
    }

/**
 * 作用：计算当前热门score。
 * 输入：artwork（作品对象）。
 * 输出：int 类型结果。
 */
    public int calculateCurrentHotScore(Artwork artwork) {
        int viewCount = artwork.getViewCount() == null ? 0 : artwork.getViewCount();
        int likeCount = artwork.getLikeCount() == null ? 0 : artwork.getLikeCount();
        int favoriteCount = artwork.getFavoriteCount() == null ? 0 : artwork.getFavoriteCount();
        int commentCount = Math.toIntExact(commentMapper.selectCount(
                new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getArtworkId, artwork.getId())
        ));
        int commentLikeCount = commentMapper.selectList(
                new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getArtworkId, artwork.getId())
                        .select(Comment::getLikeCount)
        ).stream().mapToInt(comment -> comment.getLikeCount() == null ? 0 : comment.getLikeCount()).sum();

        return (artwork.getStatus() == ArtworkStatus.APPROVED ? approveHeatWeight : 0)
                + viewCount * viewHeatWeight
                + likeCount * likeHeatWeight
                + favoriteCount * favoriteHeatWeight
                + commentCount * commentHeatWeight
                + commentLikeCount * commentLikeHeatWeight;
    }

/**
 * 作用：计算window热门score。
 * 输入：artwork（作品对象）；windowStart。
 * 输出：int 类型结果。
 */
    private int calculateWindowHotScore(Artwork artwork, LocalDateTime windowStart) {
        Long artworkId = artwork.getId();
        int viewCount = Math.toIntExact(artworkViewMapper.selectCount(
                new LambdaQueryWrapper<ArtworkView>()
                        .eq(ArtworkView::getArtworkId, artworkId)
                        .ge(ArtworkView::getViewTime, windowStart)
        ));
        int likeCount = Math.toIntExact(artworkLikeMapper.selectCount(
                new LambdaQueryWrapper<ArtworkLike>()
                        .eq(ArtworkLike::getArtworkId, artworkId)
                        .ge(ArtworkLike::getCreateTime, windowStart)
        ));
        int favoriteCount = Math.toIntExact(artworkFavoriteMapper.selectCount(
                new LambdaQueryWrapper<ArtworkFavorite>()
                        .eq(ArtworkFavorite::getArtworkId, artworkId)
                        .ge(ArtworkFavorite::getCreateTime, windowStart)
        ));

        List<Comment> comments = commentMapper.selectList(
                new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getArtworkId, artworkId)
                        .ge(Comment::getCreateTime, windowStart)
        );
        int commentCount = comments.size();
        List<Long> commentIds = comments.stream().map(Comment::getId).toList();
        int commentLikeCount = commentIds.isEmpty() ? 0 : Math.toIntExact(commentLikeMapper.selectCount(
                new LambdaQueryWrapper<CommentLike>()
                        .in(CommentLike::getCommentId, commentIds)
                        .ge(CommentLike::getCreateTime, windowStart)
        ));

        int approveBonus = Math.toIntExact(auditLogMapper.selectCount(
                new LambdaQueryWrapper<AuditLog>()
                        .eq(AuditLog::getArtworkId, artworkId)
                        .eq(AuditLog::getStatus, (byte) 1)
                        .ge(AuditLog::getAuditTime, windowStart)
        )) > 0 ? approveHeatWeight : 0;

        return approveBonus
                + viewCount * viewHeatWeight
                + likeCount * likeHeatWeight
                + favoriteCount * favoriteHeatWeight
                + commentCount * commentHeatWeight
                + commentLikeCount * commentLikeHeatWeight;
    }

/**
 * 作用：填充重复摘要。
 * 输入：artwork（作品对象）。
 * 输出：无返回值。
 */
    private void fillDuplicateSummary(Artwork artwork) {
        List<ArtworkDuplicateCandidateDto> duplicateCandidates = findDuplicateCandidatesByArtwork(artwork.getId());
        artwork.setDuplicateCandidateCount(duplicateCandidates.size());
        artwork.setDuplicateCandidateSummary(buildDuplicateCandidateSummary(duplicateCandidates));
        artwork.setDuplicateCandidates(duplicateCandidates);
    }

/**
 * 作用：查找重复candidates按条件作品。
 * 输入：artworkId（作品ID）。
 * 输出：列表数据。
 */
    private List<ArtworkDuplicateCandidateDto> findDuplicateCandidatesByArtwork(Long artworkId) {
        List<String> fileHashes = artworkResourceMapper.selectList(
                new LambdaQueryWrapper<ArtworkResource>()
                        .eq(ArtworkResource::getArtworkId, artworkId)
                        .isNotNull(ArtworkResource::getFileHash)
                        .select(ArtworkResource::getFileHash)
        ).stream()
                .map(ArtworkResource::getFileHash)
                .filter(hash -> hash != null && !hash.isBlank())
                .distinct()
                .toList();
        if (fileHashes.isEmpty()) {
            return Collections.emptyList();
        }
        return findDuplicateCandidates(artworkId, fileHashes);
    }

/**
 * 作用：查找重复candidates。
 * 输入：artworkId（作品ID）；fileHash。
 * 输出：列表数据。
 */
    private List<ArtworkDuplicateCandidateDto> findDuplicateCandidates(Long artworkId, String fileHash) {
        if (fileHash == null || fileHash.isBlank()) {
            return Collections.emptyList();
        }
        return findDuplicateCandidates(artworkId, List.of(fileHash));
    }

/**
 * 作用：查找重复candidates。
 * 输入：artworkId（作品ID）；fileHashes。
 * 输出：列表数据。
 */
    private List<ArtworkDuplicateCandidateDto> findDuplicateCandidates(Long artworkId, List<String> fileHashes) {
        if (fileHashes == null || fileHashes.isEmpty()) {
            return Collections.emptyList();
        }

        Set<String> normalizedHashes = new HashSet<>(fileHashes);
        List<ArtworkResource> duplicateResources = artworkResourceMapper.selectList(
                new LambdaQueryWrapper<ArtworkResource>()
                        .in(ArtworkResource::getFileHash, normalizedHashes)
                        .ne(ArtworkResource::getArtworkId, artworkId)
                        .select(ArtworkResource::getArtworkId, ArtworkResource::getFileHash)
        );

        List<Long> duplicateArtworkIds = duplicateResources.stream()
                .map(ArtworkResource::getArtworkId)
                .filter(id -> id != null)
                .distinct()
                .toList();

        if (duplicateArtworkIds.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, Integer> matchedHashCountMap = duplicateResources.stream()
                .filter(resource -> resource.getArtworkId() != null)
                .collect(Collectors.toMap(
                        ArtworkResource::getArtworkId,
                        resource -> 1,
                        Integer::sum
                ));

        Map<Long, User> authorMap = new HashMap<>();
        return artworkMapper.selectByIds(duplicateArtworkIds).stream()
                .filter(item -> item != null)
                .sorted(Comparator.comparing(Artwork::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(3)
                .map(item -> {
                    ArtworkDuplicateCandidateDto dto = new ArtworkDuplicateCandidateDto();
                    dto.setArtworkId(item.getId());
                    dto.setArtworkTitle(item.getTitle());
                    dto.setAuthorId(item.getAuthorId());
                    dto.setCoverResourceId(item.getCoverResourceId());
                    dto.setArtworkType(item.getType());
                    dto.setMatchedHashCount(matchedHashCountMap.getOrDefault(item.getId(), 0));
                    User author = authorMap.computeIfAbsent(item.getAuthorId(), userMapper::selectById);
                    dto.setAuthorName(author == null ? null : author.getUsername());
                    return dto;
                })
                .toList();
    }

/**
 * 作用：构建重复候选摘要。
 * 输入：candidates。
 * 输出：String 类型结果。
 */
    private String buildDuplicateCandidateSummary(List<ArtworkDuplicateCandidateDto> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }
        String joinedTitles = candidates.stream()
                .map(item -> {
                    String title = item.getArtworkTitle();
                    return (title == null || title.isBlank()) ? "未命名作品" : "《" + title + "》";
                })
                .collect(Collectors.joining("、"));
        return "检测到与 " + joinedTitles + " 存在相同资源哈希";
    }

/**
 * 作用：处理matchesWindow相关逻辑。
 * 输入：artwork（作品对象）；windowStart。
 * 输出：布尔判断结果。
 */
    private boolean matchesWindow(Artwork artwork, LocalDateTime windowStart) {
        if (windowStart == null) {
            return true;
        }
        LocalDateTime lastActiveTime = artwork.getLastActiveTime();
        LocalDateTime createTime = artwork.getCreateTime();
        return (lastActiveTime != null && !lastActiveTime.isBefore(windowStart))
                || (createTime != null && !createTime.isBefore(windowStart));
    }

/**
 * 作用：解析并获取热门windowstart。
 * 输入：window（时间窗口）。
 * 输出：LocalDateTime 类型结果。
 */
    private LocalDateTime resolveHotWindowStart(String window) {
        String normalizedWindow = window == null || window.isBlank() ? hotRankingDefaultWindow : window.trim().toLowerCase();
        return switch (normalizedWindow) {
            case "24h", "1d", "day" -> LocalDateTime.now().minusHours(24);
            case "7d", "7day", "week" -> LocalDateTime.now().minusDays(7);
            case "30d", "30day", "month" -> LocalDateTime.now().minusDays(30);
            case "all" -> null;
            default -> throw new BusinessException(ResultCode.PARAM_ERROR, "热门榜时间窗口不合法");
        };
    }

/**
 * 作用：构建recommendationprofile。
 * 输入：userId（用户ID）。
 * 输出：RecommendationProfile 类型结果。
 */
    private RecommendationProfile buildRecommendationProfile(Long userId) {
        RecommendationProfile profile = new RecommendationProfile();

        List<ArtworkLike> likes = artworkLikeMapper.selectList(
                new LambdaQueryWrapper<ArtworkLike>().eq(ArtworkLike::getUserId, userId)
        );
        List<ArtworkFavorite> favorites = artworkFavoriteMapper.selectList(
                new LambdaQueryWrapper<ArtworkFavorite>().eq(ArtworkFavorite::getUserId, userId)
        );
        List<ArtworkView> views = artworkViewMapper.selectList(
                new LambdaQueryWrapper<ArtworkView>()
                        .eq(ArtworkView::getUserId, userId)
                        .orderByDesc(ArtworkView::getViewTime)
                        .last("limit " + recommendMaxViewHistory)
        );
        List<UserFollow> follows = userFollowMapper.selectList(
                new LambdaQueryWrapper<UserFollow>().eq(UserFollow::getFollowerId, userId)
        );

        for (UserFollow follow : follows) {
            if (follow.getFollowedId() != null) {
                profile.followedAuthorIds.add(follow.getFollowedId());
                profile.preferenceStrength += recommendFollowedAuthorWeight;
            }
        }

        applyArtworkPreferences(profile, likes.stream().map(ArtworkLike::getArtworkId).toList(), recommendLikedArtworkWeight);
        applyArtworkPreferences(profile, favorites.stream().map(ArtworkFavorite::getArtworkId).toList(), recommendFavoriteArtworkWeight);
        applyArtworkPreferences(profile, views.stream().map(ArtworkView::getArtworkId).distinct().toList(), recommendViewedArtworkWeight);
        return profile;
    }

/**
 * 作用：应用作品preferences。
 * 输入：profile；artworkIds；weight。
 * 输出：无返回值。
 */
    private void applyArtworkPreferences(RecommendationProfile profile, List<Long> artworkIds, double weight) {
        if (artworkIds == null || artworkIds.isEmpty() || weight <= 0) {
            return;
        }
        List<Artwork> artworks = artworkMapper.selectByIds(artworkIds);
        Map<Long, Set<Long>> artworkTagMap = getArtworkTagIdsMap(artworkIds);
        for (Artwork artwork : artworks) {
            if (artwork == null || artwork.getId() == null) {
                continue;
            }
            profile.excludedArtworkIds.add(artwork.getId());
            profile.preferenceStrength += weight;

            if (artwork.getAuthorId() != null) {
                profile.authorWeights.merge(artwork.getAuthorId(), weight, Double::sum);
            }
            if (artwork.getCategoryId() != null) {
                profile.categoryWeights.merge(artwork.getCategoryId(), weight, Double::sum);
            }
            for (Long tagId : artworkTagMap.getOrDefault(artwork.getId(), Set.of())) {
                profile.tagWeights.merge(tagId, weight, Double::sum);
            }
        }
    }

/**
 * 作用：获取作品标签ID集合。
 * 输入：artworkId（作品ID）。
 * 输出：Set<Long> 类型结果。
 */
    private Set<Long> getArtworkTagIds(Long artworkId) {
        return artworkTagMapper.selectList(
                new LambdaQueryWrapper<ArtworkTag>().eq(ArtworkTag::getArtworkId, artworkId)
        ).stream().map(ArtworkTag::getTagId).collect(Collectors.toSet());
    }

/**
 * 作用：获取作品标签ID集合map。
 * 输入：artworkIds。
 * 输出：映射结果。
 */
    private Map<Long, Set<Long>> getArtworkTagIdsMap(List<Long> artworkIds) {
        if (artworkIds == null || artworkIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, Set<Long>> result = new HashMap<>();
        for (ArtworkTag artworkTag : artworkTagMapper.selectList(
                new LambdaQueryWrapper<ArtworkTag>().in(ArtworkTag::getArtworkId, artworkIds)
        )) {
            result.computeIfAbsent(artworkTag.getArtworkId(), key -> new HashSet<>()).add(artworkTag.getTagId());
        }
        return result;
    }

/**
 * 作用：获取作品分页。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    public PageResult<Artwork> getArtworksPage(long page, long pageSize) {
        List<Long> cachedArtworkIds = hotArtworkCacheService.getLatestArtworkIds();
        if (cachedArtworkIds != null) {
            return buildArtworkPageFromIds(cachedArtworkIds, page, pageSize);
        }
        long total = artworkMapper.selectCount(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
        );
        List<Artwork> artworks = total == 0
                ? Collections.emptyList()
                : artworkMapper.selectList(
                pagedWrapper(
                        new LambdaQueryWrapper<Artwork>()
                                .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                                .orderByDesc(Artwork::getCreateTime),
                        page,
                        pageSize
                )
        );
        return buildArtworkPage(artworks, page, pageSize, total);
    }

/**
 * 作用：搜索作品分页。
 * 输入：keyword（关键词）；page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    public PageResult<Artwork> searchArtworksPage(String keyword, long page, long pageSize) {
        long total = artworkMapper.selectCount(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                        .like(Artwork::getTitle, keyword)
        );
        List<Artwork> artworks = total == 0
                ? Collections.emptyList()
                : artworkMapper.selectList(
                pagedWrapper(
                        new LambdaQueryWrapper<Artwork>()
                                .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                                .like(Artwork::getTitle, keyword)
                                .orderByDesc(Artwork::getCreateTime),
                        page,
                        pageSize
                )
        );
        return buildArtworkPage(artworks, page, pageSize, total);
    }

/**
 * 作用：获取关注作品分页。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    public PageResult<Artwork> getFollowingArtworksPage(long page, long pageSize) {
        Long currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId == null) {
            return buildArtworkPage(Collections.emptyList(), page, pageSize, 0);
        }
        List<Long> followedIds = userFollowMapper.selectList(
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowerId, currentUserId)
        ).stream().map(UserFollow::getFollowedId).distinct().toList();
        if (followedIds.isEmpty()) {
            return buildArtworkPage(Collections.emptyList(), page, pageSize, 0);
        }
        long total = artworkMapper.selectCount(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                        .in(Artwork::getAuthorId, followedIds)
        );
        List<Artwork> artworks = total == 0
                ? Collections.emptyList()
                : artworkMapper.selectList(
                pagedWrapper(
                        new LambdaQueryWrapper<Artwork>()
                                .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                                .in(Artwork::getAuthorId, followedIds)
                                .orderByDesc(Artwork::getCreateTime),
                        page,
                        pageSize
                )
        );
        return buildArtworkPage(artworks, page, pageSize, total);
    }

/**
 * 作用：获取热门作品分页。
 * 输入：window（时间窗口）；page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    public PageResult<Artwork> getHotArtworksPage(String window, long page, long pageSize) {
        List<Long> cachedArtworkIds = hotArtworkCacheService.getHotArtworkIds(window);
        if (cachedArtworkIds == null) {
            cachedArtworkIds = calculateHotArtworkIds(window);
            hotArtworkCacheService.cacheHotArtworkIds(window, cachedArtworkIds);
        }
        return buildArtworkPageFromIds(cachedArtworkIds, page, pageSize);
    }

/**
 * 作用：获取推荐作品分页。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    public PageResult<Artwork> getRecommendedArtworksPage(long page, long pageSize) {
        Result<List<Artwork>> result = getRecommendedArtworks();
        List<Artwork> artworks = result.getData() == null ? Collections.emptyList() : result.getData();
        return buildArtworkPageFromIds(artworks.stream().map(Artwork::getId).toList(), page, pageSize, artworks.size());
    }

/**
 * 作用：搜索作品按条件分类分页。
 * 输入：keyword（关键词）；page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    public PageResult<Artwork> searchArtworksByCategoryPage(String keyword, long page, long pageSize) {
        List<Long> categoryIds = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>()
                        .like(Category::getName, keyword)
        ).stream().map(Category::getId).toList();
        if (categoryIds.isEmpty()) {
            return buildArtworkPage(Collections.emptyList(), page, pageSize, 0);
        }
        long total = artworkMapper.selectCount(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                        .in(Artwork::getCategoryId, categoryIds)
        );
        List<Artwork> artworks = total == 0
                ? Collections.emptyList()
                : artworkMapper.selectList(
                pagedWrapper(
                        new LambdaQueryWrapper<Artwork>()
                                .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                                .in(Artwork::getCategoryId, categoryIds)
                                .orderByDesc(Artwork::getCreateTime),
                        page,
                        pageSize
                )
        );
        return buildArtworkPage(artworks, page, pageSize, total);
    }

/**
 * 作用：搜索作品按条件标签分页。
 * 输入：keyword（关键词）；page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    public PageResult<Artwork> searchArtworksByTagPage(String keyword, long page, long pageSize) {
        List<Long> tagIds = tagMapper.selectList(
                new LambdaQueryWrapper<Tag>()
                        .like(Tag::getName, keyword)
        ).stream().map(Tag::getId).toList();
        if (tagIds.isEmpty()) {
            return buildArtworkPage(Collections.emptyList(), page, pageSize, 0);
        }
        List<Long> artworkIds = artworkTagMapper.selectList(
                new LambdaQueryWrapper<ArtworkTag>()
                        .in(ArtworkTag::getTagId, tagIds)
        ).stream().map(ArtworkTag::getArtworkId).distinct().toList();
        return buildArtworkPageFromIds(
                artworkMapper.selectList(
                        new LambdaQueryWrapper<Artwork>()
                                .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                                .in(!artworkIds.isEmpty(), Artwork::getId, artworkIds)
                                .orderByDesc(Artwork::getCreateTime)
                                .select(Artwork::getId)
                ).stream().map(Artwork::getId).toList(),
                page,
                pageSize
        );
    }

/**
 * 作用：获取待处理作品分页。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    public PageResult<Artwork> getPendingArtworksPage(long page, long pageSize) {
        return getAuditArtworksPage((byte) 1, page, pageSize);
    }

/**
 * 作用：获取审核作品分页。
 * 输入：status（状态值）；page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    public PageResult<Artwork> getAuditArtworksPage(Byte status, long page, long pageSize) {
        ArtworkStatus artworkStatus = parseAuditArtworkStatus(status);
        long total = artworkMapper.selectCount(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, artworkStatus)
        );
        List<Artwork> artworks = total == 0
                ? Collections.emptyList()
                : artworkMapper.selectList(
                pagedWrapper(
                        new LambdaQueryWrapper<Artwork>()
                                .eq(Artwork::getStatus, artworkStatus)
                                .orderByDesc(Artwork::getUpdateTime)
                                .orderByDesc(Artwork::getCreateTime),
                        page,
                        pageSize
                )
        );
        if (artworkStatus == ArtworkStatus.PENDING) {
            artworks.forEach(this::fillDuplicateSummary);
        }
        return buildArtworkPage(artworks, page, pageSize, total);
    }

/**
 * 作用：获取作品按条件标签ID分页。
 * 输入：id（主键ID）；page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    public PageResult<Artwork> getArtworksByTagIdPage(Long id, long page, long pageSize) {
        List<Long> artworkIds = artworkTagMapper.selectList(
                new LambdaQueryWrapper<ArtworkTag>()
                        .eq(ArtworkTag::getTagId, id)
        ).stream().map(ArtworkTag::getArtworkId).distinct().toList();
        return buildArtworkPageFromIds(
                artworkMapper.selectList(
                        new LambdaQueryWrapper<Artwork>()
                                .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                                .in(!artworkIds.isEmpty(), Artwork::getId, artworkIds)
                                .orderByDesc(Artwork::getCreateTime)
                                .select(Artwork::getId)
                ).stream().map(Artwork::getId).toList(),
                page,
                pageSize
        );
    }

/**
 * 作用：获取作品按条件分类ID分页。
 * 输入：id（主键ID）；page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    public PageResult<Artwork> getArtworksByCategoriesIdPage(Long id, long page, long pageSize) {
        long total = artworkMapper.selectCount(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getCategoryId, id)
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
        );
        List<Artwork> artworks = total == 0
                ? Collections.emptyList()
                : artworkMapper.selectList(
                pagedWrapper(
                        new LambdaQueryWrapper<Artwork>()
                                .eq(Artwork::getCategoryId, id)
                                .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                                .orderByDesc(Artwork::getCreateTime),
                        page,
                        pageSize
                )
        );
        return buildArtworkPage(artworks, page, pageSize, total);
    }

/**
 * 作用：获取我的作品分页。
 * 输入：filter（筛选条件）；page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    public PageResult<Artwork> getMyArtworkPage(String filter, long page, long pageSize) {
        Long currentUserId = requireCurrentUserId();
        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getAuthorId,currentUserId)
                        .orderByDesc(Artwork::getCreateTime)
        );
        fillReportRemovedFlags(artworks);
        artworks = filterMyArtworkList(artworks, filter);
        return buildArtworkPageFromIds(artworks.stream().map(Artwork::getId).toList(), page, pageSize, artworks.size());
    }

/**
 * 作用：获取我的收藏作品分页。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    public PageResult<Artwork> getMyFavoriteArtworkPage(long page, long pageSize) {
        Long currentUserId = requireCurrentUserId();
        List<Long> artworkIds = artworkFavoriteMapper.selectList(
                pagedWrapper(
                        new LambdaQueryWrapper<ArtworkFavorite>()
                                .eq(ArtworkFavorite::getUserId,currentUserId)
                                .orderByDesc(ArtworkFavorite::getCreateTime)
                                .orderByDesc(ArtworkFavorite::getId),
                        page,
                        pageSize
                )
        ).stream().map(ArtworkFavorite::getArtworkId).toList();
        long total = artworkFavoriteMapper.selectCount(
                new LambdaQueryWrapper<ArtworkFavorite>()
                        .eq(ArtworkFavorite::getUserId,currentUserId)
        );
        return buildArtworkPageFromIds(artworkIds, page, pageSize, total);
    }

/**
 * 作用：获取我的liked作品分页。
 * 输入：page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    public PageResult<Artwork> getMyLikedArtworkPage(long page, long pageSize) {
        Long currentUserId = requireCurrentUserId();
        List<Long> artworkIds = artworkLikeMapper.selectList(
                pagedWrapper(
                        new LambdaQueryWrapper<ArtworkLike>()
                                .eq(ArtworkLike::getUserId,currentUserId)
                                .orderByDesc(ArtworkLike::getCreateTime)
                                .orderByDesc(ArtworkLike::getId),
                        page,
                        pageSize
                )
        ).stream().map(ArtworkLike::getArtworkId).toList();
        long total = artworkLikeMapper.selectCount(
                new LambdaQueryWrapper<ArtworkLike>()
                        .eq(ArtworkLike::getUserId,currentUserId)
        );
        return buildArtworkPageFromIds(artworkIds, page, pageSize, total);
    }

/**
 * 作用：处理pagedWrapper相关逻辑。
 * 输入：wrapper；page（页码）；pageSize（每页数量）。
 * 输出：<T> LambdaQueryWrapper<T> 类型结果。
 */
    private <T> LambdaQueryWrapper<T> pagedWrapper(LambdaQueryWrapper<T> wrapper, long page, long pageSize) {
        long normalizedPage = Math.max(1, page);
        long normalizedPageSize = Math.max(1, pageSize);
        long offset = (normalizedPage - 1) * normalizedPageSize;
        return wrapper.last("limit " + offset + "," + normalizedPageSize);
    }

/**
 * 作用：构建作品分页fromID集合。
 * 输入：artworkIds；page（页码）；pageSize（每页数量）。
 * 输出：分页结果对象。
 */
    private PageResult<Artwork> buildArtworkPageFromIds(List<Long> artworkIds, long page, long pageSize) {
        return buildArtworkPageFromIds(artworkIds, page, pageSize, artworkIds == null ? 0 : artworkIds.size());
    }

/**
 * 作用：构建作品分页fromID集合。
 * 输入：artworkIds；page（页码）；pageSize（每页数量）；total。
 * 输出：分页结果对象。
 */
    private PageResult<Artwork> buildArtworkPageFromIds(List<Long> artworkIds, long page, long pageSize, long total) {
        if (artworkIds == null || artworkIds.isEmpty()) {
            return buildArtworkPage(Collections.emptyList(), page, pageSize, total);
        }
        long normalizedPage = Math.max(1, page);
        long normalizedPageSize = Math.max(1, pageSize);
        long fromIndex = Math.min((normalizedPage - 1) * normalizedPageSize, artworkIds.size());
        long toIndex = Math.min(fromIndex + normalizedPageSize, artworkIds.size());
        List<Artwork> artworks = loadArtworksByIdsInOrder(artworkIds.subList((int) fromIndex, (int) toIndex));
        return buildArtworkPage(artworks, normalizedPage, normalizedPageSize, total);
    }

/**
 * 作用：构建作品分页。
 * 输入：artworks（作品集合）；page（页码）；pageSize（每页数量）；total。
 * 输出：分页结果对象。
 */
    private PageResult<Artwork> buildArtworkPage(List<Artwork> artworks, long page, long pageSize, long total) {
        long normalizedPage = Math.max(1, page);
        long normalizedPageSize = Math.max(1, pageSize);
        fillCoverAspectRatios(artworks);
        PageResult<Artwork> result = new PageResult<>();
        result.setPage(normalizedPage);
        result.setPageSize(normalizedPageSize);
        result.setTotal(total);
        result.setTotalPages(total == 0 ? 0 : (total + normalizedPageSize - 1) / normalizedPageSize);
        result.setRecords(artworks == null ? Collections.emptyList() : artworks);
        return result;
    }

    private static class ScoredArtwork {
        private final Artwork artwork;
        private final double score;

/**
 * 作用：处理ScoredArtwork相关逻辑。
 * 输入：artwork（作品对象）；score。
 * 输出：private 类型结果。
 */
        private ScoredArtwork(Artwork artwork, double score) {
            this.artwork = artwork;
            this.score = score;
        }
    }

    private static class RecommendationProfile {
        private final Map<Long, Double> authorWeights = new HashMap<>();
        private final Map<Long, Double> categoryWeights = new HashMap<>();
        private final Map<Long, Double> tagWeights = new HashMap<>();
        private final Set<Long> excludedArtworkIds = new HashSet<>();
        private final Set<Long> followedAuthorIds = new HashSet<>();
        private double preferenceStrength = 0;
    }

/**
 * 作用：处理WatermarkedPreview相关逻辑。
 * 输入：content（内容）；contentType；cacheSeconds；cacheControl。
 * 输出：record 类型结果。
 */
    public record WatermarkedPreview(byte[] content, String contentType, long cacheSeconds, String cacheControl) {
    }
}
