-- 基于 SpringBoot 的线上阅读系统数据库建表脚本
-- MySQL 8.0+

-- 创建数据库
CREATE DATABASE IF NOT EXISTS reading_system
DEFAULT CHARACTER SET utf8mb4
DEFAULT COLLATE utf8mb4_general_ci;

USE reading_system;

-- ==================== 用户相关表 ====================

-- 用户表
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '用户 ID',
    `username` VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    `password` VARCHAR(255) NOT NULL COMMENT '密码',
    `nickname` VARCHAR(50) COMMENT '昵称',
    `email` VARCHAR(100) COMMENT '邮箱',
    `phone` VARCHAR(20) COMMENT '手机号',
    `avatar` VARCHAR(255) COMMENT '头像 URL',
    `bio` VARCHAR(500) COMMENT '个人简介',
    `role` VARCHAR(20) DEFAULT 'USER' COMMENT '角色：USER/ADMIN',
    `status` INT DEFAULT 1 COMMENT '状态：0-禁用 1-正常',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` INT DEFAULT 0 COMMENT '逻辑删除：0-未删除 1-已删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 登录设备表
DROP TABLE IF EXISTS `user_device`;
CREATE TABLE `user_device` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `device_name` VARCHAR(100) COMMENT '设备名称',
    `device_type` VARCHAR(50) COMMENT '设备类型',
    `ip_address` VARCHAR(50) COMMENT 'IP 地址',
    `location` VARCHAR(100) COMMENT '登录地点',
    `last_login_time` DATETIME COMMENT '最后登录时间',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0,
    INDEX idx_user_id (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户登录设备表';

-- ==================== 图书相关表 ====================

-- 图书表
DROP TABLE IF EXISTS `book`;
CREATE TABLE `book` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `title` VARCHAR(200) NOT NULL COMMENT '书名',
    `author` VARCHAR(100) COMMENT '作者',
    `cover_image` VARCHAR(255) COMMENT '封面图片 URL',
    `description` TEXT COMMENT '简介',
    `category_id` BIGINT COMMENT '分类 ID',
    `file_path` VARCHAR(255) COMMENT '文件路径',
    `file_size` BIGINT COMMENT '文件大小 (字节)',
    `file_type` VARCHAR(20) COMMENT '文件类型：pdf/epub/txt',
    `pages` INT COMMENT '页数',
    `view_count` INT DEFAULT 0 COMMENT '阅读量',
    `download_count` INT DEFAULT 0 COMMENT '下载量',
    `rating` DECIMAL(3,2) DEFAULT 0 COMMENT '评分',
    `rating_count` INT DEFAULT 0 COMMENT '评分人数',
    `status` INT DEFAULT 0 COMMENT '状态：0-待审核 1-已发布 2-已下架 3-审核驳回',
    `uploader_id` BIGINT COMMENT '上传者 ID',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0,
    INDEX idx_category_id (`category_id`),
    INDEX idx_status (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图书表';

-- 图书分类表
DROP TABLE IF EXISTS `book_category`;
CREATE TABLE `book_category` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `name` VARCHAR(50) NOT NULL COMMENT '分类名称',
    `description` VARCHAR(255) COMMENT '分类描述',
    `parent_id` BIGINT DEFAULT 0 COMMENT '父分类 ID',
    `sort_order` INT DEFAULT 0 COMMENT '排序序号',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0,
    INDEX idx_parent_id (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图书分类表';

-- 图书标签表
DROP TABLE IF EXISTS `book_tag`;
CREATE TABLE `book_tag` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `name` VARCHAR(50) NOT NULL UNIQUE COMMENT '标签名称',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图书标签表';

-- 图书标签关联表
DROP TABLE IF EXISTS `book_tag_relation`;
CREATE TABLE `book_tag_relation` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `book_id` BIGINT NOT NULL COMMENT '图书 ID',
    `tag_id` BIGINT NOT NULL COMMENT '标签 ID',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_book_tag (`book_id`, `tag_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图书标签关联表';

-- ==================== 书架相关表 ====================

-- 用户书架表
DROP TABLE IF EXISTS `user_bookshelf`;
CREATE TABLE `user_bookshelf` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `book_id` BIGINT NOT NULL COMMENT '图书 ID',
    `category_id` BIGINT COMMENT '书架分类 ID',
    `status` INT DEFAULT 0 COMMENT '阅读状态：0-想读 1-正在读 2-已读完',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0,
    UNIQUE KEY uk_user_book (`user_id`, `book_id`),
    INDEX idx_user_id (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户书架表';

-- 书架分类表
DROP TABLE IF EXISTS `bookshelf_category`;
CREATE TABLE `bookshelf_category` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `name` VARCHAR(50) NOT NULL COMMENT '分类名称',
    `sort_order` INT DEFAULT 0 COMMENT '排序序号',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0,
    INDEX idx_user_id (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书架分类表';

-- ==================== 阅读相关表 ====================

-- 阅读记录表
DROP TABLE IF EXISTS `reading_record`;
CREATE TABLE `reading_record` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `book_id` BIGINT NOT NULL COMMENT '图书 ID',
    `current_page` INT COMMENT '当前页码',
    `start_time` DATETIME COMMENT '开始阅读时间',
    `progress` DECIMAL(5,2) DEFAULT 0 COMMENT '阅读进度 (%)',
    `last_read_time` DATETIME COMMENT '最后阅读时间',
    `total_read_time` INT DEFAULT 0 COMMENT '总阅读时长 (分钟)',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0,
    INDEX idx_user_id (`user_id`),
    INDEX idx_book_id (`book_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='阅读记录表';

-- 书签表
DROP TABLE IF EXISTS `bookmark`;
CREATE TABLE `bookmark` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `book_id` BIGINT NOT NULL COMMENT '图书 ID',
    `chapter_title` VARCHAR(200) COMMENT '章节标题',
    `page_number` INT COMMENT '页码',
    `position` INT COMMENT '位置',
    `note` VARCHAR(500) COMMENT '备注',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0,
    INDEX idx_user_id (`user_id`),
    INDEX idx_book_id (`book_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书签表';

-- ==================== 评论相关表 ====================

-- 评论表
DROP TABLE IF EXISTS `comment`;
CREATE TABLE `comment` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `book_id` BIGINT NOT NULL COMMENT '图书 ID',
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `parent_id` BIGINT DEFAULT 0 COMMENT '父评论 ID(回复)',
    `content` TEXT COMMENT '评论内容',
    `rating` INT DEFAULT 5 COMMENT '评分 (1-5)',
    `like_count` INT DEFAULT 0 COMMENT '点赞数',
    `status` INT DEFAULT 1 COMMENT '状态：0-待审核 1-已发布 2-已删除',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0,
    INDEX idx_book_id (`book_id`),
    INDEX idx_user_id (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';

-- 评论点赞表
DROP TABLE IF EXISTS `comment_like`;
CREATE TABLE `comment_like` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `comment_id` BIGINT NOT NULL COMMENT '评论 ID',
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_comment_user (`comment_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论点赞表';

-- 评论举报表
DROP TABLE IF EXISTS `comment_report`;
CREATE TABLE `comment_report` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `comment_id` BIGINT NOT NULL COMMENT '评论 ID',
    `user_id` BIGINT NOT NULL COMMENT '举报用户 ID',
    `reason` VARCHAR(500) COMMENT '举报原因',
    `status` INT DEFAULT 0 COMMENT '状态：0-待处理 1-已处理 2-已忽略',
    `handle_result` VARCHAR(500) COMMENT '处理结果',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_comment_id (`comment_id`),
    INDEX idx_status (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论举报表';

-- ==================== 通知相关表 ====================

-- 用户通知表
DROP TABLE IF EXISTS `user_notification`;
CREATE TABLE `user_notification` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `title` VARCHAR(200) COMMENT '通知标题',
    `message` TEXT COMMENT '通知内容',
    `type` VARCHAR(50) COMMENT '类型：system/comment/like',
    `is_read` INT DEFAULT 0 COMMENT '是否已读：0-未读 1-已读',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0,
    INDEX idx_user_id (`user_id`),
    INDEX idx_is_read (`is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户通知表';

-- ==================== 管理员相关表 ====================

-- 管理员表
DROP TABLE IF EXISTS `admin`;
CREATE TABLE `admin` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `username` VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    `password` VARCHAR(255) NOT NULL COMMENT '密码',
    `nickname` VARCHAR(50) COMMENT '昵称',
    `role` VARCHAR(50) DEFAULT 'ADMIN' COMMENT '角色',
    `status` INT DEFAULT 1 COMMENT '状态',
    `last_login_time` DATETIME COMMENT '最后登录时间',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员表';

-- 操作日志表
DROP TABLE IF EXISTS `operation_log`;
CREATE TABLE `operation_log` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `operator_id` BIGINT COMMENT '操作人 ID',
    `operator_name` VARCHAR(50) COMMENT '操作人姓名',
    `operation_type` VARCHAR(50) COMMENT '操作类型',
    `operation_target` VARCHAR(100) COMMENT '操作目标',
    `operation_result` VARCHAR(20) COMMENT '操作结果',
    `ip_address` VARCHAR(50) COMMENT 'IP 地址',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_operator_id (`operator_id`),
    INDEX idx_created_time (`created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

-- ==================== 初始数据 ====================

-- 插入默认管理员账户 (密码：admin123)
INSERT INTO `user` (`username`, `password`, `nickname`, `role`, `status`)
VALUES ('admin', 'admin123', '系统管理员', 'ADMIN', 1);

-- 插入默认图书分类
INSERT INTO `book_category` (`name`, `description`, `parent_id`, `sort_order`) VALUES
('玄幻奇幻', '玄幻、奇幻类小说', 0, 1),
('武侠仙侠', '武侠、仙侠类小说', 0, 2),
('都市言情', '都市、言情类小说', 0, 3),
('历史军事', '历史、军事类小说', 0, 4),
('科幻灵异', '科幻、灵异类小说', 0, 5),
('网游竞技', '网游、竞技类小说', 0, 6),
('女生频道', '女生专属频道', 0, 7),
('出版精品', '出版类精品图书', 0, 8),
('经典文学', '国内外经典文学作品', 0, 9);

-- ==================== 心情笔记相关表 ====================

-- 心情笔记表
DROP TABLE IF EXISTS `note`;
CREATE TABLE `note` (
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

-- 心情笔记点赞表
DROP TABLE IF EXISTS `note_like`;
CREATE TABLE `note_like` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `note_id` BIGINT NOT NULL COMMENT '笔记 ID',
    `user_id` BIGINT NOT NULL COMMENT '用户 ID',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_note_user (`note_id`, `user_id`) COMMENT '防止重复点赞'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='心情笔记点赞表';

-- 心情笔记评论表
DROP TABLE IF EXISTS `note_comment`;
CREATE TABLE `note_comment` (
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
