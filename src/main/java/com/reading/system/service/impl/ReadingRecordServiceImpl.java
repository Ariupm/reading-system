package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.Book;
import com.reading.system.entity.ReadingRecord;
import com.reading.system.mapper.ReadingRecordMapper;
import com.reading.system.service.BookService;
import com.reading.system.service.ReadingRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * 阅读记录服务实现类
 */
@Service
public class ReadingRecordServiceImpl extends ServiceImpl<ReadingRecordMapper, ReadingRecord> implements ReadingRecordService {

    @Autowired
    private BookService bookService;

    @Override
    public boolean saveReadingProgress(Long userId, Long bookId, Integer currentPage, BigDecimal progress) {
        // 检查图书是否存在且已发布
        Book book = bookService.getById(bookId);
        if (book == null || !book.getStatus().equals(1)) {
            return false;
        }

        // 查询是否已有阅读记录
        ReadingRecord record = getBookReadingRecord(userId, bookId);

        if (record == null) {
            // 创建新的阅读记录
            record = new ReadingRecord();
            record.setUserId(userId);
            record.setBookId(bookId);
            record.setCurrentPage(currentPage);
            record.setProgress(progress);
            record.setLastReadTime(java.time.LocalDateTime.now());
            record.setTotalReadTime(0);
            return this.save(record);
        } else {
            // 更新现有记录
            record.setCurrentPage(currentPage);
            record.setProgress(progress);
            record.setLastReadTime(java.time.LocalDateTime.now());
            return this.updateById(record);
        }
    }

    @Override
    public List<ReadingRecord> getUserReadingRecords(Long userId) {
        QueryWrapper<ReadingRecord> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.eq("deleted", 0);
        wrapper.orderByDesc("last_read_time");

        List<ReadingRecord> records = this.list(wrapper);

        // 填充图书信息
        for (ReadingRecord record : records) {
            Book book = bookService.getById(record.getBookId());
            record.setBook(book);
        }

        return records;
    }

    @Override
    public ReadingRecord getBookReadingRecord(Long userId, Long bookId) {
        QueryWrapper<ReadingRecord> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.eq("book_id", bookId);
        wrapper.eq("deleted", 0);
        return this.getOne(wrapper);
    }

    @Override
    public ReadingRecord getLastReadingRecord(Long userId, Long bookId) {
        QueryWrapper<ReadingRecord> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.eq("book_id", bookId);
        wrapper.eq("deleted", 0);
        wrapper.orderByDesc("last_read_time");
        return this.getOne(wrapper);
    }

    @Override
    public boolean addReadingTime(Long userId, Long bookId, Integer seconds) {
        ReadingRecord record = getBookReadingRecord(userId, bookId);
        if (record != null) {
            int currentTime = record.getTotalReadTime() != null ? record.getTotalReadTime() : 0;
            record.setTotalReadTime(currentTime + seconds);
            record.setLastReadTime(java.time.LocalDateTime.now());
            return this.updateById(record);
        }
        return false;
    }

    @Override
    public com.reading.system.controller.ReadingRecordController.UserReadingStats getUserReadingStats(Long userId) {
        com.reading.system.controller.ReadingRecordController.UserReadingStats stats =
            new com.reading.system.controller.ReadingRecordController.UserReadingStats();

        // 获取用户的所有阅读记录
        List<ReadingRecord> records = getUserReadingRecords(userId);

        stats.setTotalBooks((long) records.size());
        stats.setTotalMinutes(records.stream().mapToLong(ReadingRecord::getTotalReadTime).sum());
        stats.setAverageDailyReading(0.0); // 需要计算每日平均阅读时间
        stats.setLongestReadingSession(0L); // 需要计算最长阅读会话

        return stats;
    }

    @Override
    public com.reading.system.controller.ReadingRecordController.BookReadingStats getBookReadingStats(Long bookId) {
        com.reading.system.controller.ReadingRecordController.BookReadingStats stats =
            new com.reading.system.controller.ReadingRecordController.BookReadingStats();

        // 查询该图书的所有阅读记录
        QueryWrapper<ReadingRecord> wrapper = new QueryWrapper<>();
        wrapper.eq("book_id", bookId);
        wrapper.eq("deleted", 0);

        List<ReadingRecord> records = this.list(wrapper);

        stats.setTotalReaders((long) records.size());
        stats.setTotalReadingTime(records.stream().mapToLong(ReadingRecord::getTotalReadTime).sum());
        stats.setAverageCompletionRate(0.0); // 需要计算平均完成率
        stats.setPeakReadingTime(0L); // 需要计算高峰阅读时间

        return stats;
    }

    @Override
    public java.util.List<com.reading.system.controller.ReadingRecordController.ReadingRanking> getReadingRanking(String period, Integer limit) {
        // 实现阅读排行榜逻辑
        return new java.util.ArrayList<>();
    }

    @Override
    public java.util.Map<String, Object> getReadingTrends(java.time.LocalDateTime startDate, java.time.LocalDateTime endDate, Long userId) {
        // 实现阅读趋势分析
        return new java.util.HashMap<>();
    }

    @Override
    public boolean syncReadingProgress(java.util.List<com.reading.system.controller.ReadingRecordController.ReadingSyncRequest> syncRequests) {
        if (syncRequests == null || syncRequests.isEmpty()) {
            return false;
        }

        try {
            for (com.reading.system.controller.ReadingRecordController.ReadingSyncRequest request : syncRequests) {
                saveReadingProgress(1L, request.getBookId(),
                    request.getCurrentPage() != null ? request.getCurrentPage().intValue() : 0,
                    new BigDecimal(request.getProgress()));
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public Book getBookById(Long bookId) {
        return bookService.getById(bookId);
    }
}
