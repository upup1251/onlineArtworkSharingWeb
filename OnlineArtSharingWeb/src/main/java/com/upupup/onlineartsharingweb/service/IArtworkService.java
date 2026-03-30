package com.upupup.onlineartsharingweb.service;

import com.upupup.onlineartsharingweb.pojo.Artwork;
import com.upupup.onlineartsharingweb.pojo.AuditLog;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upupup.onlineartsharingweb.dto.ArtworkResourceUploadResult;
import com.upupup.onlineartsharingweb.dto.PageResult;
import com.upupup.onlineartsharingweb.pojo.ArtworkResource;
import com.upupup.onlineartsharingweb.pojo.Tag;
import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 作品表 服务类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
public interface IArtworkService extends IService<Artwork> {
    // 发布作品
    void postArtwork(Artwork artwork);
    Long postArtworkDraft(Artwork artwork);
    void publishArtworkFromDraft(Long id);

    // 上传作品相关资源
    Result<ArtworkResourceUploadResult> postArtworkResources(ArtworkResource artworkResource, MultipartFile file);

    // 获取多个作品
    Result<List<Artwork>> getArtworks();
    Result<List<Artwork>> getFollowingArtworks();
    Result<List<Artwork>> getHotArtworks(String window);
    Result<List<Artwork>> getRecommendedArtworks();
    Result<List<Artwork>> searchArtworks(String keyword);
    Result<List<Artwork>> searchArtworksByCategory(String keyword);
    Result<List<Artwork>> searchArtworksByTag(String keyword);
    PageResult<Artwork> getArtworksPage(long page, long pageSize);
    PageResult<Artwork> searchArtworksPage(String keyword, long page, long pageSize);
    PageResult<Artwork> getFollowingArtworksPage(long page, long pageSize);
    PageResult<Artwork> getHotArtworksPage(String window, long page, long pageSize);
    PageResult<Artwork> getRecommendedArtworksPage(long page, long pageSize);
    PageResult<Artwork> searchArtworksByCategoryPage(String keyword, long page, long pageSize);
    PageResult<Artwork> searchArtworksByTagPage(String keyword, long page, long pageSize);
    // 获取指定作品信息
    Result<Artwork> getArtworkById(Long id);
    // 获取待审核作品
    Result<List<Artwork>> getPendingArtworks();
    Result<List<Artwork>> getAuditArtworks(Byte status);
    PageResult<Artwork> getPendingArtworksPage(long page, long pageSize);
    PageResult<Artwork> getAuditArtworksPage(Byte status, long page, long pageSize);
    // 获取待审核作品数量
    Long getPendingArtworkCount();
    // 审核通过
    Result<String> approveArtwork(Long id);
    // 审核驳回
    Result<String> rejectArtwork(Long id, String reason);
    Result<String> undoAuditArtwork(Long id);
    // 获取指定作品的相关资源
    Result<List<ArtworkResource>> getArtworkResourcesById(Long id);
    // 获取指定作品封面名称
    String getResourcesNameById(Long id);



    // 删除指定作品
    Result<String> delArtworkById(Long id);
    // 修改指定作品
    Result<String> updateArtworkById(Artwork artwork);
    // 清空作品资源
    Result<String> clearArtworkResources(Long artworkId);

    // 添加关于指定作品的浏览记录
    Result<String> postArtworkBrowserRecord(Long id);


    // 点赞作品
    void addArtworkLikeCount(Long id);
    // 取消点赞
    void reduceArtworkLikeCount(Long id);
    // 查询是否对指定作品进行了点赞
    Boolean weatherLikeArtwork(Long id);
    Map<Long, Boolean> weatherLikeArtworks(List<Long> ids);


    // 收藏作品
    void addArtworkFavoriteCount(Long id);
    // 取消收藏
    void reduceArtworkFavoriteCount(Long id);
    // 查询是否对指定作品进行了收藏
    Boolean weatherFavoeiteArtwork(Long id);

    // 通过标签搜索相关作品
    List<Artwork> getArtworksByTagId(Long id);
    PageResult<Artwork> getArtworksByTagIdPage(Long id, long page, long pageSize);
    // 给作品添加标签
    void setArtworkTag(Long artworkId,Long tagId);
    // 获取指定作品的标签
    List<Tag> getTagsByArtworkId(Long id);

    // 通过分类搜索相关作品
    List<Artwork> getArtworksByCategoriesId(Long id);
    PageResult<Artwork> getArtworksByCategoriesIdPage(Long id, long page, long pageSize);

    // 获取我的作品
    List<Artwork> getMyArwork(String filter);
    PageResult<Artwork> getMyArtworkPage(String filter, long page, long pageSize);
    // 获取我收藏的作品
    List<Artwork> getMyFavoriteArwork();
    PageResult<Artwork> getMyFavoriteArtworkPage(long page, long pageSize);
    // 获取我喜欢的作品
    List<Artwork> getMyLikedArwork();
    PageResult<Artwork> getMyLikedArtworkPage(long page, long pageSize);
}


