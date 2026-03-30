package com.upupup.onlineartsharingweb.controller;

import com.upupup.onlineartsharingweb.dto.CommentDto;
import com.upupup.onlineartsharingweb.dto.PageResult;
import com.upupup.onlineartsharingweb.pojo.Comment;
import com.upupup.onlineartsharingweb.service.impl.CommentServiceImpl;
import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 作品评论表（支持楼中楼和点赞统计） 前端控制器
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@RestController
@RequestMapping("/comments")
public class CommentController {

    @Autowired
    CommentServiceImpl commentService;

    // 发表评论
/**
 * 作用：提交评论。
 * 输入：comment（评论对象）。
 * 输出：统一结果对象。
 */
    @PostMapping
    public Result<String> postComment(@RequestBody Comment comment){
        return commentService.postComment(comment);
    }

    // 通过作品id获取指定作品所有评论
    @GetMapping("/{id}")
    public Result<PageResult<CommentDto>> getCommentsByArtworkId(@PathVariable Long id,
                                                                 @RequestParam(defaultValue = "1") long page,
                                                                 @RequestParam(defaultValue = "20") long pageSize){
        return Result.success(commentService.getComments(id, page, pageSize));
    }

    // 通过评论id删除评论
/**
 * 作用：删除评论按条件ID。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @DeleteMapping("/{id}")
    public Result<String> delCommentById(@PathVariable Long id){
        return commentService.delCommentById(id);
    }

    // 通过作品id添加点赞数量
/**
 * 作用：新增评论点赞数量。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @PostMapping("/like/{id}")
    public Result<String> addCommentLikeCount(@PathVariable Long id){
        return commentService.addCommentLikeCount(id);
    }

    // 通过作品id添加点赞数量
/**
 * 作用：处理reduceCommentLikeCount相关逻辑。
 * 输入：id（主键ID）。
 * 输出：统一结果对象。
 */
    @DeleteMapping("/like/{id}")
    public Result<String> reduceCommentLikeCount(@PathVariable Long id){
        return commentService.reduceCommentLikeCount(id);
    }

}
