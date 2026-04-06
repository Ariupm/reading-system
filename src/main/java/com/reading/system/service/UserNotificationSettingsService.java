package com.reading.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.reading.system.entity.UserNotificationSettings;

/**
 * 用户通知设置服务接口
 */
public interface UserNotificationSettingsService extends IService<UserNotificationSettings> {

    /**
     * 获取用户通知设置
     */
    UserNotificationSettings getUserSettings(Long userId);

    /**
     * 更新用户通知设置
     */
    boolean updateSettings(Long userId, UserNotificationSettings settings);

    /**
     * 检查是否允许发送某种类型的通知
     */
    boolean isNotificationAllowed(Long userId, String type);
}
