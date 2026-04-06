-- 线上阅读系统数据库更新脚本
-- 新增：图书内容表（支持在线阅读）

USE reading_system;

-- 创建图书内容表（用于在线阅读）
CREATE TABLE IF NOT EXISTS `book_content` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '章节 ID',
    `book_id` BIGINT NOT NULL COMMENT '图书 ID',
    `chapter_index` INT NOT NULL COMMENT '章节序号',
    `chapter_title` VARCHAR(200) COMMENT '章节标题',
    `content` MEDIUMTEXT COMMENT '章节内容',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    INDEX `idx_book_chapter` (`book_id`, `chapter_index`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图书内容表';
