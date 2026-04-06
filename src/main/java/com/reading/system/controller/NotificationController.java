package com.reading.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.reading.system.common.Result;
import com.reading.system.entity.Notification;
import com.reading.system.service.NotificationService;
import com.reading.system.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * 通知管理控制器
 */
@RestController
@RequestMapping("/notifications")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private HttpServletRequest request;

    /**
     * 从 JWT token 中获取当前用户 ID
     */
    private Long getCurrentUserId() {
        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            String token = authorizationHeader.substring(7);
            try {
                return jwtUtil.getUserIdFromToken(token);
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    /**
     * 获取用户的通知列表
     */
    @GetMapping
    public Result<Page<Notification>> getNotifications(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {

        Long userId = getCurrentUserId();
        if (userId == null) {
            return Result.error("未登录");
        }

        Page<Notification> page = notificationService.getUserNotifications(userId, pageNum, pageSize);
        return Result.success(page);
    }

    /**
     * 获取未读通知数量
     */
    @GetMapping("/unread-count")
    public Result<Long> getUnreadCount() {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return Result.error("未登录");
        }

        long count = notificationService.getUnreadCount(userId);
        return Result.success(count);
    }

    /**
     * 标记通知为已读
     */
    @PutMapping("/{id}/read")
    public Result<String> markAsRead(@PathVariable Long id) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return Result.error("未登录");
        }

        boolean success = notificationService.markAsRead(id, userId);
        if (success) {
            return Result.success("已标记为已读");
        }
        return Result.error("操作失败");
    }

    /**
     * 标记所有通知为已读
     */
    @PutMapping("/read-all")
    public Result<String> markAllAsRead() {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return Result.error("未登录");
        }

        boolean success = notificationService.markAllAsRead(userId);
        if (success) {
            return Result.success("已标记所有通知为已读");
        }
        return Result.error("操作失败");
    }

    /**
     * 删除通知
     */
    @DeleteMapping("/{id}")
    public Result<String> deleteNotification(@PathVariable Long id) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return Result.error("未登录");
        }

        boolean success = notificationService.deleteNotification(id, userId);
        if (success) {
            return Result.success("删除成功");
        }
        return Result.error("操作失败");
    }

    /**
     * 创建通知（内部使用或测试）
     */
    @PostMapping
    public Result<String> createNotification(@RequestBody Map<String, Object> params) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            return Result.error("未登录");
        }

        String type = (String) params.get("type");
        String title = (String) params.get("title");
        String message = (String) params.get("message");

        if (type == null || title == null || message == null) {
            return Result.error("参数错误");
        }

        boolean success = notificationService.createNotification(userId, type, title, message);
        if (success) {
            return Result.success("通知创建成功");
        }
        return Result.error("创建失败");
    }
}
