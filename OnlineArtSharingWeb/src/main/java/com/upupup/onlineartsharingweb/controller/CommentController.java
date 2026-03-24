package com.upupup.onlineartsharingweb.controller;

import com.upupup.onlineartsharingweb.dto.CommentDto;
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
    @PostMapping
    public Result<String> postComment(@RequestBody Comment comment){
        return commentService.postComment(comment);
    }

    // 通过作品id获取指定作品所有评论
    @GetMapping("/{id}")
    public Result<List<CommentDto>> getCommentsByArtworkId(@PathVariable Long id){
        return Result.success(commentService.getComments(id));
    }

    // 通过评论id删除评论
    @DeleteMapping("/{id}")
    public Result<String> delCommentById(@PathVariable Long id){
        return commentService.delCommentById(id);
    }

    // 通过作品id添加点赞数量
    @PostMapping("/like/{id}")
    public Result<String> addCommentLikeCount(@PathVariable Long id){
        return commentService.addCommentLikeCount(id);
    }

    // 通过作品id添加点赞数量
    @DeleteMapping("/like/{id}")
    public Result<String> reduceCommentLikeCount(@PathVariable Long id){
        return commentService.reduceCommentLikeCount(id);
    }

}
