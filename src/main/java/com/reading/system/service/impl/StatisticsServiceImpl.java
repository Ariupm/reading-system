package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.reading.system.entity.*;
import com.reading.system.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 统计服务实现类
 */
@Service
public class StatisticsServiceImpl implements StatisticsService {

    @Autowired
    private UserService userService;

    @Autowired
    private BookService bookService;

    @Autowired
    private CommentService commentService;

    @Autowired
    private BookmarkService bookmarkService;

    @Autowired
    private UserBookshelfService userBookshelfService;

    @Autowired
    private ReadingRecordService readingRecordService;

    @Autowired
    private BookCategoryService bookCategoryService;

    @Autowired
    private UserDeviceService userDeviceService;

    @Override
    public Map<String, Object> getUserStatistics(Long userId) {
        Map<String, Object> stats = new HashMap<>();

        // 已读书籍数（阅读进度 100% 或已读完）
        QueryWrapper<ReadingRecord> recordWrapper = new QueryWrapper<>();
        recordWrapper.eq("user_id", userId).ge("progress", 100);
        int booksRead = Math.toIntExact(readingRecordService.count(recordWrapper));

        // 发表评论数
        QueryWrapper<Comment> commentWrapper = new QueryWrapper<>();
        commentWrapper.eq("user_id", userId);
        int commentsCount = Math.toIntExact(commentService.count(commentWrapper));

        // 书签数量
        int bookmarksCount = bookmarkService.getUserBookmarkCount(userId);

        // 书架图书数
        QueryWrapper<UserBookshelf> shelfWrapper = new QueryWrapper<>();
        shelfWrapper.eq("user_id", userId);
        int shelfCount = Math.toIntExact(userBookshelfService.count(shelfWrapper));

        // 阅读时长（分钟）- 从阅读记录计算
        List<ReadingRecord> records = readingRecordService.list(recordWrapper);
        long totalMinutes = records.stream()
                .filter(r -> r.getTotalReadTime() != null)
                .mapToLong(r -> r.getTotalReadTime() / 60) // 秒转分钟
                .sum();

        stats.put("booksRead", booksRead);
        stats.put("comments", commentsCount);
        stats.put("bookmarks", bookmarksCount);
        stats.put("shelfCount", shelfCount);
        stats.put("totalMinutes", totalMinutes);

        return stats;
    }

    @Override
    public Map<String, Object> getPlatformStatistics() {
        Map<String, Object> stats = new HashMap<>();

        try {
            // 用户统计
            long totalUsers = userService.count();
            QueryWrapper<User> todayUserWrapper = new QueryWrapper<>();
            todayUserWrapper.ge("created_time", LocalDateTime.now().toLocalDate().atStartOfDay());
            long todayNewUsers = userService.count(todayUserWrapper);

            QueryWrapper<User> activeUserWrapper = new QueryWrapper<>();
            activeUserWrapper.eq("status", 1);
            long activeUsers = userService.count(activeUserWrapper);

            stats.put("totalUsers", totalUsers);
            stats.put("todayNewUsers", todayNewUsers);
            stats.put("activeUsers", activeUsers);

            // 计算用户留存率（次日留存）
            double retentionRate = calculateUserRetentionRate();
            // 计算用户增长率（对比上周）
            double userGrowthRate = calculateUserGrowthRate();

            stats.put("retentionRate", retentionRate);
            stats.put("userGrowthRate", userGrowthRate);

            // 活跃用户增长率（对比上周）
            double activeUserRate = calculateActiveUserGrowthRate();
            stats.put("activeUserRate", activeUserRate);

            // 上周新增用户（用于计算今日新增增长率）
            long lastWeekNewUsers = getLastWeekNewUsers();
            stats.put("lastWeekNewUsers", lastWeekNewUsers);

            // 图书统计
            QueryWrapper<Book> bookWrapper = new QueryWrapper<>();
            bookWrapper.eq("status", 1); // 已发布
            long totalBooks = bookService.count(bookWrapper);

            QueryWrapper<Book> todayBookWrapper = new QueryWrapper<>();
            todayBookWrapper.ge("created_time", LocalDateTime.now().toLocalDate().atStartOfDay());
            long todayNewBooks = bookService.count(todayBookWrapper);

            // 本月新增图书
            QueryWrapper<Book> monthBookWrapper = new QueryWrapper<>();
            monthBookWrapper.ge("created_time", LocalDateTime.now().toLocalDate().withDayOfMonth(1).atStartOfDay());
            long monthlyNewBooks = bookService.count(monthBookWrapper);

            QueryWrapper<Book> pendingBookWrapper = new QueryWrapper<>();
            pendingBookWrapper.eq("status", 0); // 待审核
            long pendingBooks = bookService.count(pendingBookWrapper);

            // 计算图书平均评分
            double avgRating = calculateAverageBookRating();
            // 计算图书增长率
            double bookGrowthRate = calculateBookGrowthRate();

            stats.put("totalBooks", totalBooks);
            stats.put("todayNewBooks", todayNewBooks);
            stats.put("monthlyNewBooks", monthlyNewBooks);
            stats.put("pendingBooks", pendingBooks);
            stats.put("avgRating", avgRating);
            stats.put("bookGrowthRate", bookGrowthRate);

            // 评分变化（对比上周）
            double ratingChange = calculateRatingChange();
            stats.put("ratingChange", ratingChange);

            // 上月新增图书（用于计算本月新增增长率）
            long lastMonthNewBooks = getLastMonthNewBooks();
            stats.put("lastMonthNewBooks", lastMonthNewBooks);

            // 上周待审核图书（用于计算审核中变化率）
            long lastPendingBooks = getLastPendingBooks();
            stats.put("lastPendingBooks", lastPendingBooks);

            // 评论统计
            long totalComments = commentService.count();

            // 分类统计
            long totalCategories = bookCategoryService.count();

            stats.put("totalComments", totalComments);
            stats.put("totalCategories", totalCategories);

            // 在线用户数（统计最近 5 分钟内有阅读记录的用户数）
            long onlineUsers = countOnlineUsers();
            stats.put("onlineUsers", onlineUsers);

            // 平均响应时间（毫秒）
            long avgResponseTime = estimateAvgResponseTime();
            stats.put("avgResponseTime", avgResponseTime);
        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }

        return stats;
    }

    @Override
    public Map<String, Object> getUserTrendData(String period) {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> trendData = new ArrayList<>();

        // 根据周期获取用户增长数据
        LocalDateTime startDate;
        String dateFormat;

        switch (period) {
            case "week":
                startDate = LocalDateTime.now().minusDays(7);
                dateFormat = "MM-dd";
                break;
            case "month":
                startDate = LocalDateTime.now().minusMonths(1);
                dateFormat = "MM-dd";
                break;
            case "year":
                startDate = LocalDateTime.now().minusYears(1);
                dateFormat = "yyyy-MM";
                break;
            default:
                startDate = LocalDateTime.now().minusDays(7);
                dateFormat = "MM-dd";
        }

        // 按日期分组统计
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.ge("created_time", startDate);
        List<User> users = userService.list(wrapper);

        // 按日期分组统计
        Map<String, Long> dailyCount = new LinkedHashMap<>();
        for (User user : users) {
            String date = user.getCreatedTime().format(java.time.format.DateTimeFormatter.ofPattern(dateFormat));
            dailyCount.put(date, dailyCount.getOrDefault(date, 0L) + 1);
        }

        for (Map.Entry<String, Long> entry : dailyCount.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("date", entry.getKey());
            item.put("count", entry.getValue());
            trendData.add(item);
        }

        result.put("trendData", trendData);
        return result;
    }

    @Override
    public Map<String, Object> getBookCategoryStats() {
        Map<String, Object> result = new HashMap<>();

        // 获取所有分类
        List<BookCategory> categories = bookCategoryService.list();

        // 按分类统计图书数量
        List<Map<String, Object>> categoryStats = new ArrayList<>();
        for (BookCategory category : categories) {
            QueryWrapper<Book> wrapper = new QueryWrapper<>();
            wrapper.eq("category_id", category.getId());
            long count = bookService.count(wrapper);

            Map<String, Object> item = new HashMap<>();
            item.put("categoryId", category.getId());
            item.put("categoryName", category.getName());
            item.put("bookCount", count);
            categoryStats.add(item);
        }

        result.put("categoryStats", categoryStats);
        return result;
    }

    @Override
    public Map<String, Object> getReadingStatistics() {
        Map<String, Object> stats = new HashMap<>();

        // 总阅读量
        long totalReads = 0;
        List<Book> books = bookService.list();
        for (Book book : books) {
            totalReads += book.getViewCount() != null ? book.getViewCount() : 0;
        }

        // 热门图书 Top10
        QueryWrapper<Book> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("view_count");
        wrapper.last("LIMIT 10");
        List<Book> hotBooks = bookService.list(wrapper);

        stats.put("totalReads", totalReads);
        stats.put("hotBooks", hotBooks);

        return stats;
    }

    @Override
    public Map<String, Object> getUserReadingStats(Long userId) {
        Map<String, Object> stats = new HashMap<>();

        // 1. 阅读总数（有阅读记录的书籍）
        QueryWrapper<ReadingRecord> recordWrapper = new QueryWrapper<>();
        recordWrapper.eq("user_id", userId);
        long totalBooks = readingRecordService.count(recordWrapper);

        // 2. 阅读时长（分钟）- 只使用 totalReadTime 字段，单位为秒转分钟
        List<ReadingRecord> records = readingRecordService.list(recordWrapper);
        long totalMinutes = records.stream()
                .filter(r -> r.getTotalReadTime() != null && r.getTotalReadTime() > 0)
                .mapToLong(r -> r.getTotalReadTime() / 60)
                .sum();

        // 3. 连续阅读天数
        int continuousDays = calculateContinuousDays(userId, records);

        // 4. 成就数量
        int achievements = calculateAchievements(userId, totalBooks, totalMinutes, continuousDays);

        stats.put("totalBooks", totalBooks);
        stats.put("totalMinutes", totalMinutes);
        stats.put("continuousDays", continuousDays);
        stats.put("achievements", achievements);

        return stats;
    }

    /**
     * 计算连续阅读天数
     * 从最后一次阅读日期开始往前推算，直到遇到断档为止
     */
    private int calculateContinuousDays(Long userId, List<ReadingRecord> records) {
        if (records == null || records.isEmpty()) {
            return 0;
        }

        // 获取每天的最后阅读时间
        Map<LocalDate, LocalDateTime> dateMap = records.stream()
                .filter(r -> r.getLastReadTime() != null)
                .collect(Collectors.toMap(
                        r -> r.getLastReadTime().toLocalDate(),
                        r -> r.getLastReadTime(),
                        (existing, replacement) -> existing.isAfter(replacement) ? existing : replacement
                ));

        if (dateMap.isEmpty()) {
            return 0;
        }

        // 从最后一次阅读日期开始往前推算连续天数
        int continuousDays = 0;
        LocalDate currentDate = dateMap.keySet().stream().max(LocalDate::compareTo).orElse(null);

        if (currentDate == null) {
            return 0;
        }

        while (dateMap.containsKey(currentDate)) {
            continuousDays++;
            currentDate = currentDate.minusDays(1);
        }

        return continuousDays;
    }

    /**
     * 计算成就数量
     */
    private int calculateAchievements(Long userId, long totalBooks, long totalMinutes, int continuousDays) {
        int achievements = 0;

        // 阅读书籍成就
        if (totalBooks >= 1) achievements++;
        if (totalBooks >= 10) achievements++;
        if (totalBooks >= 50) achievements++;
        if (totalBooks >= 100) achievements++;

        // 阅读时长成就（小时）
        long totalHours = totalMinutes / 60;
        if (totalHours >= 1) achievements++;
        if (totalHours >= 10) achievements++;
        if (totalHours >= 100) achievements++;
        if (totalHours >= 500) achievements++;

        // 连续阅读成就
        if (continuousDays >= 1) achievements++;
        if (continuousDays >= 7) achievements++;
        if (continuousDays >= 30) achievements++;
        if (continuousDays >= 100) achievements++;

        return achievements;
    }

    @Override
    public List<Map<String, Object>> getUserRecentReading(Long userId, Integer limit) {
        QueryWrapper<ReadingRecord> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .orderByDesc("last_read_time");

        if (limit != null) {
            wrapper.last("LIMIT " + limit);
        }

        List<ReadingRecord> records = readingRecordService.list(wrapper);
        List<Map<String, Object>> result = new ArrayList<>();

        for (ReadingRecord record : records) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", record.getId());
            item.put("bookId", record.getBookId());
            item.put("progress", record.getProgress());
            item.put("currentPage", record.getCurrentPage());
            item.put("readTime", record.getLastReadTime());
            item.put("totalReadTime", record.getTotalReadTime());

            // 获取图书信息
            if (record.getBookId() != null) {
                Book book = bookService.getById(record.getBookId());
                if (book != null) {
                    item.put("bookTitle", book.getTitle());
                    item.put("bookCover", book.getCoverImage());
                }
            }

            result.add(item);
        }

        return result;
    }

    @Override
    public List<Map<String, Object>> getUserReadingTrend(Long userId) {
        List<Map<String, Object>> trendData = new ArrayList<>();

        // 获取最近 7 天的日期
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(6);

        // 获取用户的所有阅读记录
        QueryWrapper<ReadingRecord> recordWrapper = new QueryWrapper<>();
        recordWrapper.eq("user_id", userId);
        List<ReadingRecord> records = readingRecordService.list(recordWrapper);

        // 按日期分组统计每天的阅读数据
        Map<LocalDate, Map<String, Object>> dailyStats = new LinkedHashMap<>();

        // 初始化 7 天的数据
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            Map<String, Object> dayData = new HashMap<>();
            dayData.put("date", date.format(java.time.format.DateTimeFormatter.ofPattern("MM-dd")));
            dayData.put("fullDate", date.toString());
            dayData.put("books", 0);
            dayData.put("minutes", 0);
            dailyStats.put(date, dayData);
        }

        // 统计每天的阅读数据
        for (ReadingRecord record : records) {
            if (record.getLastReadTime() != null) {
                LocalDate readDate = record.getLastReadTime().toLocalDate();
                if (!readDate.isBefore(startDate) && !readDate.isAfter(endDate)) {
                    Map<String, Object> dayData = dailyStats.get(readDate);
                    if (dayData != null) {
                        // 阅读书籍数 +1
                        dayData.put("books", (int) dayData.get("books") + 1);
                        // 阅读时长累加（秒转分钟）
                        int minutes = record.getTotalReadTime() != null ? record.getTotalReadTime() / 60 : 0;
                        dayData.put("minutes", (int) dayData.get("minutes") + minutes);
                    }
                }
            }
        }

        // 转换为列表返回
        trendData.addAll(dailyStats.values());

        return trendData;
    }

    /**
     * 计算用户留存率（次日留存）
     * 公式：昨天新增用户中今天也活跃的用户数 / 昨天新增用户数
     */
    private double calculateUserRetentionRate() {
        try {
            // 获取昨天新增的用户
            LocalDateTime yesterdayStart = LocalDateTime.now().minusDays(1).toLocalDate().atStartOfDay();
            LocalDateTime yesterdayEnd = LocalDateTime.now().toLocalDate().atStartOfDay();

            QueryWrapper<User> yesterdayUserWrapper = new QueryWrapper<>();
            yesterdayUserWrapper.between("created_time", yesterdayStart, yesterdayEnd);
            List<User> yesterdayNewUsers = userService.list(yesterdayUserWrapper);

            if (yesterdayNewUsers.isEmpty()) {
                return 0.0;
            }

            // 计算今天活跃的用户数（今天有阅读记录的用户）
            LocalDate today = LocalDate.now();
            QueryWrapper<ReadingRecord> todayReadingWrapper = new QueryWrapper<>();
            todayReadingWrapper.ge("last_read_time", today.atStartOfDay());
            List<ReadingRecord> todayReadingRecords = readingRecordService.list(todayReadingWrapper);
            Set<Long> todayActiveUserIds = todayReadingRecords.stream()
                    .map(ReadingRecord::getUserId)
                    .collect(Collectors.toSet());

            // 计算昨天新增用户中今天也活跃的数量
            long retainedCount = yesterdayNewUsers.stream()
                    .filter(user -> todayActiveUserIds.contains(user.getId()))
                    .count();

            return Math.round((double) retainedCount / yesterdayNewUsers.size() * 100);
        } catch (Exception e) {
            return 0.0;
        }
    }

    /**
     * 计算用户增长率（对比上周）
     * 公式：（本周新增用户数 - 上周新增用户数）/ 上周新增用户数 * 100
     */
    private double calculateUserGrowthRate() {
        try {
            // 本周新增用户
            LocalDateTime weekStart = LocalDateTime.now().toLocalDate().with(java.time.DayOfWeek.MONDAY).atStartOfDay();
            QueryWrapper<User> thisWeekUserWrapper = new QueryWrapper<>();
            thisWeekUserWrapper.ge("created_time", weekStart);
            long thisWeekUsers = userService.count(thisWeekUserWrapper);

            // 上周新增用户
            LocalDateTime lastWeekStart = weekStart.minusWeeks(1);
            QueryWrapper<User> lastWeekUserWrapper = new QueryWrapper<>();
            lastWeekUserWrapper.between("created_time", lastWeekStart, weekStart);
            long lastWeekUsers = userService.count(lastWeekUserWrapper);

            if (lastWeekUsers == 0) {
                return thisWeekUsers > 0 ? 100.0 : 0.0;
            }

            return Math.round((double) (thisWeekUsers - lastWeekUsers) / lastWeekUsers * 100);
        } catch (Exception e) {
            return 0.0;
        }
    }

    /**
     * 获取上周新增用户数
     */
    private long getLastWeekNewUsers() {
        try {
            // 上周新增用户
            LocalDateTime lastWeekStart = LocalDateTime.now().toLocalDate().with(java.time.DayOfWeek.MONDAY).minusWeeks(1).atStartOfDay();
            LocalDateTime lastWeekEnd = LocalDateTime.now().toLocalDate().with(java.time.DayOfWeek.MONDAY).atStartOfDay();
            QueryWrapper<User> lastWeekUserWrapper = new QueryWrapper<>();
            lastWeekUserWrapper.between("created_time", lastWeekStart, lastWeekEnd);
            return userService.count(lastWeekUserWrapper);
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 计算活跃用户增长率（对比上周）
     */
    private double calculateActiveUserGrowthRate() {
        try {
            // 本周活跃用户（状态为 1 的用户）
            QueryWrapper<User> thisWeekActiveWrapper = new QueryWrapper<>();
            thisWeekActiveWrapper.eq("status", 1);
            long thisWeekActive = userService.count(thisWeekActiveWrapper);

            // 上周活跃用户
            LocalDateTime lastWeekStart = LocalDateTime.now().toLocalDate().with(java.time.DayOfWeek.MONDAY).minusWeeks(1).atStartOfDay();
            LocalDateTime lastWeekEnd = LocalDateTime.now().toLocalDate().with(java.time.DayOfWeek.MONDAY).atStartOfDay();
            QueryWrapper<User> lastWeekWrapper = new QueryWrapper<>();
            lastWeekWrapper.between("created_time", lastWeekStart, lastWeekEnd)
                    .eq("status", 1);
            long lastWeekActive = userService.count(lastWeekWrapper);

            if (lastWeekActive == 0) {
                return thisWeekActive > 0 ? 100.0 : 0.0;
            }

            return Math.round((double) (thisWeekActive - lastWeekActive) / lastWeekActive * 100);
        } catch (Exception e) {
            return 0.0;
        }
    }

    /**
     * 计算图书平均评分
     */
    private double calculateAverageBookRating() {
        try {
            QueryWrapper<Book> bookWrapper = new QueryWrapper<>();
            bookWrapper.isNotNull("rating");
            bookWrapper.gt("rating_count", 0);
            List<Book> ratedBooks = bookService.list(bookWrapper);

            if (ratedBooks.isEmpty()) {
                return 0.0;
            }

            double totalRating = ratedBooks.stream()
                    .filter(book -> book.getRating() != null)
                    .mapToDouble(book -> book.getRating().doubleValue())
                    .sum();

            return Math.round(totalRating / ratedBooks.size() * 10) / 10.0;
        } catch (Exception e) {
            return 0.0;
        }
    }

    /**
     * 计算图书增长率（对比上周）
     */
    private double calculateBookGrowthRate() {
        try {
            // 本周新增图书
            LocalDateTime weekStart = LocalDateTime.now().toLocalDate().with(java.time.DayOfWeek.MONDAY).atStartOfDay();
            QueryWrapper<Book> thisWeekBookWrapper = new QueryWrapper<>();
            thisWeekBookWrapper.ge("created_time", weekStart);
            thisWeekBookWrapper.eq("status", 1);
            long thisWeekBooks = bookService.count(thisWeekBookWrapper);

            // 上周新增图书
            LocalDateTime lastWeekStart = weekStart.minusWeeks(1);
            QueryWrapper<Book> lastWeekBookWrapper = new QueryWrapper<>();
            lastWeekBookWrapper.between("created_time", lastWeekStart, weekStart);
            lastWeekBookWrapper.eq("status", 1);
            long lastWeekBooks = bookService.count(lastWeekBookWrapper);

            if (lastWeekBooks == 0) {
                return thisWeekBooks > 0 ? 100.0 : 0.0;
            }

            return Math.round((double) (thisWeekBooks - lastWeekBooks) / lastWeekBooks * 100);
        } catch (Exception e) {
            return 0.0;
        }
    }

    /**
     * 计算评分变化（对比上周）
     */
    private double calculateRatingChange() {
        try {
            // 当前平均评分
            double currentRating = calculateAverageBookRating();

            // 上周平均评分
            LocalDateTime lastWeekStart = LocalDateTime.now().toLocalDate().with(java.time.DayOfWeek.MONDAY).minusWeeks(1).atStartOfDay();
            QueryWrapper<Book> lastWeekBookWrapper = new QueryWrapper<>();
            lastWeekBookWrapper.ge("created_time", lastWeekStart);
            lastWeekBookWrapper.eq("status", 1);
            lastWeekBookWrapper.isNotNull("rating");
            lastWeekBookWrapper.gt("rating_count", 0);
            List<Book> lastWeekBooks = bookService.list(lastWeekBookWrapper);

            if (lastWeekBooks.isEmpty()) {
                return 0.0;
            }

            double lastWeekRating = lastWeekBooks.stream()
                    .filter(book -> book.getRating() != null)
                    .mapToDouble(book -> book.getRating().doubleValue())
                    .average()
                    .orElse(0.0);

            return Math.round((currentRating - lastWeekRating) * 10) / 10.0;
        } catch (Exception e) {
            return 0.0;
        }
    }

    /**
     * 获取上月新增图书数
     */
    private long getLastMonthNewBooks() {
        try {
            // 上月第一天
            LocalDateTime lastMonthStart = LocalDateTime.now().toLocalDate().withDayOfMonth(1).minusMonths(1).atStartOfDay();
            // 本月第一天
            LocalDateTime thisMonthStart = LocalDateTime.now().toLocalDate().withDayOfMonth(1).atStartOfDay();
            QueryWrapper<Book> lastMonthBookWrapper = new QueryWrapper<>();
            lastMonthBookWrapper.between("created_time", lastMonthStart, thisMonthStart);
            lastMonthBookWrapper.eq("status", 1);
            return bookService.count(lastMonthBookWrapper);
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 获取上周待审核图书数
     */
    private long getLastPendingBooks() {
        try {
            // 上周的待审核图书（状态为 0）
            LocalDateTime lastWeekStart = LocalDateTime.now().toLocalDate().with(java.time.DayOfWeek.MONDAY).minusWeeks(1).atStartOfDay();
            LocalDateTime thisWeekStart = LocalDateTime.now().toLocalDate().with(java.time.DayOfWeek.MONDAY).atStartOfDay();
            QueryWrapper<Book> lastWeekPendingWrapper = new QueryWrapper<>();
            lastWeekPendingWrapper.between("created_time", lastWeekStart, thisWeekStart);
            lastWeekPendingWrapper.eq("status", 0);
            return bookService.count(lastWeekPendingWrapper);
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 统计在线用户数（最近 5 分钟内有登录记录的用户）
     */
    private long countOnlineUsers() {
        try {
            // 查询最近 5 分钟内有登录记录的用户
            List<Long> activeUserIds = userDeviceService.getRecentlyActiveUserIds(5);
            return activeUserIds.size();
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 估算平均响应时间（基于系统负载）
     */
    private long estimateAvgResponseTime() {
        // 返回一个基准响应时间，实际应该从监控系统获取
        // 这里返回 50-200ms 之间的随机值作为模拟
        return 50 + (long) (Math.random() * 150);
    }
}
