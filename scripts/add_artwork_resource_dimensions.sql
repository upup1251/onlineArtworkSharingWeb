ALTER TABLE artwork_resource
ADD COLUMN media_width INT NULL COMMENT '资源原始宽度' AFTER file_hash,
ADD COLUMN media_height INT NULL COMMENT '资源原始高度' AFTER media_width;
