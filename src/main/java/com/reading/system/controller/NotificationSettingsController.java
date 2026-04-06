package com.reading.system.controller;

import com.reading.system.common.Result;
import com.reading.system.entity.UserNotificationSettings;
import com.reading.system.service.UserNotificationSettingsService;
import com.reading.system.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户通知设置控制器
 */
@RestController
@RequestMapping("/notification-settings")
@CrossOrigin
public class NotificationSettingsController {

    @Autowired
    private UserNotificationSettingsService userNotificationSettingsService;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 获取用户通知设置
     */
    @GetMapping
    public Result<UserNotificationSettings> getSettings(HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        UserNotificationSettings settings = userNotificationSettingsService.getUserSettings(userId);
        return Result.success(settings);
    }

    /**
     * 更新用户通知设置
     */
    @PutMapping
    public Result<String> updateSettings(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        UserNotificationSettings settings = new UserNotificationSettings();
        settings.setUserId(userId);

        if (params.containsKey("enableLikeNotice")) {
            settings.setEnableLikeNotice(params.get("enableLikeNotice") instanceof Boolean
                    ? ((Boolean) params.get("enableLikeNotice")) ? 1 : 0
                    : Integer.parseInt(params.get("enableLikeNotice").toString()));
        }
        if (params.containsKey("enableCommentReplyNotice")) {
            settings.setEnableCommentReplyNotice(params.get("enableCommentReplyNotice") instanceof Boolean
                    ? ((Boolean) params.get("enableCommentReplyNotice")) ? 1 : 0
                    : Integer.parseInt(params.get("enableCommentReplyNotice").toString()));
        }
        if (params.containsKey("enableSystemNotice")) {
            settings.setEnableSystemNotice(params.get("enableSystemNotice") instanceof Boolean
                    ? ((Boolean) params.get("enableSystemNotice")) ? 1 : 0
                    : Integer.parseInt(params.get("enableSystemNotice").toString()));
        }
        if (params.containsKey("enableBookRecommendNotice")) {
            settings.setEnableBookRecommendNotice(params.get("enableBookRecommendNotice") instanceof Boolean
                    ? ((Boolean) params.get("enableBookRecommendNotice")) ? 1 : 0
                    : Integer.parseInt(params.get("enableBookRecommendNotice").toString()));
        }

        boolean success = userNotificationSettingsService.updateSettings(userId, settings);
        return success ? Result.success("设置已保存") : Result.error("保存失败");
    }

    private Long getUserIdFromToken(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        if (token == null || token.isEmpty()) {
            return null;
        }
        try {
            return jwtUtil.getUserIdFromToken(token);
        } catch (Exception e) {
            return null;
        }
    }
}
