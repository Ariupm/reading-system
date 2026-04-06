package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.Notification;
import com.reading.system.mapper.NotificationMapper;
import com.reading.system.service.NotificationService;
import com.reading.system.service.UserNotificationSettingsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 通知服务实现类
 */
@Service
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, Notification> implements NotificationService {

    @Autowired
    private UserNotificationSettingsService userNotificationSettingsService;

    @Override
    public Page<Notification> getUserNotifications(Long userId, Integer pageNum, Integer pageSize) {
        QueryWrapper<Notification> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
               .eq("deleted", 0)
               .orderByDesc("create_time");

        Page<Notification> page = new Page<>(pageNum, pageSize);
        return page(page, wrapper);
    }

    @Override
    public long getUnreadCount(Long userId) {
        QueryWrapper<Notification> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
               .eq("is_read", 0)
               .eq("deleted", 0);
        return count(wrapper);
    }

    @Override
    public boolean markAsRead(Long notificationId, Long userId) {
        Notification notification = getById(notificationId);
        if (notification == null || !notification.getUserId().equals(userId)) {
            return false;
        }
        notification.setIsRead(1);
        return updateById(notification);
    }

    @Override
    public boolean markAllAsRead(Long userId) {
        QueryWrapper<Notification> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
               .eq("is_read", 0)
               .eq("deleted", 0);

        Notification update = new Notification();
        update.setIsRead(1);
        return update(update, wrapper);
    }

    @Override
    public boolean deleteNotification(Long notificationId, Long userId) {
        Notification notification = getById(notificationId);
        if (notification == null || !notification.getUserId().equals(userId)) {
            return false;
        }
        notification.setDeleted(1);
        return updateById(notification);
    }

    @Override
    public boolean createNotification(Long userId, String type, String title, String message) {
        // 检查用户是否允许接收该类型的通知
        if (!userNotificationSettingsService.isNotificationAllowed(userId, type)) {
            return false;
        }

        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setIsRead(0);
        notification.setCreateTime(LocalDateTime.now());
        notification.setDeleted(0);
        return save(notification);
    }
}
