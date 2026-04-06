package com.reading.system.controller;

import com.reading.system.common.Result;
import com.reading.system.entity.Bookmark;
import com.reading.system.service.BookmarkService;
import com.reading.system.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

/**
 * 书签控制器
 */
@RestController
@RequestMapping("/bookmark")
@CrossOrigin
public class BookmarkController {

    @Autowired
    private BookmarkService bookmarkService;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 添加书签
     */
    @PostMapping
    public Result<String> addBookmark(@RequestBody BookmarkRequest request, HttpServletRequest httpRequest) {
        try {
            Long userId = getUserIdFromRequest(httpRequest);
            if (userId == null) {
                return Result.error("未登录");
            }

            boolean success = bookmarkService.addBookmark(
                userId,
                request.getBookId(),
                request.getChapterTitle(),
                request.getPageNumber(),
                request.getPosition(),
                request.getNote()
            );

            if (success) {
                return Result.success("书签添加成功");
            }
            return Result.error("书签添加失败");
        } catch (Exception e) {
            return Result.error("添加失败：" + e.getMessage());
        }
    }

    /**
     * 删除书签
     */
    @DeleteMapping("/{id}")
    public Result<String> deleteBookmark(@PathVariable Long id, HttpServletRequest httpRequest) {
        try {
            Long userId = getUserIdFromRequest(httpRequest);
            if (userId == null) {
                return Result.error("未登录");
            }

            // 验证是否是书签所有者
            Bookmark bookmark = bookmarkService.getById(id);
            if (bookmark == null) {
                return Result.error("书签不存在");
            }

            if (!bookmark.getUserId().equals(userId)) {
                return Result.error("无权限删除他人书签");
            }

            if (bookmarkService.deleteBookmark(id)) {
                return Result.success("书签删除成功");
            }
            return Result.error("书签删除失败");
        } catch (Exception e) {
            return Result.error("删除失败：" + e.getMessage());
        }
    }

    /**
     * 获取当前图书的书签列表
     */
    @GetMapping("/book/{bookId}")
    public Result<List<Bookmark>> getBookBookmarks(@PathVariable Long bookId, HttpServletRequest httpRequest) {
        try {
            Long userId = getUserIdFromRequest(httpRequest);
            if (userId == null) {
                return Result.error("未登录");
            }

            List<Bookmark> bookmarks = bookmarkService.getUserBookmarks(userId, bookId);
            return Result.success(bookmarks);
        } catch (Exception e) {
            return Result.error("获取失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户的书签数量
     */
    @GetMapping("/count")
    public Result<Integer> getBookmarkCount(HttpServletRequest httpRequest) {
        try {
            Long userId = getUserIdFromRequest(httpRequest);
            if (userId == null) {
                return Result.error("未登录");
            }

            int count = bookmarkService.getUserBookmarkCount(userId);
            return Result.success(count);
        } catch (Exception e) {
            return Result.error("获取失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户的所有书签列表（带分页和图书信息）
     */
    @GetMapping("/my/list")
    public Result<Map<String, Object>> getMyBookmarks(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest httpRequest) {
        try {
            Long userId = getUserIdFromRequest(httpRequest);
            if (userId == null) {
                return Result.error("未登录");
            }

            Page<Bookmark> page = new Page<>(pageNum, pageSize);
            Page<Bookmark> bookmarkPage = bookmarkService.getUserBookmarksWithPagination(userId, page);

            // 构建返回结果，包含图书标题
            List<Map<String, Object>> bookmarks = bookmarkService.getBookmarksWithBookInfo(bookmarkPage.getRecords());

            Map<String, Object> result = new java.util.HashMap<>();
            result.put("records", bookmarks);
            result.put("total", bookmarkPage.getTotal());
            result.put("current", pageNum);
            result.put("size", pageSize);
            result.put("pages", (int) Math.ceil((double) bookmarkPage.getTotal() / pageSize));

            return Result.success(result);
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

    /**
     * 书签请求实体
     */
    public static class BookmarkRequest {
        private Long bookId;
        private String chapterTitle;
        private Integer pageNumber;
        private Integer position;
        private String note;

        public Long getBookId() { return bookId; }
        public void setBookId(Long bookId) { this.bookId = bookId; }
        public String getChapterTitle() { return chapterTitle; }
        public void setChapterTitle(String chapterTitle) { this.chapterTitle = chapterTitle; }
        public Integer getPageNumber() { return pageNumber; }
        public void setPageNumber(Integer pageNumber) { this.pageNumber = pageNumber; }
        public Integer getPosition() { return position; }
        public void setPosition(Integer position) { this.position = position; }
        public String getNote() { return note; }
        public void setNote(String note) { this.note = note; }
    }
}
