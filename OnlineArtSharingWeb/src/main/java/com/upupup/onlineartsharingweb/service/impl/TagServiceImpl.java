package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.except.BusinessException;
import com.upupup.onlineartsharingweb.pojo.Artwork;
import com.upupup.onlineartsharingweb.pojo.Tag;
import com.upupup.onlineartsharingweb.mapper.TagMapper;
import com.upupup.onlineartsharingweb.service.ITagService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * <p>
 * 标签表 服务实现类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Service
public class TagServiceImpl extends ServiceImpl<TagMapper, Tag> implements ITagService {

    @Autowired
    TagMapper tagMapper;

/**
 * 作用：获取all标签。
 * 输入：无。
 * 输出：列表数据。
 */
    @Override
    public List<Tag> getAllTags() {
        return tagMapper.selectList(new QueryWrapper<Tag>());
    }
/**
 * 作用：获取标签按条件name。
 * 输入：name。
 * 输出：列表数据。
 */
    @Override
    public List<Tag> getTagByName(String name){
       return tagMapper.selectList(
               new LambdaQueryWrapper<Tag>()
                       .like(Tag::getName,name)
       );
    }

/**
 * 作用：新增标签。
 * 输入：tag。
 * 输出：Long 类型结果。
 */
    @Override
    public Long addTag(@RequestBody Tag tag){
        tag.setId(null);
        tag.setUseCount(1);
        System.out.println("tag:"+tag);
        try {
            int changedLines = tagMapper.insert(tag);
            if (changedLines == 0){
                throw new BusinessException(ResultCode.PARAM_ERROR,"标签创建失败");
            }
        }
        catch (DuplicateKeyException e){
            throw new BusinessException(ResultCode.DUPLICATE_RECORD,"该标签已存在");
        }
        return tag.getId();
    }

/**
 * 作用：新增标签use数量。
 * 输入：id（主键ID）。
 * 输出：无返回值。
 */
    @Override
    public void addTagUseCount(Long id) {
        int changedLines = tagMapper.update(
                new LambdaUpdateWrapper<Tag>()
                        .eq(Tag::getId,id)
                        .setSql("use_count = use_count + 1")
        );
        if (changedLines == 0){
            throw new BusinessException(ResultCode.SQL_ERROR,"标签使用增加失败");
        }
    }
}