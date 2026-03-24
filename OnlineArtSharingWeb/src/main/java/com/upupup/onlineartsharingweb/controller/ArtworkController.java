package com.upupup.onlineartsharingweb.controller;

import com.sun.net.httpserver.Authenticator;
import com.upupup.onlineartsharingweb.enums.IsDeleted;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.mapper.ArtworkMapper;
import com.upupup.onlineartsharingweb.mapper.ReportMapper;
import com.upupup.onlineartsharingweb.pojo.Artwork;
import com.upupup.onlineartsharingweb.pojo.ArtworkResource;
import com.upupup.onlineartsharingweb.pojo.Tag;
import com.upupup.onlineartsharingweb.service.impl.ArtworkServiceImpl;
import com.upupup.onlineartsharingweb.service.impl.ArtworkTagServiceImpl;
import com.upupup.onlineartsharingweb.service.impl.TagServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import com.upupup.onlineartsharingweb.utils.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Lookup;
import org.springframework.util.function.SupplierUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.security.interfaces.RSAKey;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 作品表 前端控制器
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@RestController
@RequestMapping("/artworks")
public class ArtworkController {

    @Autowired
    ArtworkServiceImpl artworkService;

    // 上传作品
    @PostMapping
    public Result<String> postArtwork(@RequestBody Artwork artwork) {
        artworkService.postArtwork(artwork);
        return Result.success("作品上传成功");
    }

    // 上传作品草稿
    @PostMapping("/draft")
    public Result<Long> postArtworkDraft(@RequestBody Artwork artwork) {
        return Result.success(artworkService.postArtworkDraft(artwork));
    }

    // 上传作品资源
    @PostMapping("/resource")
    public Result<String> postArtworkResources(
            @RequestPart("artworkResource") ArtworkResource artworkResource,
            @RequestPart("file") MultipartFile file
    ) {
        System.out.println(artworkResource);
        return artworkService.postArtworkResources(artworkResource, file);
    }

    @PatchMapping("/publish")
    public Result<String> publishArtworkFromDraft(Long id){
        artworkService.publishArtworkFromDraft(id);
        return Result.success("作品发布成功");
    }

    // 获取所有的作品
    @GetMapping
    public Result<List<Artwork>> getAllArtworks() {
        return artworkService.getArtworks();
    }

    // 获取指定id作品
    @GetMapping("/{id}")
    public Result<Artwork> getArtworkById(@PathVariable Long id) {
        return artworkService.getArtworkById(id);
    }

    // 通过id删除作品
    @DeleteMapping("/{id}")
    public Result<String> deleteArtworkById(@PathVariable Long id) {
        return artworkService.delArtworkById(id);
    }

    // 修改作品
    @PatchMapping
    public Result<String> updateArtwork(@RequestBody Artwork artwork) {
        return artworkService.updateArtworkById(artwork);
    }

    // 获取指定作品的相关资源
    @GetMapping("/resources/{id}")
    public Result<List<ArtworkResource>> getResourcesByArtworkId(@PathVariable Long id) {
        return artworkService.getArtworkResourcesById(id);
    }
    @GetMapping("/resources/cover/{id}")
    public Result<String> getResourcesNameById(@PathVariable Long id){
        return Result.success(artworkService.getResourcesNameById(id));
    }

    // 添加对指定id作品的浏览记录
    @PostMapping("/views/{id}")
    public Result<String> addViewsByArtworkId(@PathVariable Long id) {
        return artworkService.postArtworkBrowserRecord(id);
    }


    // 对指定作品进行点赞
    @PostMapping("/like/{id}")
    public Result<String> addArtworkLikeCount(@PathVariable Long id) {
        artworkService.addArtworkLikeCount(id);
        return Result.success("点赞成功");
    }

    // 取消对指定作品的点赞
    @DeleteMapping("/like/{id}")
    public Result<String> reduceArtworkLikeCount(@PathVariable Long id) {
        artworkService.reduceArtworkLikeCount(id);
        return Result.success("取消点赞成功");
    }

    // 查询点赞状态
    @GetMapping("like/{id}")
    public Result<Boolean> weatherLikeArtwork(@PathVariable Long id) {
        return Result.success(artworkService.weatherLikeArtwork(id));
    }


    // 对指定作品进行收藏
    @PostMapping("/favorite/{id}")
    public Result<String> addArtworkFavoriteCount(@PathVariable Long id) {
        artworkService.addArtworkFavoriteCount(id);
        return Result.success("收藏成功");
    }

    // 取消对指定作品的收藏
    @DeleteMapping("/favorite/{id}")
    public Result<String> reduceArtworkFavoriteCount(@PathVariable Long id) {
        artworkService.reduceArtworkFavoriteCount(id);
        return Result.success("取消收藏成功");
    }

    // 查询点赞状态
    @GetMapping("favorite/{id}")
    public Result<Boolean> weatherFavoriteArtwork(@PathVariable Long id) {
        return Result.success(artworkService.weatherFavoeiteArtwork(id));
    }

    // 通过标签id获取相关作品
    @GetMapping("/tags/{id}")
    public Result<List<Artwork>> getArtworksByTagId(@PathVariable Long id) {
        List<Artwork> artworks = artworkService.getArtworksByTagId(id);
        return Result.success(artworks);
    }

    // 给作品添加标签
    @PostMapping("/tags")
    public Result<String> addArtworkTag(@RequestBody Map<String, Object> map) {
        Long artworkId = Long.valueOf(map.get("artworkId").toString());
        Long tagId = Long.valueOf(map.get("tagId").toString());
        artworkService.setArtworkTag(artworkId,tagId);
        return Result.success("作品tag添加成功");
    }
    // 获取指定作品的标签
    @GetMapping("/getTags/{id}")
    public Result<List<Tag>> getTagsByArtworkId(@PathVariable Long id){
        return Result.success(artworkService.getTagsByArtworkId(id));
    }


    // 通过分类获取相关作品
    @GetMapping("/categories/{id}")
    public Result<List<Artwork>> getArtworkByCategoriesId(@PathVariable Long id) {
        return Result.success(artworkService.getArtworksByCategoriesId(id));
    }


    // 获取我的作品
    @GetMapping("my")
    public Result<List<Artwork>> getMyArtwork(){
        return Result.success(artworkService.getMyArwork());

    }
    // 获取我收藏的作品
    @GetMapping("favorite")
    public Result<List<Artwork>> getMyFavoriteArtwork(){
        return Result.success(artworkService.getMyFavoriteArwork());
    }
    // 获取我点赞的作品
    @GetMapping("liked")
    public Result<List<Artwork>> getMyLikedArtwork(){
        return Result.success(artworkService.getMyLikedArwork());
    }

}
