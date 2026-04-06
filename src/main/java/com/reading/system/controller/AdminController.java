package com.reading.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.reading.system.common.Result;
import com.reading.system.entity.Book;
import com.reading.system.entity.SystemLog;
import com.reading.system.entity.User;
import com.reading.system.service.BookService;
import com.reading.system.service.NotificationService;
import com.reading.system.service.SystemLogService;
import com.reading.system.service.UserService;
import com.reading.system.utils.FileUploadUtil;
import com.reading.system.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端控制器
 */
@RestController
@RequestMapping("/admin")
@CrossOrigin
public class AdminController {

    @Autowired
    private UserService userService;

    @Autowired
    private BookService bookService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private FileUploadUtil fileUploadUtil;

    @Autowired
    private HttpServletRequest request;

    @Autowired
    private SystemLogService systemLogService;

    // ==================== 用户管理 ====================

    /**
     * 用户列表（分页 + 多条件查询）
     */
    @GetMapping("/users")
    public Result<Page<User>> getUserList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Integer status) {

        Page<User> page = new Page<>(pageNum, pageSize);
        QueryWrapper<User> wrapper = new QueryWrapper<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like("username", keyword)
                    .or().like("nickname", keyword)
                    .or().like("email", keyword));
        }

        if (role != null && !role.isEmpty()) {
            wrapper.eq("role", role);
        }

        if (status != null) {
            wrapper.eq("status", status);
        }

        wrapper.orderByDesc("created_time");

        Page<User> result = userService.page(page, wrapper);

        // 不返回密码字段
        result.getRecords().forEach(user -> user.setPassword(null));

        return Result.success(result);
    }

    /**
     * 获取用户详情
     */
    @GetMapping("/users/{id}")
    public Result<User> getUserDetail(@PathVariable Long id) {
        User user = userService.getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }
        user.setPassword(null);
        return Result.success(user);
    }

    /**
     * 更新用户信息
     */
    @PutMapping("/users/{id}")
    public Result<String> updateUser(@PathVariable Long id, @RequestBody User user) {
        User existingUser = userService.getById(id);
        if (existingUser == null) {
            return Result.error("用户不存在");
        }

        user.setId(id);
        // 不允许修改的字段
        user.setUsername(existingUser.getUsername());
        user.setPassword(null);

        if (userService.updateById(user)) {
            return Result.success("更新成功");
        }
        return Result.error("更新失败");
    }

    /**
     * 更新用户状态（禁用/启用）
     */
    @PutMapping("/users/{id}/status")
    public Result<String> updateUserStatus(@PathVariable Long id, @RequestBody Map<String, Integer> request) {
        User user = userService.getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }

        Integer status = request.get("status");
        user.setStatus(status);

        if (userService.updateById(user)) {
            // 记录日志
            Long adminId = getUserIdFromRequest(this.request);
            String ip = getIpAddress(this.request);
            systemLogService.log("info", "用户管理",
                "管理员将用户 " + user.getUsername() + " 的状态修改为 " + (status == 1 ? "正常" : "禁用"),
                adminId != null ? "admin-" + adminId : "admin", ip);
            return Result.success("状态更新成功");
        }
        return Result.error("更新失败");
    }

    /**
     * 重置用户密码
     */
    @PostMapping("/users/{id}/reset-password")
    public Result<String> resetPassword(@PathVariable Long id, @RequestBody Map<String, String> request) {
        User user = userService.getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }

        String newPassword = request.get("newPassword");
        if (newPassword == null || newPassword.length() < 6) {
            return Result.error("密码至少 6 位");
        }

        user.setPassword(newPassword);
        if (userService.updateById(user)) {
            // 记录日志
            Long adminId = getUserIdFromRequest(this.request);
            String ip = getIpAddress(this.request);
            systemLogService.log("warning", "用户管理",
                "管理员重置了用户 " + user.getUsername() + " 的密码",
                adminId != null ? "admin-" + adminId : "admin", ip);
            return Result.success("密码重置成功");
        }
        return Result.error("重置失败");
    }

    /**
     * 批量操作用户状态
     */
    @PostMapping("/users/batch-status")
    public Result<String> batchUpdateUserStatus(@RequestBody BatchStatusRequest request) {
        if (request.getIds() == null || request.getIds().isEmpty()) {
            return Result.error("请选择要操作的用户");
        }

        for (Long id : request.getIds()) {
            User user = userService.getById(id);
            if (user != null) {
                user.setStatus(request.getStatus());
                userService.updateById(user);
            }
        }

        return Result.success("批量操作成功");
    }

    /**
     * 批量删除用户
     */
    @DeleteMapping("/users/batch")
    public Result<String> batchDeleteUsers(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的用户");
        }

        if (userService.removeBatchByIds(ids)) {
            return Result.success("批量删除成功");
        }
        return Result.error("批量删除失败");
    }

    /**
     * 用户统计数据
     */
    @GetMapping("/users/stats")
    public Result<Map<String, Object>> getUserStats() {
        Map<String, Object> stats = new HashMap<>();

        long totalUsers = userService.count();

        QueryWrapper<User> normalWrapper = new QueryWrapper<>();
        normalWrapper.eq("status", 1);
        long normalUsers = userService.count(normalWrapper);

        QueryWrapper<User> bannedWrapper = new QueryWrapper<>();
        bannedWrapper.eq("status", 0);
        long bannedUsers = userService.count(bannedWrapper);

        QueryWrapper<User> todayWrapper = new QueryWrapper<>();
        todayWrapper.ge("created_time", LocalDateTime.now().toLocalDate().atStartOfDay());
        long todayNewUsers = userService.count(todayWrapper);

        stats.put("totalUsers", totalUsers);
        stats.put("normalUsers", normalUsers);
        stats.put("bannedUsers", bannedUsers);
        stats.put("todayNewUsers", todayNewUsers);

        return Result.success(stats);
    }

    // ==================== 图书管理 ====================

    /**
     * 图书列表（分页 + 多条件查询）
     */
    @GetMapping("/books")
    public Result<Page<Book>> getBookList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Integer status) {

        Page<Book> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Book> wrapper = new QueryWrapper<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like("title", keyword).or().like("author", keyword));
        }

        if (categoryId != null) {
            wrapper.eq("category_id", categoryId);
        }

        if (status != null) {
            wrapper.eq("status", status);
        }

        wrapper.orderByDesc("created_time");

        Page<Book> result = bookService.page(page, wrapper);
        return Result.success(result);
    }

    /**
     * 获取图书详情
     */
    @GetMapping("/books/{id}")
    public Result<Book> getBookDetail(@PathVariable Long id) {
        Book book = bookService.getById(id);
        if (book == null) {
            return Result.error("图书不存在");
        }
        return Result.success(book);
    }

    /**
     * 更新图书信息
     */
    @PutMapping("/books/{id}")
    public Result<String> updateBook(@PathVariable Long id, @RequestBody Book book) {
        Book existingBook = bookService.getById(id);
        if (existingBook == null) {
            return Result.error("图书不存在");
        }

        book.setId(id);
        if (bookService.updateById(book)) {
            return Result.success("更新成功");
        }
        return Result.error("更新失败");
    }

    /**
     * 更新图书信息（支持封面图片上传）
     */
    @PutMapping("/books/{id}/with-cover")
    public Result<String> updateBookWithCover(
            @PathVariable Long id,
            @RequestParam(value = "coverFile", required = false) MultipartFile coverFile,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "author", required = false) String author,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "status", required = false) Integer status) {

        Book existingBook = bookService.getById(id);
        if (existingBook == null) {
            return Result.error("图书不存在");
        }

        try {
            // 处理封面图片上传
            if (coverFile != null && !coverFile.isEmpty()) {
                String coverImageUrl = fileUploadUtil.uploadFile(coverFile);
                existingBook.setCoverImage(coverImageUrl);
            }

            // 更新其他字段
            if (title != null) {
                existingBook.setTitle(title);
            }
            if (author != null) {
                existingBook.setAuthor(author);
            }
            if (categoryId != null) {
                existingBook.setCategoryId(categoryId);
            }
            if (description != null) {
                existingBook.setDescription(description);
            }
            if (status != null) {
                existingBook.setStatus(status);
            }

            if (bookService.updateById(existingBook)) {
                return Result.success("更新成功");
            }
            return Result.error("更新失败");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新图书状态（审核通过/驳回/下架）
     */
    @PutMapping("/books/{id}/status")
    public Result<String> updateBookStatus(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        Book book = bookService.getById(id);
        if (book == null) {
            return Result.error("图书不存在");
        }

        Integer status = (Integer) request.get("status");
        book.setStatus(status);

        if (bookService.updateById(book)) {
            // 记录日志
            Long adminId = getUserIdFromRequest(this.request);
            String ip = getIpAddress(this.request);
            String statusDesc = status == 1 ? "审核通过" : (status == 2 ? "驳回" : "下架");
            systemLogService.log("info", "图书管理",
                "管理员将图书《" + book.getTitle() + "》" + statusDesc,
                adminId != null ? "admin-" + adminId : "admin", ip);
            return Result.success("状态更新成功");
        }
        return Result.error("更新失败");
    }

    /**
     * 审核图书（通过/驳回）
     */
    @PutMapping("/books/{id}/audit")
    public Result<String> auditBook(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        Book book = bookService.getById(id);
        if (book == null) {
            return Result.error("图书不存在");
        }

        Integer status = (Integer) request.get("status");
        String reason = (String) request.get("reason");

        book.setStatus(status);
        if (status == 2) { // 驳回时保存原因
            book.setRejectReason(reason);
        } else {
            book.setRejectReason(null);
        }

        if (bookService.updateById(book)) {
            // 记录日志
            Long adminId = getUserIdFromRequest(this.request);
            String ip = getIpAddress(this.request);
            String result = status == 1 ? "审核通过" : "已驳回";
            String logMessage = "管理员审核图书《" + book.getTitle() + "》" + result +
                (reason != null && !reason.isEmpty() ? " - 原因：" + reason : "");
            systemLogService.log("info", "图书管理", logMessage,
                adminId != null ? "admin-" + adminId : "admin", ip);
            return Result.success(status == 1 ? "审核通过" : "已驳回");
        }
        return Result.error("操作失败");
    }

    /**
     * 删除图书
     */
    @DeleteMapping("/books/{id}")
    public Result<String> deleteBook(@PathVariable Long id) {
        Book book = bookService.getById(id);
        if (book == null) {
            return Result.error("图书不存在");
        }

        String bookTitle = book.getTitle();
        if (bookService.removeById(id)) {
            // 记录日志
            Long adminId = getUserIdFromRequest(this.request);
            String ip = getIpAddress(this.request);
            systemLogService.log("warning", "图书管理",
                "管理员删除了图书《" + bookTitle + "》",
                adminId != null ? "admin-" + adminId : "admin", ip);
            return Result.success("删除成功");
        }
        return Result.error("删除失败");
    }

    /**
     * 批量删除图书
     */
    @DeleteMapping("/books/batch")
    public Result<String> batchDeleteBooks(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的图书");
        }

        if (bookService.removeBatchByIds(ids)) {
            return Result.success("批量删除成功");
        }
        return Result.error("批量删除失败");
    }

    /**
     * 图书统计数据
     */
    @GetMapping("/books/stats")
    public Result<Map<String, Object>> getBookStats() {
        Map<String, Object> stats = new HashMap<>();

        QueryWrapper<Book> allWrapper = new QueryWrapper<>();
        long totalBooks = bookService.count(allWrapper);

        QueryWrapper<Book> publishedWrapper = new QueryWrapper<>();
        publishedWrapper.eq("status", 1);
        long publishedBooks = bookService.count(publishedWrapper);

        QueryWrapper<Book> pendingWrapper = new QueryWrapper<>();
        pendingWrapper.eq("status", 0);
        long pendingBooks = bookService.count(pendingWrapper);

        QueryWrapper<Book> todayWrapper = new QueryWrapper<>();
        todayWrapper.ge("created_time", LocalDateTime.now().toLocalDate().atStartOfDay());
        long todayNewBooks = bookService.count(todayWrapper);

        stats.put("totalBooks", totalBooks);
        stats.put("publishedBooks", publishedBooks);
        stats.put("pendingBooks", pendingBooks);
        stats.put("todayNewBooks", todayNewBooks);

        return Result.success(stats);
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

    /**
     * 从请求中获取 IP 地址
     */
    private String getIpAddress(HttpServletRequest request) {
        String ip = request.getHeader("x-forwarded-for");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if ("0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) {
            ip = "127.0.0.1";
        }
        return ip;
    }

    // ==================== 系统通知 ====================

    /**
     * 发送系统通知给所有用户
     */
    @PostMapping("/notifications/broadcast")
    public Result<Map<String, Object>> broadcastNotification(@RequestBody Map<String, String> params) {
        try {
            Long adminId = getUserIdFromRequest(request);
            if (adminId == null) {
                return Result.error("未登录");
            }

            String title = params.get("title");
            String message = params.get("message");

            if (title == null || title.trim().isEmpty()) {
                return Result.error("通知标题不能为空");
            }
            if (message == null || message.trim().isEmpty()) {
                return Result.error("通知内容不能为空");
            }

            // 获取所有有效用户
            QueryWrapper<User> userWrapper = new QueryWrapper<>();
            userWrapper.eq("status", 1);
            List<User> users = userService.list(userWrapper);

            if (users.isEmpty()) {
                return Result.error("没有有效用户可发送");
            }

            // 异步发送通知
            int finalUserCount = users.size();
            new Thread(() -> {
                int successCount = 0;
                for (User user : users) {
                    try {
                        notificationService.createNotification(
                            user.getId(),
                            "system",
                            title,
                            message
                        );
                        successCount++;
                    } catch (Exception e) {
                        System.err.println("向用户 " + user.getId() + " 发送通知失败：" + e.getMessage());
                    }
                }
                System.out.println("系统通知发送完成：成功 " + successCount + "/" + finalUserCount);
            }).start();

            Map<String, Object> result = new HashMap<>();
            result.put("totalUsers", users.size());
            result.put("title", title);
            result.put("message", "通知已提交发送，将在后台异步发送到 " + users.size() + " 位用户");

            return Result.success(result);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("发送失败：" + e.getMessage());
        }
    }

    /**
     * 批量操作请求实体
     */
    public static class BatchStatusRequest {
        private List<Long> ids;
        private Integer status;

        public List<Long> getIds() { return ids; }
        public void setIds(List<Long> ids) { this.ids = ids; }
        public Integer getStatus() { return status; }
        public void setStatus(Integer status) { this.status = status; }
    }

    // ==================== 系统日志 ====================

    /**
     * 获取系统日志列表
     */
    @GetMapping("/logs")
    public Result<List<SystemLog>> getSystemLogs() {
        List<SystemLog> logs = systemLogService.getRecentLogs(10);
        return Result.success(logs);
    }
}
