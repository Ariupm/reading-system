package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.UserNotificationSettings;
import com.reading.system.mapper.UserNotificationSettingsMapper;
import com.reading.system.service.UserNotificationSettingsService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 用户通知设置服务实现
 */
@Service
public class UserNotificationSettingsServiceImpl extends ServiceImpl<UserNotificationSettingsMapper, UserNotificationSettings> implements UserNotificationSettingsService {

    @Override
    public UserNotificationSettings getUserSettings(Long userId) {
        QueryWrapper<UserNotificationSettings> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        UserNotificationSettings settings = this.getOne(wrapper);

        // 如果没有设置，创建默认设置
        if (settings == null) {
            settings = new UserNotificationSettings();
            settings.setUserId(userId);
            settings.setEnableLikeNotice(1); // 默认开启
            settings.setEnableCommentReplyNotice(1); // 默认开启
            settings.setEnableSystemNotice(1); // 默认开启
            settings.setEnableBookRecommendNotice(1); // 默认开启
            settings.setCreateTime(LocalDateTime.now());
            settings.setUpdateTime(LocalDateTime.now());
            this.save(settings);
        }

        return settings;
    }

    @Override
    public boolean updateSettings(Long userId, UserNotificationSettings settings) {
        QueryWrapper<UserNotificationSettings> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        UserNotificationSettings existing = this.getOne(wrapper);

        if (existing != null) {
            // 更新现有设置
            existing.setEnableLikeNotice(settings.getEnableLikeNotice());
            existing.setEnableCommentReplyNotice(settings.getEnableCommentReplyNotice());
            existing.setEnableSystemNotice(settings.getEnableSystemNotice());
            existing.setEnableBookRecommendNotice(settings.getEnableBookRecommendNotice());
            existing.setUpdateTime(LocalDateTime.now());
            return this.updateById(existing);
        } else {
            // 创建新设置
            settings.setUserId(userId);
            settings.setCreateTime(LocalDateTime.now());
            settings.setUpdateTime(LocalDateTime.now());
            return this.save(settings);
        }
    }

    @Override
    public boolean isNotificationAllowed(Long userId, String type) {
        UserNotificationSettings settings = getUserSettings(userId);
        if (settings == null) {
            return true; // 默认允许
        }

        // 根据通知类型检查设置
        switch (type) {
            case "like":
                return settings.getEnableLikeNotice() == 1;
            case "comment":
                return settings.getEnableCommentReplyNotice() == 1;
            case "system":
                return settings.getEnableSystemNotice() == 1;
            case "book_recommend":
                return settings.getEnableBookRecommendNotice() == 1;
            default:
                return true;
        }
    }
}
