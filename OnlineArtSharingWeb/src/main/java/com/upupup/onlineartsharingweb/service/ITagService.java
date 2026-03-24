package com.upupup.onlineartsharingweb.service;

import com.upupup.onlineartsharingweb.pojo.Artwork;
import com.upupup.onlineartsharingweb.pojo.Tag;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upupup.onlineartsharingweb.service.impl.TagServiceImpl;

import java.util.List;

/**
 * <p>
 * 标签表 服务类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
public interface ITagService extends IService<Tag> {
    List<Tag> getAllTags();
    List<Tag> getTagByName(String name);

    // List<Artwork> getArtworksByTagId(Long id);

    Long addTag(Tag tag);

    void addTagUseCount(Long id);

}
