package com.upupup.onlineartsharingweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.except.BusinessException;
import com.upupup.onlineartsharingweb.pojo.Category;
import com.upupup.onlineartsharingweb.mapper.CategoryMapper;
import com.upupup.onlineartsharingweb.service.ICategoryService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 作品分类表 服务实现类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements ICategoryService {

    @Autowired
    CategoryMapper categoryMapper;

/**
 * 作用：获取all分类。
 * 输入：无。
 * 输出：列表数据。
 */
    @Override
    public List<Category> getAllCategories() {
        List<Category> categories = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>()
        );
        if (categories==null){
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"没有找到任何分类");
        }
        return categories;
    }

/**
 * 作用：获取name按条件categorieyID。
 * 输入：id（主键ID）。
 * 输出：Category 类型结果。
 */
    @Override
    public Category getNameByCategorieyId(Long id) {
        Category category = categoryMapper.selectById(id);
        if (category == null){
            throw new BusinessException(ResultCode.NO_RECORD_FOUND,"没有找到指定分类");
        }
        return category;
    }
}
