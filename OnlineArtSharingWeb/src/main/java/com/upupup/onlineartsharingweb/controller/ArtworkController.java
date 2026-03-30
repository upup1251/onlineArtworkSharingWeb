package com.upupup.onlineartsharingweb.controller;

import com.upupup.onlineartsharingweb.dto.ArtworkAuditRequest;
import com.upupup.onlineartsharingweb.dto.ArtworkResourceUploadResult;
import com.upupup.onlineartsharingweb.dto.PageResult;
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
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Lookup;
import org.springframework.util.function.SupplierUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.security.interfaces.RSAKey;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
/**
 * 作用：提交作品。
 * 输入：artwork（作品对象）。
 * 输出：统一结果对象。
 */
    @PostMapping
    public Result<String> postArtwork(@RequestBody Artwork artwork) {
        artworkService.postArtwork(artwork);
        return Result.success("作品上传成功");
    }

    // 上传作品草稿
/**
 * 作用：提交作品draft。
 * 输入：artwork（作品对象）。
 * 输出：统一结果对象。
 */
    @PostMapping("/draft")
    public Result<Long> postArtworkDraft(@RequestBody Artwork artwork) {
        return Result.success(artworkService.postArtworkDraft(artwork));
    }

    // 上传作品资源
    @PostMapping("/resource")
    public Result<ArtworkResourceUploadResult> postArtworkResources(
            @RequestPart("artworkResource") ArtworkResource artworkResource,
            @RequestPart("file") MultipartFile file
    ) {
        return artworkService.postArtworkResources(artworkResource, file);
    }

/**
 * 作用：发布作品fromdraft。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PatchMapping("/publish")
    public Result<String> publishArtworkFromDraft(Long id){
        artworkService.publishArtworkFromDraft(id);
        return Result.success("作品发布成功");
    }

    // 获取所有的作品
    @GetMapping
    public Result<PageResult<Artwork>> getAllArtworks(@RequestParam(required = false) String keyword,
                                                      @RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "12") long pageSize) {
        if (keyword == null || keyword.isBlank()) {
            return Result.success(artworkService.getArtworksPage(page, pageSize));
        }
        return Result.success(artworkService.searchArtworksPage(keyword, page, pageSize));
    }

    @GetMapping("/following")
    public Result<PageResult<Artwork>> getFollowingArtworks(@RequestParam(defaultValue = "1") long page,
                                                            @RequestParam(defaultValue = "12") long pageSize) {
        return Result.success(artworkService.getFollowingArtworksPage(page, pageSize));
    }

    @GetMapping("/hot")
    public Result<PageResult<Artwork>> getHotArtworks(@RequestParam(required = false, defaultValue = "all") String window,
                                                      @RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "12") long pageSize) {
        return Result.success(artworkService.getHotArtworksPage(window, page, pageSize));
    }

    @GetMapping("/recommend")
    public Result<PageResult<Artwork>> getRecommendedArtworks(@RequestParam(defaultValue = "1") long page,
                                                              @RequestParam(defaultValue = "12") long pageSize) {
        return Result.success(artworkService.getRecommendedArtworksPage(page, pageSize));
    }

    @GetMapping("/search/category")
    public Result<PageResult<Artwork>> searchArtworksByCategory(@RequestParam String keyword,
                                                                @RequestParam(defaultValue = "1") long page,
                                                                @RequestParam(defaultValue = "12") long pageSize) {
        return Result.success(artworkService.searchArtworksByCategoryPage(keyword, page, pageSize));
    }

    @GetMapping("/search/tag")
    public Result<PageResult<Artwork>> searchArtworksByTag(@RequestParam String keyword,
                                                           @RequestParam(defaultValue = "1") long page,
                                                           @RequestParam(defaultValue = "12") long pageSize) {
        return Result.success(artworkService.searchArtworksByTagPage(keyword, page, pageSize));
    }

    // 获取指定id作品
/**
 * 作用：获取作品按条件ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @GetMapping("/{id}")
    public Result<Artwork> getArtworkById(@PathVariable Long id) {
        return artworkService.getArtworkById(id);
    }

    // 获取待审核作品
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/audit/pending")
    public Result<PageResult<Artwork>> getPendingArtworks(@RequestParam(defaultValue = "1") long page,
                                                          @RequestParam(defaultValue = "12") long pageSize) {
        return Result.success(artworkService.getPendingArtworksPage(page, pageSize));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/audit")
    public Result<PageResult<Artwork>> getAuditArtworks(@RequestParam Byte status,
                                                        @RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "12") long pageSize) {
        return Result.success(artworkService.getAuditArtworksPage(status, page, pageSize));
    }

/**
 * 作用：获取待处理作品数量。
 * 输入：无。
 * 输出：统一结果对象。
 */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/audit/pending/count")
    public Result<Long> getPendingArtworkCount() {
        return Result.success(artworkService.getPendingArtworkCount());
    }

    // 审核通过
/**
 * 作用：审核通过作品。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/audit/{id}/approve")
    public Result<String> approveArtwork(@PathVariable Long id) {
        return artworkService.approveArtwork(id);
    }

    // 审核驳回
/**
 * 作用：审核驳回作品。
 * 输入：id（主键ID）；request（请求体）。
 * 输出：统一结果对象。
 */
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/audit/{id}/reject")
    public Result<String> rejectArtwork(@PathVariable Long id, @RequestBody(required = false) ArtworkAuditRequest request) {
        return artworkService.rejectArtwork(id, request == null ? null : request.getReason());
    }

/**
 * 作用：撤销审核作品。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/audit/{id}/undo")
    public Result<String> undoAuditArtwork(@PathVariable Long id) {
        return artworkService.undoAuditArtwork(id);
    }

    // 通过id删除作品
/**
 * 作用：删除作品按条件ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @DeleteMapping("/{id}")
    public Result<String> deleteArtworkById(@PathVariable Long id) {
        return artworkService.delArtworkById(id);
    }

    // 修改作品
/**
 * 作用：更新作品。
 * 输入：artwork（作品对象）。
 * 输出：统一结果对象。
 */
    @PatchMapping
    public Result<String> updateArtwork(@RequestBody Artwork artwork) {
        return artworkService.updateArtworkById(artwork);
    }

/**
 * 作用：重置作品标签。
 * 输入：id（主键ID）；tagIds（标签ID集合）。
 * 输出：统一结果对象。
 */
    @PatchMapping("/{id}/tags")
    public Result<String> resetArtworkTags(@PathVariable Long id, @RequestBody List<Long> tagIds) {
        return artworkService.resetArtworkTags(id, tagIds);
    }

/**
 * 作用：清空作品资源。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @DeleteMapping("/{id}/resources")
    public Result<String> clearArtworkResources(@PathVariable Long id) {
        return artworkService.clearArtworkResources(id);
    }

    // 获取指定作品的相关资源
/**
 * 作用：获取资源按条件作品ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @GetMapping("/resources/{id}")
    public Result<List<ArtworkResource>> getResourcesByArtworkId(@PathVariable Long id) {
        return artworkService.getArtworkResourcesById(id);
    }
/**
 * 作用：获取资源name按条件ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @GetMapping("/resources/cover/{id}")
    public Result<String> getResourcesNameById(@PathVariable Long id){
        return Result.success(artworkService.getResourcesNameById(id));
    }

    @GetMapping("/resources/preview/{id}")
    public ResponseEntity<byte[]> getWatermarkedPreview(@PathVariable Long id,
                                                        @RequestParam(required = false, defaultValue = "detail") String mode) {
        ArtworkServiceImpl.WatermarkedPreview preview = artworkService.getWatermarkedPreview(id, mode);
        MediaType mediaType = Optional.ofNullable(preview.contentType())
                .map(MediaType::parseMediaType)
                .orElse(MediaType.IMAGE_PNG);

        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, preview.cacheControl())
                .contentType(mediaType)
                .body(preview.content());
    }

/**
 * 作用：获取原始资源。
 * 输入：id（主键ID）。
 * 输出：二进制响应数据。
 */
    @GetMapping("/resources/raw/{id}")
    public ResponseEntity<byte[]> getRawResource(@PathVariable Long id) {
        ArtworkServiceImpl.WatermarkedPreview preview = artworkService.getRawResource(id);
        MediaType mediaType = Optional.ofNullable(preview.contentType())
                .map(MediaType::parseMediaType)
                .orElse(MediaType.APPLICATION_OCTET_STREAM);

        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, preview.cacheControl())
                .contentType(mediaType)
                .body(preview.content());
    }

    // 添加对指定id作品的浏览记录
/**
 * 作用：新增浏览按条件作品ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PostMapping("/views/{id}")
    public Result<String> addViewsByArtworkId(@PathVariable Long id) {
        return artworkService.postArtworkBrowserRecord(id);
    }


    // 对指定作品进行点赞
/**
 * 作用：新增作品点赞数量。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PostMapping("/like/{id}")
    public Result<String> addArtworkLikeCount(@PathVariable Long id) {
        artworkService.addArtworkLikeCount(id);
        return Result.success("点赞成功");
    }

    // 取消对指定作品的点赞
/**
 * 作用：处理reduceArtworkLikeCount相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @DeleteMapping("/like/{id}")
    public Result<String> reduceArtworkLikeCount(@PathVariable Long id) {
        artworkService.reduceArtworkLikeCount(id);
        return Result.success("取消点赞成功");
    }

    // 查询点赞状态
/**
 * 作用：处理weatherLikeArtwork相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @GetMapping("like/{id}")
    public Result<Boolean> weatherLikeArtwork(@PathVariable Long id) {
        return Result.success(artworkService.weatherLikeArtwork(id));
    }

/**
 * 作用：处理weatherLikeArtworks相关逻辑。
 * 输入：ids（ID集合）。
 * 输出：统一结果对象。
 */
    @GetMapping("like/batch")
    public Result<Map<Long, Boolean>> weatherLikeArtworks(@RequestParam List<Long> ids) {
        return Result.success(artworkService.weatherLikeArtworks(ids));
    }


    // 对指定作品进行收藏
/**
 * 作用：新增作品收藏数量。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PostMapping("/favorite/{id}")
    public Result<String> addArtworkFavoriteCount(@PathVariable Long id) {
        artworkService.addArtworkFavoriteCount(id);
        return Result.success("收藏成功");
    }

    // 取消对指定作品的收藏
/**
 * 作用：处理reduceArtworkFavoriteCount相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @DeleteMapping("/favorite/{id}")
    public Result<String> reduceArtworkFavoriteCount(@PathVariable Long id) {
        artworkService.reduceArtworkFavoriteCount(id);
        return Result.success("取消收藏成功");
    }

    // 查询点赞状态
/**
 * 作用：处理weatherFavoriteArtwork相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @GetMapping("favorite/{id}")
    public Result<Boolean> weatherFavoriteArtwork(@PathVariable Long id) {
        return Result.success(artworkService.weatherFavoeiteArtwork(id));
    }

    // 通过标签id获取相关作品
    @GetMapping("/tags/{id}")
    public Result<PageResult<Artwork>> getArtworksByTagId(@PathVariable Long id,
                                                          @RequestParam(defaultValue = "1") long page,
                                                          @RequestParam(defaultValue = "12") long pageSize) {
        return Result.success(artworkService.getArtworksByTagIdPage(id, page, pageSize));
    }

    // 给作品添加标签
/**
 * 作用：新增作品标签。
 * 输入：map。
 * 输出：统一结果对象。
 */
    @PostMapping("/tags")
    public Result<String> addArtworkTag(@RequestBody Map<String, Object> map) {
        Long artworkId = Long.valueOf(map.get("artworkId").toString());
        Long tagId = Long.valueOf(map.get("tagId").toString());
        artworkService.setArtworkTag(artworkId,tagId);
        return Result.success("作品tag添加成功");
    }
    // 获取指定作品的标签
/**
 * 作用：获取标签按条件作品ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @GetMapping("/getTags/{id}")
    public Result<List<Tag>> getTagsByArtworkId(@PathVariable Long id){
        return Result.success(artworkService.getTagsByArtworkId(id));
    }


    // 通过分类获取相关作品
    @GetMapping("/categories/{id}")
    public Result<PageResult<Artwork>> getArtworkByCategoriesId(@PathVariable Long id,
                                                                @RequestParam(defaultValue = "1") long page,
                                                                @RequestParam(defaultValue = "12") long pageSize) {
        return Result.success(artworkService.getArtworksByCategoriesIdPage(id, page, pageSize));
    }


    // 获取我的作品
    @GetMapping("my")
    public Result<PageResult<Artwork>> getMyArtwork(@RequestParam(defaultValue = "1") long page,
                                                    @RequestParam(defaultValue = "12") long pageSize,
                                                    @RequestParam(defaultValue = "all") String filter){
        return Result.success(artworkService.getMyArtworkPage(filter, page, pageSize));

    }
    // 获取我收藏的作品
    @GetMapping("favorite")
    public Result<PageResult<Artwork>> getMyFavoriteArtwork(@RequestParam(defaultValue = "1") long page,
                                                            @RequestParam(defaultValue = "12") long pageSize){
        return Result.success(artworkService.getMyFavoriteArtworkPage(page, pageSize));
    }
    // 获取我点赞的作品
    @GetMapping("liked")
    public Result<PageResult<Artwork>> getMyLikedArtwork(@RequestParam(defaultValue = "1") long page,
                                                         @RequestParam(defaultValue = "12") long pageSize){
        return Result.success(artworkService.getMyLikedArtworkPage(page, pageSize));
    }

}
