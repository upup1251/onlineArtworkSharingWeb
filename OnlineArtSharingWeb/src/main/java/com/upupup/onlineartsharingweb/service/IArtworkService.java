package com.upupup.onlineartsharingweb.service;

import com.upupup.onlineartsharingweb.pojo.Artwork;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upupup.onlineartsharingweb.pojo.ArtworkResource;
import com.upupup.onlineartsharingweb.pojo.Tag;
import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;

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
    Result<String> postArtworkResources(ArtworkResource artworkResource, MultipartFile file);

    // 获取多个作品
    Result<List<Artwork>> getArtworks();
    // 获取指定作品信息
    Result<Artwork> getArtworkById(Long id);
    // 获取指定作品的相关资源
    Result<List<ArtworkResource>> getArtworkResourcesById(Long id);
    // 获取指定作品封面名称
    String getResourcesNameById(Long id);



    // 删除指定作品
    Result<String> delArtworkById(Long id);
    // 修改指定作品
    Result<String> updateArtworkById(Artwork artwork);

    // 添加关于指定作品的浏览记录
    Result<String> postArtworkBrowserRecord(Long id);


    // 点赞作品
    void addArtworkLikeCount(Long id);
    // 取消点赞
    void reduceArtworkLikeCount(Long id);
    // 查询是否对指定作品进行了点赞
    Boolean weatherLikeArtwork(Long id);


    // 收藏作品
    void addArtworkFavoriteCount(Long id);
    // 取消收藏
    void reduceArtworkFavoriteCount(Long id);
    // 查询是否对指定作品进行了收藏
    Boolean weatherFavoeiteArtwork(Long id);

    // 通过标签搜索相关作品
    List<Artwork> getArtworksByTagId(Long id);
    // 给作品添加标签
    void setArtworkTag(Long artworkId,Long tagId);
    // 获取指定作品的标签
    List<Tag> getTagsByArtworkId(Long id);

    // 通过分类搜索相关作品
    List<Artwork> getArtworksByCategoriesId(Long id);

    // 获取我的作品
    List<Artwork> getMyArwork();
    // 获取我收藏的作品
    List<Artwork> getMyFavoriteArwork();
    // 获取我喜欢的作品
    List<Artwork> getMyLikedArwork();
}


