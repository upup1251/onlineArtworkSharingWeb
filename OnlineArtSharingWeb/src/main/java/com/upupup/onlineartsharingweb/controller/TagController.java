package com.upupup.onlineartsharingweb.controller;

import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.mapper.TagMapper;
import com.upupup.onlineartsharingweb.pojo.Tag;
import com.upupup.onlineartsharingweb.service.impl.TagServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 标签表 前端控制器
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@RestController
@RequestMapping("/tag")
public class TagController {

    @Autowired
    TagServiceImpl tagService;

    // 获取全部tag
//    @GetMapping
//    public Result<List<Tag>> getAllTags(){
//        List<Tag> tags = tagService.getAllTags();
//        if (tags == null){
//            return Result.error(ResultCode.NO_RECORD_FOUND,"当前没有找到任何标签");
//        }else {
//            return Result.success(tags);
//        }
//    }

    @GetMapping
    public Result<List<Tag>> getTagByName(@RequestParam String name) {
        List<Tag> tags = tagService.getTagByName(name);
        if (tags == null || tags.isEmpty()) {
            return Result.error(ResultCode.NO_RECORD_FOUND,"没有找到任何相关标签");
        } else {
            return Result.success(tags);
        }
    }

    @PostMapping
    public Result<Long> addTag(@RequestBody Tag tag){
        return Result.success(tagService.addTag(tag));
    }

    @PostMapping("/{id}")
    public  Result<String> addTagUseCount(@PathVariable Long id){
        tagService.addTagUseCount(id);
        return Result.success("标签使用量增加");
    }
}
