-- 系统日志表
-- 用于记录系统操作日志和异常日志

USE reading_system;

CREATE TABLE IF NOT EXISTS `system_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '日志 ID',
    `level` VARCHAR(20) NOT NULL COMMENT '日志级别 (INFO/WARNING/ERROR)',
    `module` VARCHAR(50) COMMENT '所属模块',
    `message` TEXT NOT NULL COMMENT '日志内容',
    `operator` VARCHAR(100) COMMENT '操作人',
    `ip` VARCHAR(50) COMMENT '操作 IP',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    INDEX `idx_level` (`level`),
    INDEX `idx_module` (`module`),
    INDEX `idx_created_time` (`created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统日志表';
