ALTER TABLE artwork
ADD COLUMN copyright_type TINYINT NOT NULL DEFAULT 0
COMMENT '版权声明（0原创 / 1二创或临摹 / 2授权转载 / 3禁止商用）'
AFTER visibility;
