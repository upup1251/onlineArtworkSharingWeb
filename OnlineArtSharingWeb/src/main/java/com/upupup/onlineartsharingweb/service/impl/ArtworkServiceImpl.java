package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fasterxml.jackson.core.sym.CharsToNameCanonicalizer;
import com.upupup.onlineartsharingweb.enums.ArtworkStatus;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.except.BusinessException;
import com.upupup.onlineartsharingweb.mapper.*;
import com.upupup.onlineartsharingweb.pojo.*;
import com.upupup.onlineartsharingweb.service.IArtworkService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import com.upupup.onlineartsharingweb.utils.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.kafka.SslBundleSslEngineFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.multipart.MultipartFile;


import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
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
    ArtworkTagMapper artworkTagMapper;

    @Autowired
    CategoryMapper categoryMapper;

    @Autowired
    NotificationMapper notificationMapper;

    @Autowired
    TagMapper tagMapper;


    @Value("${path.artwork-resource}")
    private String artworkResourceDir;

    public ArtworkServiceImpl() {
        super();
    }

    @Override
    public void postArtwork(Artwork artwork) {
        // 防止用户传入id（数据库自增）
        artwork.setId(null);
        // 前端不会传入authorid
        artwork.setAuthorId(UserContext.getUserID());
        int changedLines = artworkMapper.insert(artwork);
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "作品上传失败");
        }
    }

    @Override
    public Long postArtworkDraft(Artwork artwork) {
        // 防止用户传入id（数据库自增）
        artwork.setId(null);
        // 前端不会传入authorid
        artwork.setAuthorId(UserContext.getUserID());
        // 设置作品状态为草稿
        artwork.setStatus(ArtworkStatus.DRAFT);
        int changedLines = artworkMapper.insert(artwork);
        if (changedLines == 0) {
            throw new BusinessException(ResultCode.SQL_ERROR, "作品上传失败");
        }
        return artwork.getId();
    }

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

    @Override
    public String getResourcesNameById(Long id) {
        String artworkResourceCoverUrl = artworkResourceMapper.selectOne(
                new LambdaQueryWrapper<ArtworkResource>()
                        .eq(ArtworkResource::getId,id)
        ).getResourceUrl();
        if (artworkResourceCoverUrl == null){
            return "0.png";
        }
        return artworkResourceCoverUrl;
    }

    @Transactional
    @Override
    public Result<String> postArtworkResources(ArtworkResource artworkResource, MultipartFile file) {
        artworkResource.setId(null);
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

        try {
            // 确保目录存在
            Files.createDirectories(filePath.getParent());
            // 保存文件
            file.transferTo(filePath.toFile());

            // 存到数据库相关操作
            artworkResource.setResourceUrl(fileName);
            int changedLines = artworkResourceMapper.insert(artworkResource);
            if (changedLines <= 0) {
                // 插入失败，删除文件
                Files.deleteIfExists(filePath);
                return Result.error(ResultCode.SQL_ERROR, "作品资源上传失败");
            }
            // 如果是封面，更新作品表
            if (artworkResource.getSortOrder() == 0) {
                Artwork artwork = artworkMapper.selectById(artworkResource.getArtworkId());
                artwork.setCoverResourceId(artworkResource.getId());
                changedLines = artworkMapper.updateById(artwork);
                if (changedLines <= 0) {
                    // 更新失败：删除文件+事务回滚
                    Files.deleteIfExists(filePath);
                    throw new RuntimeException("作品封面更新失败");
                }
            }
            return Result.success("作品资源上传成功");
        } catch (IOException e) {
            e.printStackTrace();
            return Result.error(ResultCode.FILE_ERROR, "文件保存失败");
        }
    }

    @Override
    public Result<List<Artwork>> getArtworks() {
        // 先不使用分页查询，查询所有数据
        List<Artwork> artworks = artworkMapper.selectList(
                new QueryWrapper<>()
        );
        return Result.success(artworks);
    }

    @Override
    public Result<Artwork> getArtworkById(Long id) {
        Artwork artwork = artworkMapper.selectById(id);
        if (artwork == null) {
            return Result.error(ResultCode.PARAM_ERROR, "指定ID作品不存在");
        } else {
            return Result.success(artwork);
        }
    }

    @Override
    public Result<List<ArtworkResource>> getArtworkResourcesById(Long id) {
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

    @Override
    public Result<String> delArtworkById(Long id) {
        int changedLines = artworkMapper.deleteById(id);
        if (changedLines > 0) {
            changedLines = artworkResourceMapper.deleteById(id);
            if (changedLines > 0) {
                return Result.success("删除成功");
            } else {
                return Result.error(ResultCode.SQL_ERROR, "无法删除指定作品相关资源");
            }
        } else {
            return Result.error(ResultCode.SQL_ERROR, "无法删除指定作品");
        }
    }

    @Override
    public Result<String> updateArtworkById(Artwork artwork) {
        int changedLines = artworkMapper.updateById(artwork);
        if (changedLines > 0) {
            return Result.success("修改成功");
        } else {
            return Result.error(ResultCode.SQL_ERROR, "修改失败");
        }
    }

    @Override
    public Result<String> postArtworkBrowserRecord(Long id) {
        ArtworkView artworkView = artworkViewMapper.selectOne(
                new LambdaQueryWrapper<ArtworkView>()
                        .eq(ArtworkView::getArtworkId, id)
                        .eq(ArtworkView::getUserId, UserContext.getUserID())
        );
        if (artworkView == null) {
            artworkView.setArtworkId(id);
            artworkView.setUserId(UserContext.getUserID());
            int changedLines = artworkViewMapper.insert(artworkView);
            if (changedLines > 0) {
                return Result.success("浏览记录添加成功");
            } else {
                return Result.error(ResultCode.SQL_ERROR, "浏览记录添加失败");
            }
        } else {
            // 更新查看数量
            artworkView.setViewCount(artworkView.getViewCount() + 1);
            int changedLines = artworkViewMapper.updateById(artworkView);
            if (changedLines > 0) {
                return Result.success("浏览记录更新成功");
            } else {
                return Result.error(ResultCode.SQL_ERROR, "浏览记录更新失败");
            }
        }
    }

    @Override
    @Transactional
    public void addArtworkLikeCount(Long id) {
        Long userId = UserContext.getUserID();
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
        // 将更新插入到通知表中
        Notification notification = new Notification();
        Long receivedUserId = artworkMapper.selectById(id).getAuthorId();
        notification.setReceiverId(receivedUserId);
        notification.setSenderId(UserContext.getUserID());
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

    @Override
    @Transactional
    public void reduceArtworkLikeCount(Long id) {
        Long userId = UserContext.getUserID();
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
    }

    @Override
    public Boolean weatherLikeArtwork(Long id) {
        Long userId = UserContext.getUserID();
        Long count = artworkLikeMapper.selectCount(
                new LambdaQueryWrapper<ArtworkLike>()
                        .eq(ArtworkLike::getArtworkId, id)
                        .eq(ArtworkLike::getUserId, userId)
        );
        return count > 0;
    }

    @Override
    @Transactional
    public void addArtworkFavoriteCount(Long id) {
        Long userId = UserContext.getUserID();

        ArtworkFavorite artworkFavorite = new ArtworkFavorite();
        artworkFavorite.setUserId(userId);
        artworkFavorite.setArtworkId(id);

        int changedLines = artworkFavoriteMapper.insert(artworkFavorite);

        if (changedLines <= 0) {
            // 利用唯一索引解决重复收藏问题
            throw new BusinessException(ResultCode.SQL_ERROR, "作品收藏失败");
        }

        artworkMapper.update(
                new LambdaUpdateWrapper<Artwork>()
                        .eq(Artwork::getId, id)
                        .setSql("favorite_count = favorite_count + 1")
        );


        // 将更新插入到通知表中
        Notification notification = new Notification();
        Long receivedUserId = artworkMapper.selectById(id).getAuthorId();
        notification.setReceiverId(receivedUserId);
        notification.setSenderId(UserContext.getUserID());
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

    @Override
    @Transactional
    public void reduceArtworkFavoriteCount(Long id) {
        Long userId = UserContext.getUserID();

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
    }

    @Override
    public Boolean weatherFavoeiteArtwork(Long id) {
        Long count = artworkFavoriteMapper.selectCount(
                new LambdaQueryWrapper<ArtworkFavorite>()
                        .eq(ArtworkFavorite::getArtworkId, id)
                        .eq(ArtworkFavorite::getUserId, UserContext.getUserID())
        );
        return count > 0;
    }

    @Override
    public List<Artwork> getArtworksByTagId(Long id) {
        List<Long> ids = artworkTagMapper.selectList(
                new LambdaQueryWrapper<ArtworkTag>()
                        .eq(ArtworkTag::getTagId, id)
        ).stream().map(ArtworkTag::getTagId).collect(Collectors.toList());
        List<Artwork> artworks = artworkMapper.selectByIds(ids);
        if (artworks == null) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "没有找到该标签下的任何作品");
        }
        return artworks;
    }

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

    @Override
    public List<Artwork> getArtworksByCategoriesId(Long id) {
        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getCategoryId, id)
        );
        if (artworks == null) {
            throw new BusinessException(ResultCode.NO_RECORD_FOUND, "没有找到该分类下的任何作品");
        }
        return artworks;
    }

    @Override
    public List<Artwork> getMyArwork() {
        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getAuthorId,UserContext.getUserID())
        );
        if (artworks.isEmpty()){
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"没有找到相关作品");
        }
        return artworks;
    }

    @Override
    public List<Artwork> getMyFavoriteArwork() {
        List<Long> artworksIds = artworkFavoriteMapper.selectList(
                new LambdaQueryWrapper<ArtworkFavorite>()
                        .eq(ArtworkFavorite::getUserId,UserContext.getUserID())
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

    @Override
    public List<Artwork> getMyLikedArwork() {
        List<Long> artworksIds = artworkLikeMapper.selectList(
                new LambdaQueryWrapper<ArtworkLike>()
                        .eq(ArtworkLike::getUserId,UserContext.getUserID())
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
}
