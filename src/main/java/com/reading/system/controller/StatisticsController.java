package com.reading.system.controller;

import com.reading.system.common.Result;
import com.reading.system.service.StatisticsService;
import com.reading.system.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * 统计控制器
 */
@RestController
@RequestMapping("/statistics")
@CrossOrigin
public class StatisticsController {

    @Autowired
    private StatisticsService statisticsService;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 获取个人统计数据
     */
    @GetMapping("/user")
    public Result<Map<String, Object>> getUserStats(HttpServletRequest httpRequest) {
        try {
            Long userId = getUserIdFromRequest(httpRequest);
            if (userId == null) {
                return Result.error("未登录");
            }

            Map<String, Object> stats = statisticsService.getUserStatistics(userId);
            return Result.success(stats);
        } catch (Exception e) {
            return Result.error("获取失败：" + e.getMessage());
        }
    }

    /**
     * 获取平台统计数据
     */
    @GetMapping("/platform")
    public Result<Map<String, Object>> getPlatformStats() {
        try {
            Map<String, Object> stats = statisticsService.getPlatformStatistics();
            return Result.success(stats);
        } catch (Exception e) {
            return Result.error("获取失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户增长趋势
     */
    @GetMapping("/user/trend")
    public Result<Map<String, Object>> getUserTrendData(
            @RequestParam(defaultValue = "week") String period) {
        try {
            Map<String, Object> data = statisticsService.getUserTrendData(period);
            return Result.success(data);
        } catch (Exception e) {
            return Result.error("获取失败：" + e.getMessage());
        }
    }

    /**
     * 获取图书分类统计
     */
    @GetMapping("/book/category")
    public Result<Map<String, Object>> getBookCategoryStats() {
        try {
            Map<String, Object> data = statisticsService.getBookCategoryStats();
            return Result.success(data);
        } catch (Exception e) {
            return Result.error("获取失败：" + e.getMessage());
        }
    }

    /**
     * 获取阅读统计
     */
    @GetMapping("/reading")
    public Result<Map<String, Object>> getReadingStats() {
        try {
            Map<String, Object> data = statisticsService.getReadingStatistics();
            return Result.success(data);
        } catch (Exception e) {
            return Result.error("获取失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户阅读统计详情
     */
    @GetMapping("/user/reading")
    public Result<Map<String, Object>> getUserReadingStats(HttpServletRequest httpRequest) {
        try {
            Long userId = getUserIdFromRequest(httpRequest);
            if (userId == null) {
                return Result.error("未登录");
            }
            Map<String, Object> data = statisticsService.getUserReadingStats(userId);
            return Result.success(data);
        } catch (Exception e) {
            return Result.error("获取失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户最近阅读记录
     */
    @GetMapping("/user/recent-reading")
    public Result<List<Map<String, Object>>> getUserRecentReading(
            HttpServletRequest httpRequest,
            @RequestParam(defaultValue = "10") Integer limit) {
        try {
            Long userId = getUserIdFromRequest(httpRequest);
            if (userId == null) {
                return Result.error("未登录");
            }
            List<Map<String, Object>> data = statisticsService.getUserRecentReading(userId, limit);
            return Result.success(data);
        } catch (Exception e) {
            return Result.error("获取失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户阅读趋势数据（最近 7 天）
     */
    @GetMapping("/user/reading-trend")
    public Result<List<Map<String, Object>>> getUserReadingTrend(HttpServletRequest httpRequest) {
        try {
            Long userId = getUserIdFromRequest(httpRequest);
            if (userId == null) {
                return Result.error("未登录");
            }
            List<Map<String, Object>> data = statisticsService.getUserReadingTrend(userId);
            return Result.success(data);
        } catch (Exception e) {
            return Result.error("获取失败：" + e.getMessage());
        }
    }

    /**
     * 从请求中获取用户 ID
     */
    private Long getUserIdFromRequest(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            return jwtUtil.getUserIdFromToken(token);
        }
        return null;
    }
}
