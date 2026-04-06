package com.reading.system.controller;

import com.reading.system.common.Result;
import com.reading.system.entity.Book;
import com.reading.system.entity.BookContent;
import com.reading.system.entity.User;
import com.reading.system.service.BookContentService;
import com.reading.system.service.BookService;
import com.reading.system.service.UserService;
import com.reading.system.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 在线阅读控制器
 */
@RestController
@RequestMapping("/book/content")
@CrossOrigin
public class BookContentController {

    @Autowired
    private BookContentService bookContentService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private BookService bookService;

    @Autowired
    private UserService userService;

    /**
     * 保存章节内容（支持新增和更新）
     */
    @PostMapping("/chapter")
    public Result<String> saveChapter(@RequestBody BookContent chapter, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        // 判断是新增还是更新
        if (chapter.getId() == null) {
            // 新增章节 - 状态为待审核
            chapter.setStatus(0);
            if (bookContentService.save(chapter)) {
                // 更新图书的总字数
                bookContentService.updateWordCount(chapter.getBookId());
                return Result.success("添加成功");
            }
            return Result.error("添加失败");
        } else {
            // 更新章节 - 修改后状态改为待审核
            chapter.setStatus(0);
            if (bookContentService.updateById(chapter)) {
                // 更新图书的总字数
                bookContentService.updateWordCount(chapter.getBookId());
                return Result.success("保存成功");
            }
            return Result.error("保存失败");
        }
    }

    /**
     * 删除章节
     */
    @DeleteMapping("/chapter/{id}")
    public Result<String> deleteChapter(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        if (bookContentService.removeById(id)) {
            return Result.success("删除成功");
        }
        return Result.error("删除失败");
    }

    /**
     * 获取图书章节列表
     */
    @GetMapping("/chapters")
    public Result<List<BookContent>> getChapterList(@RequestParam Long bookId) {
        List<BookContent> chapters = bookContentService.listChapterTitles(bookId);
        return Result.success(chapters);
    }

    /**
     * 获取章节内容
     */
    @GetMapping("/chapter")
    public Result<BookContent> getChapter(@RequestParam Long bookId,
                                          @RequestParam Integer chapterIndex) {
        BookContent content = bookContentService.getChapterContent(bookId, chapterIndex);
        if (content == null) {
            return Result.error("章节不存在");
        }
        return Result.success(content);
    }

    /**
     * 获取上一章节
     */
    @GetMapping("/chapter/previous")
    public Result<BookContent> getPreviousChapter(@RequestParam Long bookId,
                                                   @RequestParam Integer chapterIndex) {
        BookContent content = bookContentService.getPreviousChapter(bookId, chapterIndex);
        return content != null ? Result.success(content) : Result.error("已是第一章");
    }

    /**
     * 获取下一章节
     */
    @GetMapping("/chapter/next")
    public Result<BookContent> getNextChapter(@RequestParam Long bookId,
                                               @RequestParam Integer chapterIndex) {
        BookContent content = bookContentService.getNextChapter(bookId, chapterIndex);
        return content != null ? Result.success(content) : Result.error("已是最后一章");
    }

    /**
     * 获取阅读页面所需的全部数据（章节列表 + 当前章节内容）
     */
    @GetMapping("/read")
    public Result<Map<String, Object>> getReadData(@RequestParam Long bookId,
                                                    @RequestParam(defaultValue = "1") Integer chapterIndex) {
        Map<String, Object> data = new HashMap<>();

        // 获取章节列表
        List<BookContent> chapters = bookContentService.listChapterTitles(bookId);
        data.put("chapters", chapters);
        data.put("totalChapters", chapters.size());

        // 获取当前章节内容
        BookContent currentChapter = bookContentService.getChapterContent(bookId, chapterIndex);
        if (currentChapter != null) {
            data.put("currentChapter", currentChapter);

            // 获取上一章节信息
            BookContent previous = bookContentService.getPreviousChapter(bookId, chapterIndex);
            data.put("hasPrevious", previous != null);
            if (previous != null) {
                data.put("previousChapterIndex", previous.getChapterIndex());
                data.put("previousChapterTitle", previous.getChapterTitle());
            }

            // 获取下一章节信息
            BookContent next = bookContentService.getNextChapter(bookId, chapterIndex);
            data.put("hasNext", next != null);
            if (next != null) {
                data.put("nextChapterIndex", next.getChapterIndex());
                data.put("nextChapterTitle", next.getChapterTitle());
            }
        } else {
            data.put("currentChapter", null);
            data.put("hasPrevious", false);
            data.put("hasNext", false);
        }

        return Result.success(data);
    }

    /**
     * 获取待审核章节列表（管理员用）
     */
    @GetMapping("/audit/list")
    public Result<List<Map<String, Object>>> getAuditChapterList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        List<BookContent> chapters = bookContentService.listChaptersForAudit(pageNum, pageSize);

        // 组装返回数据，包含图书信息和作者信息
        List<Map<String, Object>> result = chapters.stream().map(chapter -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", chapter.getId());
            map.put("bookId", chapter.getBookId());
            map.put("chapterIndex", chapter.getChapterIndex());
            map.put("chapterTitle", chapter.getChapterTitle());
            map.put("content", chapter.getContent());
            map.put("wordCount", chapter.getWordCount());
            map.put("status", chapter.getStatus());
            map.put("createTime", chapter.getCreatedTime());

            // 获取图书信息
            Book book = bookService.getById(chapter.getBookId());
            if (book != null) {
                Map<String, Object> bookMap = new HashMap<>();
                bookMap.put("id", book.getId());
                bookMap.put("title", book.getTitle());
                map.put("book", bookMap);
            }

            // 获取作者信息（通过 uploader_id）
            Long uploaderId = book != null ? book.getUploaderId() : null;
            if (uploaderId != null) {
                User uploader = userService.getById(uploaderId);
                if (uploader != null) {
                    Map<String, Object> userMap = new HashMap<>();
                    userMap.put("id", uploader.getId());
                    userMap.put("username", uploader.getUsername());
                    userMap.put("nickname", uploader.getNickname());
                    map.put("uploader", userMap);
                }
            }

            return map;
        }).collect(Collectors.toList());

        return Result.success(result);
    }

    /**
     * 审核章节（通过/驳回）
     */
    @PutMapping("/chapter/{id}/audit")
    public Result<String> auditChapter(@PathVariable Long id,
                                       @RequestParam Integer status,
                                       @RequestParam(required = false) String reason,
                                       HttpServletRequest request) {
        try {
            // 检查是否为管理员
            Long adminId = getUserIdFromToken(request);
            if (adminId == null) {
                return Result.error("请先登录");
            }

            BookContent chapter = bookContentService.getById(id);
            if (chapter == null) {
                return Result.error("章节不存在");
            }

            // 更新章节状态
            chapter.setStatus(status);
            if (status == 2) { // 驳回
                // 可以在 reason 字段中存储驳回原因
            }

            if (bookContentService.updateById(chapter)) {
                // 审核通过或驳回后，更新图书的总字数
                bookContentService.updateWordCount(chapter.getBookId());
                return Result.success(status == 1 ? "审核通过" : "已驳回");
            }
            return Result.error("审核失败");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("审核失败：" + e.getMessage());
        }
    }

    /**
     * 从 token 中获取用户 ID
     */
    private Long getUserIdFromToken(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            return jwtUtil.getUserIdFromToken(token);
        }
        return null;
    }
}
