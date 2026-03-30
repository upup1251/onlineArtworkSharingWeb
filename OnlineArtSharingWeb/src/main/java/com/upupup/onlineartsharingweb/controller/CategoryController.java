package com.upupup.onlineartsharingweb.controller;

import com.upupup.onlineartsharingweb.mapper.CategoryMapper;
import com.upupup.onlineartsharingweb.pojo.Category;
import com.upupup.onlineartsharingweb.service.impl.CategoryServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p>
 * 作品分类表 前端控制器
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@RestController
@RequestMapping("/categories")
public class CategoryController {
    @Autowired
    CategoryServiceImpl categoryService;

    // 获取所有分类
/**
 * 作用：获取all分类。
 * 输入：无。
 * 输出：统一结果对象。
 */
    @GetMapping
    public Result<List<Category>> getAllCategories(){
        return Result.success(
                categoryService.getAllCategories()
        );
    }

    // 通过分类id获取其名称
/**
 * 作用：获取分类name。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @GetMapping("name/{id}")
    public Result<Category> getCategoriesName(@PathVariable Long id){
        return Result.success(categoryService.getNameByCategorieyId(id));
    }

}
