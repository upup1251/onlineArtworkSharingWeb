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
 * 作品资源明细表（支持画集或多资源）
 * </p>
 *
 * @author upupup
 * @since 2026-02-23
 */
@Getter
@Setter
@ToString
@TableName("artwork_resource")
public class ArtworkResource implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 资源唯一标识
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 所属作品ID
     */
    @TableField("artwork_id")
    private Long artworkId;

    /**
     * 作品类型（0图片 / 1视频）
     */
    @TableField("type")
    private Byte type;

    /**
     * 图片或视频的具体存储地址
     */
    @TableField("resource_url")
    private String resourceUrl;

    /**
     * 文件SHA-256摘要，用于版权留证和疑似侵权比对
     */
    @TableField("file_hash")
    private String fileHash;

    /**
     * 资源原始宽度
     */
    @TableField("media_width")
    private Integer mediaWidth;

    /**
     * 资源原始高度
     */
    @TableField("media_height")
    private Integer mediaHeight;

    /**
     * 排序序号（多图时的展示顺序）
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 上传时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;
}
