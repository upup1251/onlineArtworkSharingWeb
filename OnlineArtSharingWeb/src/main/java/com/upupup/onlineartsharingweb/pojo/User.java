package com.upupup.onlineartsharingweb.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.upupup.onlineartsharingweb.enums.IsDeleted;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;


/**
 * <p>
 * 用户表
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Getter
@Setter
@ToString
@TableName("user")
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 用户唯一标识
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户名
     */
    @TableField("username")
    private String username;

    /**
     * 加密后的用户密码
     */
    @TableField(value = "password",select = false)
    private String password;

    /**
     * 用户邮箱
     */
    @TableField("email")
    private String email;

    /**
     * 用户头像地址
     */
    @TableField("avatar")
    private String avatar;

    /**
     * 用户角色（0USER / 1ADMIN / ...）
     */
    @TableField("role")
    private Byte role;

    /**
     * 用户状态（0正常 / 1封禁）
     */
    @TableField("status")
    private Byte status;

    /**
     * 用户注册时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 上次登录时间
     */
    @TableField("last_login_time")
    private LocalDateTime lastLoginTime;

    /**
     * 用户简介/座右铭
     */
    @TableField("bio")
    private String bio;

    /**
     * 用户出生日期
     */
    @TableField("birthday")
    private LocalDate birthday;

    /**
     * 用户性别（0未知 / 1男 / 2女）
     */
    @TableField("gender")
    private Byte gender;

    /**
     * 关注数量
     */
    @TableField("follow_count")
    private Integer followCount;

    /**
     * 粉丝数量
     */
    @TableField("fan_count")
    private Integer fanCount;

    /**
     * 获赞数量
     */
    @TableField("like_received_count")
    private Integer likeReceivedCount;

    /**
     * 收藏作品数量
     */
    @TableField("favorite_count")
    private Integer favoriteCount;

    /**
     * 发布作品数量
     */
    @TableField("artwork_count")
    private Integer artworkCount;

    /**
     * 逻辑删除标记（0正常 / 1已删除）
     */
    @TableField("is_deleted")
    private IsDeleted isDeleted;
}
