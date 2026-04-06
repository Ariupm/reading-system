package com.reading.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户通知设置实体
 */
@Data
@TableName("user_notification_settings")
public class UserNotificationSettings {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 用户 ID
     */
    private Long userId;

    /**
     * 是否开启点赞通知 0-关闭 1-开启
     */
    private Integer enableLikeNotice;

    /**
     * 是否开启评论回复通知 0-关闭 1-开启
     */
    private Integer enableCommentReplyNotice;

    /**
     * 是否开启系统通知 0-关闭 1-开启
     */
    private Integer enableSystemNotice;

    /**
     * 是否开启新书推荐通知 0-关闭 1-开启
     */
    private Integer enableBookRecommendNotice;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
