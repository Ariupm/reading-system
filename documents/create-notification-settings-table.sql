-- 用户通知设置表
CREATE TABLE IF NOT EXISTS `user_notification_settings` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  `user_id` bigint NOT NULL COMMENT '用户 ID',
  `enable_like_notice` tinyint DEFAULT '1' COMMENT '是否开启点赞通知 0-关闭 1-开启',
  `enable_comment_reply_notice` tinyint DEFAULT '1' COMMENT '是否开启评论回复通知 0-关闭 1-开启',
  `enable_system_notice` tinyint DEFAULT '1' COMMENT '是否开启系统通知 0-关闭 1-开启',
  `enable_book_recommend_notice` tinyint DEFAULT '1' COMMENT '是否开启新书推荐通知 0-关闭 1-开启',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户通知设置表';
