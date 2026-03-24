package com.upupup.onlineartsharingweb.service;

import com.upupup.onlineartsharingweb.pojo.Category;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 * 作品分类表 服务类
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
public interface ICategoryService extends IService<Category> {
    List<Category> getAllCategories();
    Category getNameByCategorieyId(Long id);

}
