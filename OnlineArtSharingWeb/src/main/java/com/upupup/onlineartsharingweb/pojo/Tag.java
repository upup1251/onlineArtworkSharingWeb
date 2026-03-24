package com.upupup.onlineartsharingweb.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 标签表
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Getter
@Setter
@ToString
@TableName("tag")
public class Tag implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 标签唯一标识
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 标签名称，如“水彩”“风景”“二次元”等
     */
    @TableField("name")
    private String name;

    /**
     * 标签创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 标签被使用次数（冗余字段）
     */
    @TableField("use_count")
    private Integer useCount;
}
