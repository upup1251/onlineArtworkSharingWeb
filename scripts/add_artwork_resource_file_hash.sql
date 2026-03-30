ALTER TABLE artwork_resource
ADD COLUMN file_hash CHAR(64) NULL
COMMENT '资源文件SHA-256摘要，用于版权留证和疑似侵权比对'
AFTER resource_url;
