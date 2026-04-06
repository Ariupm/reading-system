package com.reading.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.reading.system.common.Result;
import com.reading.system.entity.Note;
import com.reading.system.entity.NoteComment;
import com.reading.system.entity.User;
import com.reading.system.service.NoteCommentService;
import com.reading.system.service.NoteService;
import com.reading.system.service.UserService;
import com.reading.system.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 心情广场控制器
 */
@RestController
@RequestMapping("/notes")
@CrossOrigin
public class NotesSquareController {

    @Autowired
    private NoteService noteService;

    @Autowired
    private UserService userService;

    @Autowired
    private NoteCommentService noteCommentService;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 获取心情广场列表（公开的笔记）
     */
    @GetMapping("/square")
    public Result<Page<Map<String, Object>>> getSquareNotes(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "newest") String sortBy) {
        Page<Map<String, Object>> page = noteService.getPublicNotes(pageNum, pageSize, keyword, sortBy);
        return Result.success(page);
    }

    /**
     * 获取笔记详情（公开）
     */
    @GetMapping("/square/{id}")
    public Result<Map<String, Object>> getSquareNoteDetail(@PathVariable Long id, HttpServletRequest request) {
        Note note = noteService.getNoteDetail(id);
        if (note == null || !note.getIsPublic().equals(1)) {
            return Result.error("笔记不存在或未公开");
        }

        // 增加浏览数
        noteService.increaseViewCount(id);

        Map<String, Object> data = new HashMap<>();

        // 获取作者信息
        User author = userService.getById(note.getUserId());
        data.put("authorName", author != null ? (author.getNickname() != null ? author.getNickname() : author.getUsername()) : "匿名");

        data.put("note", note);
        data.put("likeCount", noteService.getLikeCount(id));

        // 获取评论列表
        List<NoteComment> comments = noteCommentService.getNoteComments(id);
        data.put("comments", comments);
        data.put("commentCount", comments.size());

        // 检查当前用户是否已点赞
        Long userId = getUserIdFromToken(request);
        if (userId != null) {
            data.put("isLiked", noteService.isLiked(id, userId));
        } else {
            data.put("isLiked", false);
        }

        return Result.success(data);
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
