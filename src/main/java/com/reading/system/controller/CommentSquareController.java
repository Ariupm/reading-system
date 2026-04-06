package com.reading.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.reading.system.common.Result;
import com.reading.system.entity.Book;
import com.reading.system.entity.Comment;
import com.reading.system.entity.Note;
import com.reading.system.entity.NoteComment;
import com.reading.system.entity.User;
import com.reading.system.service.BookService;
import com.reading.system.service.CommentService;
import com.reading.system.service.NoteCommentService;
import com.reading.system.service.NoteService;
import com.reading.system.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 评论广场控制器
 */
@RestController
@RequestMapping("/comment/square")
@CrossOrigin
public class CommentSquareController {

    @Autowired
    private CommentService commentService;

    @Autowired
    private UserService userService;

    @Autowired
    private BookService bookService;

    @Autowired
    private NoteService noteService;

    @Autowired
    private NoteCommentService noteCommentService;

    /**
     * 获取评论广场列表（整合图书评论和笔记评论）
     */
    @GetMapping("/list")
    public Result<Map<String, Object>> getSquareList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String type,  // book/note/all
            @RequestParam(defaultValue = "latest") String sortBy  // hot/latest/replies/rating
    ) {
        try {
            List<Map<String, Object>> allComments = new ArrayList<>();

            // 获取图书评论
            if (!"note".equals(type)) {
                List<Map<String, Object>> bookComments = getBookComments(type, sortBy);
                allComments.addAll(bookComments);
            }

            // 获取笔记评论
            if (!"book".equals(type)) {
                List<Map<String, Object>> noteComments = getNoteComments(type, sortBy);
                allComments.addAll(noteComments);
            }

            // 统一排序
            sortComments(allComments, sortBy);

            // 分页
            int total = allComments.size();
            int fromIndex = (pageNum - 1) * pageSize;
            int toIndex = Math.min(fromIndex + pageSize, total);
            List<Map<String, Object>> pagedComments = fromIndex < total ? allComments.subList(fromIndex, toIndex) : allComments;

            Map<String, Object> response = new HashMap<>();
            response.put("records", pagedComments);
            response.put("total", total);
            response.put("current", pageNum);
            response.put("size", pageSize);

            return Result.success(response);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("获取评论列表失败：" + e.getMessage());
        }
    }

    /**
     * 获取图书评论列表
     */
    private List<Map<String, Object>> getBookComments(String type, String sortBy) {
        Page<Comment> page = new Page<>(1, 1000); // 先获取所有数据，再统一处理
        QueryWrapper<Comment> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1);
        wrapper.eq("deleted", 0);
        wrapper.and(w -> w.isNull("parent_id").or().eq("parent_id", 0));
        wrapper.isNotNull("book_id");

        if ("hot".equals(sortBy) || "likes".equals(sortBy)) {
            wrapper.orderByDesc("like_count");
        } else if ("latest".equals(sortBy)) {
            wrapper.orderByDesc("created_time");
        } else if ("replies".equals(sortBy)) {
            wrapper.orderByDesc("reply_count");
        } else if ("rating".equals(sortBy)) {
            wrapper.orderByDesc("rating");
        } else {
            wrapper.orderByDesc("created_time");
        }

        Page<Comment> resultPage = commentService.page(page, wrapper);

        return resultPage.getRecords().stream().map(this::buildBookCommentData).collect(Collectors.toList());
    }

    /**
     * 获取笔记评论列表
     */
    private List<Map<String, Object>> getNoteComments(String type, String sortBy) {
        Page<NoteComment> page = new Page<>(1, 1000);
        QueryWrapper<NoteComment> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1);
        wrapper.and(w -> w.isNull("parent_id").or().eq("parent_id", 0));

        if ("hot".equals(sortBy) || "likes".equals(sortBy)) {
            wrapper.orderByDesc("like_count");
        } else if ("latest".equals(sortBy)) {
            wrapper.orderByDesc("created_time");
        } else {
            wrapper.orderByDesc("created_time");
        }

        Page<NoteComment> resultPage = noteCommentService.page(page, wrapper);

        return resultPage.getRecords().stream().map(this::buildNoteCommentData).collect(Collectors.toList());
    }

    /**
     * 构建图书评论数据
     */
    private Map<String, Object> buildBookCommentData(Comment comment) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", comment.getId());
        data.put("userId", comment.getUserId());
        data.put("bookId", comment.getBookId());
        data.put("content", comment.getContent());
        data.put("rating", comment.getRating());
        data.put("likeCount", comment.getLikeCount());
        data.put("replyCount", comment.getReplyCount() != null ? comment.getReplyCount() : 0);
        data.put("createdTime", comment.getCreatedTime());
        data.put("type", "book");

        User user = userService.getById(comment.getUserId());
        if (user != null) {
            data.put("userNickname", user.getNickname() != null ? user.getNickname() : user.getUsername());
            data.put("userAvatar", user.getAvatar());
            data.put("userRole", user.getRole());
        }

        if (comment.getBookId() != null) {
            Book book = bookService.getById(comment.getBookId());
            if (book != null) {
                Map<String, Object> bookData = new HashMap<>();
                bookData.put("id", book.getId());
                bookData.put("title", book.getTitle());
                bookData.put("author", book.getAuthor());
                bookData.put("cover", book.getCoverImage());
                data.put("book", bookData);
            }
        }

        return data;
    }

    /**
     * 构建笔记评论数据
     */
    private Map<String, Object> buildNoteCommentData(NoteComment comment) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", comment.getId());
        data.put("userId", comment.getUserId());
        data.put("noteId", comment.getNoteId());
        data.put("content", comment.getContent());
        data.put("likeCount", comment.getLikeCount());
        data.put("replyCount", 0);
        data.put("createdTime", comment.getCreatedTime());
        data.put("type", "note");

        User user = userService.getById(comment.getUserId());
        if (user != null) {
            data.put("userNickname", user.getNickname() != null ? user.getNickname() : user.getUsername());
            data.put("userAvatar", user.getAvatar());
            data.put("userRole", user.getRole());
        }

        if (comment.getNoteId() != null) {
            Note note = noteService.getById(comment.getNoteId());
            if (note != null) {
                Map<String, Object> noteData = new HashMap<>();
                noteData.put("id", note.getId());
                noteData.put("title", note.getTitle() != null ? note.getTitle() : "无题");
                noteData.put("content", note.getContent());
                data.put("note", noteData);
            }
        }

        return data;
    }

    /**
     * 统一排序评论列表
     */
    private void sortComments(List<Map<String, Object>> comments, String sortBy) {
        switch (sortBy) {
            case "hot":
            case "likes":
                comments.sort((a, b) -> (Integer) b.get("likeCount") - (Integer) a.get("likeCount"));
                break;
            case "latest":
                comments.sort((a, b) -> b.get("createdTime").toString().compareTo(a.get("createdTime").toString()));
                break;
            case "replies":
                comments.sort((a, b) -> (Integer) b.get("replyCount") - (Integer) a.get("replyCount"));
                break;
            case "rating":
                comments.sort((a, b) -> {
                    Integer ratingA = (Integer) a.getOrDefault("rating", 0);
                    Integer ratingB = (Integer) b.getOrDefault("rating", 0);
                    return ratingB - ratingA;
                });
                break;
            default:
                comments.sort((a, b) -> b.get("createdTime").toString().compareTo(a.get("createdTime").toString()));
        }
    }

    /**
     * 获取评论广场统计
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> getSquareStats() {
        try {
            Map<String, Object> stats = new HashMap<>();

            // 热门评论数（点赞>=10）
            QueryWrapper<Comment> hotWrapper = new QueryWrapper<>();
            hotWrapper.ge("like_count", 10);
            hotWrapper.eq("status", 1);
            hotWrapper.eq("deleted", 0);
            hotWrapper.and(w -> w.isNull("parent_id").or().eq("parent_id", 0));
            long hotCommentCount = commentService.count(hotWrapper);

            // 今日新增评论数
            QueryWrapper<Comment> todayWrapper = new QueryWrapper<>();
            todayWrapper.ge("created_time", LocalDateTime.now().toLocalDate().atStartOfDay());
            todayWrapper.eq("status", 1);
            todayWrapper.eq("deleted", 0);
            todayWrapper.and(w -> w.isNull("parent_id").or().eq("parent_id", 0));
            long todayNewCount = commentService.count(todayWrapper);

            // 累计评论总数
            QueryWrapper<Comment> totalWrapper = new QueryWrapper<>();
            totalWrapper.eq("status", 1);
            totalWrapper.eq("deleted", 0);
            totalWrapper.and(w -> w.isNull("parent_id").or().eq("parent_id", 0));
            long totalCount = commentService.count(totalWrapper);

            // 近 7 天活跃用户数（有点赞或回复行为的用户）
            // 这里简化处理，查询近 7 天发表评论的用户数
            QueryWrapper<Comment> activeWrapper = new QueryWrapper<>();
            activeWrapper.ge("created_time", LocalDateTime.now().minusDays(7));
            activeWrapper.eq("status", 1);
            activeWrapper.eq("deleted", 0);
            activeWrapper.select("DISTINCT user_id");
            long activeUserCount = commentService.count(activeWrapper);

            stats.put("hotCommentCount", hotCommentCount);
            stats.put("todayNewCount", todayNewCount);
            stats.put("totalCount", totalCount);
            stats.put("activeUserCount", activeUserCount);

            return Result.success(stats);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("获取统计失败：" + e.getMessage());
        }
    }

    /**
     * 获取热评榜 Top10
     */
    @GetMapping("/hot")
    public Result<List<Map<String, Object>>> getHotComments(
            @RequestParam(defaultValue = "10") Integer limit) {
        try {
            QueryWrapper<Comment> wrapper = new QueryWrapper<>();
            wrapper.eq("status", 1);
            wrapper.eq("deleted", 0);
            wrapper.and(w -> w.isNull("parent_id").or().eq("parent_id", 0));
            wrapper.orderByDesc("like_count");
            wrapper.last("LIMIT " + limit);

            List<Comment> hotComments = commentService.list(wrapper);

            List<Map<String, Object>> result = hotComments.stream().map(comment -> {
                Map<String, Object> data = new HashMap<>();
                data.put("id", comment.getId());
                data.put("userId", comment.getUserId());
                data.put("bookId", comment.getBookId());
                data.put("content", comment.getContent());
                data.put("likeCount", comment.getLikeCount());
                data.put("createdTime", comment.getCreatedTime());

                User user = userService.getById(comment.getUserId());
                if (user != null) {
                    data.put("userNickname", user.getNickname() != null ? user.getNickname() : user.getUsername());
                }

                return data;
            }).collect(Collectors.toList());

            return Result.success(result);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("获取热评榜失败：" + e.getMessage());
        }
    }
}
