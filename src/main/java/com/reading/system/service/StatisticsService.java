package com.reading.system.service;

import java.util.List;
import java.util.Map;

/**
 * 统计服务接口
 */
public interface StatisticsService {

    /**
     * 获取个人统计数据
     */
    Map<String, Object> getUserStatistics(Long userId);

    /**
     * 获取平台统计数据
     */
    Map<String, Object> getPlatformStatistics();

    /**
     * 获取用户增长趋势
     */
    Map<String, Object> getUserTrendData(String period);

    /**
     * 获取图书统计分布
     */
    Map<String, Object> getBookCategoryStats();

    /**
     * 获取阅读统计
     */
    Map<String, Object> getReadingStatistics();

    /**
     * 获取用户阅读统计详情
     */
    Map<String, Object> getUserReadingStats(Long userId);

    /**
     * 获取用户最近阅读记录
     */
    List<Map<String, Object>> getUserRecentReading(Long userId, Integer limit);

    /**
     * 获取用户阅读趋势数据（最近 7 天）
     */
    List<Map<String, Object>> getUserReadingTrend(Long userId);
}
