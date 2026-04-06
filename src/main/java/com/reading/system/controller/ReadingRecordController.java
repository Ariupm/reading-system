package com.reading.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.reading.system.common.Result;
import com.reading.system.entity.Book;
import com.reading.system.entity.ReadingRecord;
import com.reading.system.service.ReadingRecordService;
import com.reading.system.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 阅读记录管理控制器
 */
@RestController
@RequestMapping("/reading-records")
public class ReadingRecordController {

    @Autowired
    private ReadingRecordService readingRecordService;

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
     * 获取用户的阅读记录列表
     */
    @GetMapping
    public Result<Page<ReadingRecord>> getUserReadingRecords(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long bookId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDateTime endTime) {
        
        Page<ReadingRecord> page = new Page<>(pageNum, pageSize);
        QueryWrapper<ReadingRecord> queryWrapper = new QueryWrapper<>();
        
        // 如果没有指定用户ID，从当前登录用户获取
        if (userId == null) {
            // 这里应该从JWT token中获取当前用户ID
            userId = getCurrentUserId();
        }
        
        if (userId != null) {
            queryWrapper.eq("user_id", userId);
        }
        
        if (bookId != null) {
            queryWrapper.eq("book_id", bookId);
        }
        
        if (startTime != null) {
            queryWrapper.ge("create_time", startTime);
        }
        
        if (endTime != null) {
            queryWrapper.le("create_time", endTime);
        }
        
        queryWrapper.orderByDesc("last_read_time");

        Page<ReadingRecord> result = readingRecordService.page(page, queryWrapper);

        // 填充图书信息
        for (ReadingRecord record : result.getRecords()) {
            if (record.getBookId() != null) {
                Book book = readingRecordService.getBookById(record.getBookId());
                record.setBook(book);
            }
        }

        return Result.success(result);
    }

    /**
     * 获取上次阅读记录（继续阅读）
     */
    @GetMapping("/last/{bookId}")
    public Result<ReadingRecord> getLastReadingRecord(@PathVariable Long bookId, @RequestParam Long userId) {
        if (userId == null) {
            return Result.error("用户 ID 不能为空");
        }

        ReadingRecord record = readingRecordService.getLastReadingRecord(userId, bookId);
        return record != null ? Result.success(record) : Result.error("暂无阅读记录");
    }

    /**
     * 增加阅读时间
     */
    @PostMapping("/add-time")
    public Result<String> addReadingTime(@RequestBody Map<String, Object> params) {
        Object userIdObj = params.get("userId");
        Object bookIdObj = params.get("bookId");
        Object secondsObj = params.get("seconds");

        if (userIdObj == null || bookIdObj == null || secondsObj == null) {
            return Result.error("参数错误");
        }

        Long userId = userIdObj instanceof Integer ? ((Integer) userIdObj).longValue() : (Long) userIdObj;
        Long bookId = bookIdObj instanceof Integer ? ((Integer) bookIdObj).longValue() : (Long) bookIdObj;
        Integer seconds = (Integer) secondsObj;

        boolean success = readingRecordService.addReadingTime(userId, bookId, seconds);
        if (success) {
            return Result.success("阅读时间已更新");
        }
        return Result.error("更新失败");
    }

    /**
     * 创建或更新阅读记录
     */
    @PostMapping
    public Result<String> saveReadingRecord(@RequestBody ReadingRecord record) {
        // 验证必要字段
        if (record.getUserId() == null || record.getBookId() == null) {
            return Result.error("用户ID和图书ID不能为空");
        }
        
        // 检查是否已存在该用户和图书的阅读记录
        QueryWrapper<ReadingRecord> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", record.getUserId())
               .eq("book_id", record.getBookId())
               .last("LIMIT 1");
        ReadingRecord existingRecord = readingRecordService.getOne(wrapper);

        if (existingRecord != null) {
            // 更新现有记录
            existingRecord.setCurrentPage(record.getCurrentPage());
            existingRecord.setProgress(record.getProgress());
            existingRecord.setLastReadTime(record.getLastReadTime() != null ?
                record.getLastReadTime() : LocalDateTime.now());
            if (record.getTotalReadTime() != null) {
                existingRecord.setTotalReadTime(record.getTotalReadTime());
            }
            readingRecordService.updateById(existingRecord);
        } else {
            // 创建新记录
            if (record.getStartTime() == null) {
                record.setStartTime(LocalDateTime.now());
            }
            if (record.getLastReadTime() == null) {
                record.setLastReadTime(LocalDateTime.now());
            }
            if (record.getProgress() == null) {
                record.setProgress(new java.math.BigDecimal("0"));
            }
            readingRecordService.save(record);
        }

        return Result.success("阅读记录保存成功");
    }

    /**
     * 更新阅读记录
     */
    @PutMapping("/{id}")
    public Result<String> updateReadingRecord(@PathVariable Long id, @RequestBody ReadingRecord record) {
        ReadingRecord existingRecord = readingRecordService.getById(id);
        if (existingRecord == null) {
            return Result.error("阅读记录不存在");
        }
        
        // 只允许更新自己的记录（除非是管理员）
        // if (!existingRecord.getUserId().equals(getCurrentUserId()) && !isAdmin()) {
        //     return Result.error("无权限操作");
        // }
        
        record.setId(id);
        if (readingRecordService.updateById(record)) {
            return Result.success("阅读记录更新成功");
        }
        return Result.error("阅读记录更新失败");
    }

    /**
     * 删除阅读记录
     */
    @DeleteMapping("/{id}")
    public Result<String> deleteReadingRecord(@PathVariable Long id) {
        ReadingRecord record = readingRecordService.getById(id);
        if (record == null) {
            return Result.error("阅读记录不存在");
        }
        
        // 只允许删除自己的记录（除非是管理员）
        // if (!record.getUserId().equals(getCurrentUserId()) && !isAdmin()) {
        //     return Result.error("无权限操作");
        // }
        
        if (readingRecordService.removeById(id)) {
            return Result.success("阅读记录删除成功");
        }
        return Result.error("阅读记录删除失败");
    }

    /**
     * 获取用户阅读统计
     */
    @GetMapping("/stats/user/{userId}")
    public Result<UserReadingStats> getUserReadingStats(@PathVariable Long userId) {
        UserReadingStats stats = readingRecordService.getUserReadingStats(userId);
        return Result.success(stats);
    }

    /**
     * 获取图书阅读统计
     */
    @GetMapping("/stats/book/{bookId}")
    public Result<BookReadingStats> getBookReadingStats(@PathVariable Long bookId) {
        BookReadingStats stats = readingRecordService.getBookReadingStats(bookId);
        return Result.success(stats);
    }

    /**
     * 获取阅读排行榜
     */
    @GetMapping("/ranking")
    public Result<List<ReadingRanking>> getReadingRanking(
            @RequestParam(defaultValue = "week") String period,
            @RequestParam(defaultValue = "10") Integer limit) {
        
        List<ReadingRanking> ranking = readingRecordService.getReadingRanking(period, limit);
        return Result.success(ranking);
    }

    /**
     * 获取阅读趋势数据
     */
    @GetMapping("/trends")
    public Result<Map<String, Object>> getReadingTrends(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDateTime startDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDateTime endDate,
            @RequestParam(required = false) Long userId) {
        
        Map<String, Object> trends = readingRecordService.getReadingTrends(startDate, endDate, userId);
        return Result.success(trends);
    }

    /**
     * 批量同步阅读进度
     */
    @PostMapping("/sync")
    public Result<String> syncReadingProgress(@RequestBody List<ReadingSyncRequest> syncRequests) {
        if (syncRequests == null || syncRequests.isEmpty()) {
            return Result.error("同步数据不能为空");
        }
        
        boolean success = readingRecordService.syncReadingProgress(syncRequests);
        if (success) {
            return Result.success("阅读进度同步成功");
        }
        return Result.error("阅读进度同步失败");
    }

    /**
     * 用户阅读统计实体类
     */
    public static class UserReadingStats {
        private Long totalBooks;
        private Long totalMinutes;
        private Double averageDailyReading;
        private Long longestReadingSession;
        private List<ReadingDistribution> readingDistribution;

        // getters and setters
        public Long getTotalBooks() { return totalBooks; }
        public void setTotalBooks(Long totalBooks) { this.totalBooks = totalBooks; }
        public Long getTotalMinutes() { return totalMinutes; }
        public void setTotalMinutes(Long totalMinutes) { this.totalMinutes = totalMinutes; }
        public Double getAverageDailyReading() { return averageDailyReading; }
        public void setAverageDailyReading(Double averageDailyReading) { this.averageDailyReading = averageDailyReading; }
        public Long getLongestReadingSession() { return longestReadingSession; }
        public void setLongestReadingSession(Long longestReadingSession) { this.longestReadingSession = longestReadingSession; }
        public List<ReadingDistribution> getReadingDistribution() { return readingDistribution; }
        public void setReadingDistribution(List<ReadingDistribution> readingDistribution) { this.readingDistribution = readingDistribution; }
    }

    /**
     * 图书阅读统计实体类
     */
    public static class BookReadingStats {
        private Long totalReaders;
        private Long totalReadingTime;
        private Double averageCompletionRate;
        private Long peakReadingTime;
        private List<DailyReadingStats> dailyStats;

        // getters and setters
        public Long getTotalReaders() { return totalReaders; }
        public void setTotalReaders(Long totalReaders) { this.totalReaders = totalReaders; }
        public Long getTotalReadingTime() { return totalReadingTime; }
        public void setTotalReadingTime(Long totalReadingTime) { this.totalReadingTime = totalReadingTime; }
        public Double getAverageCompletionRate() { return averageCompletionRate; }
        public void setAverageCompletionRate(Double averageCompletionRate) { this.averageCompletionRate = averageCompletionRate; }
        public Long getPeakReadingTime() { return peakReadingTime; }
        public void setPeakReadingTime(Long peakReadingTime) { this.peakReadingTime = peakReadingTime; }
        public List<DailyReadingStats> getDailyStats() { return dailyStats; }
        public void setDailyStats(List<DailyReadingStats> dailyStats) { this.dailyStats = dailyStats; }
    }

    /**
     * 阅读排行榜实体类
     */
    public static class ReadingRanking {
        private Long userId;
        private String username;
        private String nickname;
        private Long readingTime;
        private Long booksRead;
        private Integer rank;

        // getters and setters
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getNickname() { return nickname; }
        public void setNickname(String nickname) { this.nickname = nickname; }
        public Long getReadingTime() { return readingTime; }
        public void setReadingTime(Long readingTime) { this.readingTime = readingTime; }
        public Long getBooksRead() { return booksRead; }
        public void setBooksRead(Long booksRead) { this.booksRead = booksRead; }
        public Integer getRank() { return rank; }
        public void setRank(Integer rank) { this.rank = rank; }
    }

    /**
     * 阅读分布统计实体类
     */
    public static class ReadingDistribution {
        private String timePeriod;
        private Long minutes;
        private Long sessions;

        // getters and setters
        public String getTimePeriod() { return timePeriod; }
        public void setTimePeriod(String timePeriod) { this.timePeriod = timePeriod; }
        public Long getMinutes() { return minutes; }
        public void setMinutes(Long minutes) { this.minutes = minutes; }
        public Long getSessions() { return sessions; }
        public void setSessions(Long sessions) { this.sessions = sessions; }
    }

    /**
     * 日常阅读统计实体类
     */
    public static class DailyReadingStats {
        private String date;
        private Long readers;
        private Long totalTime;

        // getters and setters
        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }
        public Long getReaders() { return readers; }
        public void setReaders(Long readers) { this.readers = readers; }
        public Long getTotalTime() { return totalTime; }
        public void setTotalTime(Long totalTime) { this.totalTime = totalTime; }
    }

    /**
     * 阅读进度同步请求实体类
     */
    public static class ReadingSyncRequest {
        private Long bookId;
        private Integer progress;
        private Long currentPage;
        private String currentChapter;

        // getters and setters
        public Long getBookId() { return bookId; }
        public void setBookId(Long bookId) { this.bookId = bookId; }
        public Integer getProgress() { return progress; }
        public void setProgress(Integer progress) { this.progress = progress; }
        public Long getCurrentPage() { return currentPage; }
        public void setCurrentPage(Long currentPage) { this.currentPage = currentPage; }
        public String getCurrentChapter() { return currentChapter; }
        public void setCurrentChapter(String currentChapter) { this.currentChapter = currentChapter; }
    }
}