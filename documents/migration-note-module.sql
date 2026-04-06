-- 心情笔记模块 - 数据库变更脚本
-- 执行时间：2026-04-03

USE reading_system;

-- 1. book 表新增字段
ALTER TABLE `book`
ADD COLUMN `is_draft` TINYINT DEFAULT 0 COMMENT '是否草稿：0-正式 1-草稿' AFTER `status`,
ADD COLUMN `reject_reason` VARCHAR(500) COMMENT '拒绝原因' AFTER `is_draft`;

-- 2. book_content 表新增字段（如果已存在则跳过）
-- 注意：如果表已存在，使用 ALTER TABLE 添加字段
ALTER TABLE `book_content`
ADD COLUMN `word_count` INT DEFAULT 0 COMMENT '字数' AFTER `content`,
ADD COLUMN `status` TINYINT DEFAULT 0 COMMENT '状态：0-待审核 1-已通过 2-已拒绝' AFTER `word_count`;

ALTER TABLE `book_content`
ADD UNIQUE KEY `uk_book_chapter` (`book_id`, `chapter_index`);

ALTER TABLE `book_content`
ADD INDEX `idx_status` (`status`);

-- 3. 创建心情笔记相关表（如果不存在）
CREATE TABLE IF NOT EXISTS `note` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '笔记 ID',
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `title` VARCHAR(200) COMMENT '标题',
    `content` TEXT COMMENT '内容 (富文本 HTML)',
    `tags` VARCHAR(500) COMMENT '标签 (逗号分隔)',
    `is_public` TINYINT DEFAULT 0 COMMENT '是否公开：0-私密 1-公开',
    `status` TINYINT DEFAULT 1 COMMENT '状态：0-草稿 1-发布 2-删除',
    `view_count` INT DEFAULT 0 COMMENT '浏览数',
    `like_count` INT DEFAULT 0 COMMENT '点赞数',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_user_id (`user_id`),
    INDEX idx_is_public (`is_public`),
    INDEX idx_status (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='心情笔记表';

CREATE TABLE IF NOT EXISTS `note_like` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `note_id` BIGINT NOT NULL COMMENT '笔记 ID',
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_note_user` (`note_id`, `user_id`) COMMENT '防止重复点赞'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='心情笔记点赞表';

CREATE TABLE IF NOT EXISTS `note_comment` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `note_id` BIGINT NOT NULL COMMENT '笔记 ID',
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `parent_id` BIGINT DEFAULT 0 COMMENT '父评论 ID(回复)',
    `content` TEXT COMMENT '评论内容',
    `like_count` INT DEFAULT 0 COMMENT '点赞数',
    `status` TINYINT DEFAULT 1 COMMENT '状态：0-删除 1-正常',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_note_id (`note_id`),
    INDEX idx_user_id (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='心情笔记评论表';
