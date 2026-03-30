ALTER TABLE report
ADD COLUMN evidence_info VARCHAR(500) NULL COMMENT '侵权举报时的权属说明或证据线索' AFTER content,
ADD COLUMN process_remark VARCHAR(255) NULL COMMENT '管理员处理备注' AFTER admin_id,
ADD COLUMN processed_time DATETIME NULL COMMENT '举报处理时间' AFTER process_remark;
