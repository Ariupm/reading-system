-- 评论表结构更新
-- 添加 note_id 和 reply_count 字段以支持笔记评论和回复统计

USE reading_system;

-- 添加 note_id 字段（用于笔记评论）
ALTER TABLE `comment`
ADD COLUMN `note_id` BIGINT DEFAULT NULL COMMENT '笔记 ID（笔记评论）' AFTER `book_id`;

-- 添加 reply_count 字段（回复数量）
ALTER TABLE `comment`
ADD COLUMN `reply_count` INT DEFAULT 0 COMMENT '回复数量' AFTER `like_count`;

-- 添加索引
ALTER TABLE `comment`
ADD INDEX `idx_note_id` (`note_id`);

-- 更新 status 字段注释，明确状态含义
ALTER TABLE `comment`
MODIFY COLUMN `status` INT DEFAULT 1 COMMENT '状态：0-待审核 1-已发布 2-已删除';
