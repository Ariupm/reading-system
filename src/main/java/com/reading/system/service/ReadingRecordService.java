package com.reading.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.reading.system.entity.ReadingRecord;
import com.reading.system.controller.ReadingRecordController;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 阅读记录服务接口
 */
public interface ReadingRecordService extends IService<ReadingRecord> {

    /**
     * 保存阅读进度
     */
    boolean saveReadingProgress(Long userId, Long bookId, Integer currentPage, BigDecimal progress);

    /**
     * 获取用户的阅读记录
     */
    List<ReadingRecord> getUserReadingRecords(Long userId);

    /**
     * 获取指定图书的阅读记录
     */
    ReadingRecord getBookReadingRecord(Long userId, Long bookId);

    /**
     * 获取上次阅读记录（继续阅读）
     */
    ReadingRecord getLastReadingRecord(Long userId, Long bookId);

    /**
     * 增加阅读时间
     */
    boolean addReadingTime(Long userId, Long bookId, Integer seconds);

    /**
     * 获取用户阅读统计
     */
    ReadingRecordController.UserReadingStats getUserReadingStats(Long userId);

    /**
     * 获取图书阅读统计
     */
    ReadingRecordController.BookReadingStats getBookReadingStats(Long bookId);

    /**
     * 获取阅读排行榜
     */
    List<ReadingRecordController.ReadingRanking> getReadingRanking(String period, Integer limit);

    /**
     * 获取阅读趋势数据
     */
    Map<String, Object> getReadingTrends(LocalDateTime startDate, LocalDateTime endDate, Long userId);

    /**
     * 批量同步阅读进度
     */
    boolean syncReadingProgress(List<ReadingRecordController.ReadingSyncRequest> syncRequests);

    /**
     * 获取图书信息
     */
    com.reading.system.entity.Book getBookById(Long bookId);
}
