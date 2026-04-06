package com.reading.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.reading.system.common.Result;
import com.reading.system.entity.Note;
import com.reading.system.entity.NoteComment;
import com.reading.system.service.NoteCommentService;
import com.reading.system.service.NoteService;
import com.reading.system.service.impl.NoteCommentServiceImpl;
import com.reading.system.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 心情笔记控制器
 */
@RestController
@RequestMapping("/note")
@CrossOrigin
public class NoteController {

    @Autowired
    private NoteService noteService;

    @Autowired
    private NoteCommentService noteCommentService;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 创建笔记
     */
    @PostMapping
    public Result<Note> createNote(@RequestBody Note note, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        note.setUserId(userId);
        if (note.getIsPublic() == null) {
            note.setIsPublic(0);
        }
        if (note.getStatus() == null) {
            note.setStatus(1);
        }
        if (note.getViewCount() == null) {
            note.setViewCount(0);
        }
        if (note.getLikeCount() == null) {
            note.setLikeCount(0);
        }

        noteService.save(note);
        return Result.success(note);
    }

    /**
     * 更新笔记
     */
    @PutMapping("/{id}")
    public Result<String> updateNote(@PathVariable Long id, @RequestBody Note note, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        Note existingNote = noteService.getById(id);
        if (existingNote == null || !existingNote.getUserId().equals(userId)) {
            return Result.error("笔记不存在或无权限");
        }

        if (note.getTitle() != null) {
            existingNote.setTitle(note.getTitle());
        }
        if (note.getContent() != null) {
            existingNote.setContent(note.getContent());
        }
        if (note.getTags() != null) {
            existingNote.setTags(note.getTags());
        }
        if (note.getIsPublic() != null) {
            existingNote.setIsPublic(note.getIsPublic());
        }
        if (note.getStatus() != null) {
            existingNote.setStatus(note.getStatus());
        }

        noteService.updateById(existingNote);
        return Result.success("更新成功");
    }

    /**
     * 删除笔记
     */
    @DeleteMapping("/{id}")
    public Result<String> deleteNote(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        Note note = noteService.getById(id);
        if (note == null || !note.getUserId().equals(userId)) {
            return Result.error("笔记不存在或无权限");
        }

        note.setStatus(2); // 删除状态
        noteService.updateById(note);
        return Result.success("删除成功");
    }

    /**
     * 获取笔记详情
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> getNoteDetail(@PathVariable Long id, HttpServletRequest request) {
        Note note = noteService.getNoteDetail(id);
        if (note == null) {
            return Result.error("笔记不存在");
        }

        // 检查权限：只有作者或公开的笔记才能查看
        Long userId = getUserIdFromToken(request);
        if (!note.getIsPublic().equals(1) && !note.getUserId().equals(userId)) {
            return Result.error("笔记不存在");
        }

        // 增加浏览数
        noteService.increaseViewCount(id);

        Map<String, Object> data = new HashMap<>();
        data.put("note", note);

        // 获取点赞数
        data.put("likeCount", noteService.getLikeCount(id));

        // 检查当前用户是否已点赞
        if (userId != null) {
            data.put("isLiked", noteService.isLiked(id, userId));
        } else {
            data.put("isLiked", false);
        }

        // 获取评论列表
        List<NoteComment> comments = noteCommentService.getNoteComments(id);
        data.put("comments", comments);
        data.put("commentCount", comments.size());

        return Result.success(data);
    }

    /**
     * 获取我的笔记列表
     */
    @GetMapping("/my")
    public Result<Page<Note>> getMyNotes(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        Page<Note> page = noteService.getUserNotes(userId, pageNum, pageSize);
        return Result.success(page);
    }

    /**
     * 获取我的笔记评论列表
     */
    @GetMapping("/my/comments")
    public Result<Page<NoteComment>> getMyNoteComments(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String sortBy,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        Page<NoteComment> page = ((NoteCommentServiceImpl) noteCommentService).getUserCommentsByType(userId, pageNum, pageSize, sortBy);

        // 为每个评论填充笔记标题和作者信息
        List<NoteComment> comments = page.getRecords();
        if (comments != null && !comments.isEmpty()) {
            for (NoteComment comment : comments) {
                // 获取笔记标题
                if (comment.getNoteId() != null) {
                    Note note = noteService.getById(comment.getNoteId());
                    if (note != null) {
                        comment.setNoteTitle(note.getTitle());
                    }
                }
            }
        }

        return Result.success(page);
    }

    /**
     * 点赞笔记
     */
    @PostMapping("/{id}/like")
    public Result<String> likeNote(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        if (noteService.likeNote(id, userId)) {
            return Result.success("点赞成功");
        }
        return Result.error("操作失败");
    }

    /**
     * 取消点赞
     */
    @DeleteMapping("/{id}/like")
    public Result<String> unlikeNote(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        if (noteService.unlikeNote(id, userId)) {
            return Result.success("取消成功");
        }
        return Result.error("操作失败");
    }

    /**
     * 添加评论
     */
    @PostMapping("/{id}/comment")
    public Result<NoteComment> addComment(
            @PathVariable Long id,
            @RequestBody Map<String, Object> params,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        String content = (String) params.get("content");
        Long parentId = params.get("parentId") != null ? Long.parseLong(params.get("parentId").toString()) : null;

        if (content == null || content.trim().isEmpty()) {
            return Result.error("评论内容不能为空");
        }

        NoteComment comment = noteCommentService.addComment(id, userId, content, parentId);

        // 如果是回复评论，发送通知
        if (parentId != null) {
            noteCommentService.sendNoteCommentReplyNotification(parentId, userId);
        }

        return Result.success(comment);
    }

    /**
     * 删除评论
     */
    @DeleteMapping("/comment/{commentId}")
    public Result<String> deleteComment(@PathVariable Long commentId, HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        if (noteCommentService.deleteComment(commentId, userId)) {
            return Result.success("删除成功");
        }
        return Result.error("删除失败");
    }

    /**
     * 更新我的笔记评论
     */
    @PutMapping("/my/comments/{commentId}")
    public Result<String> updateMyNoteComment(
            @PathVariable Long commentId,
            @RequestBody Map<String, String> data,
            HttpServletRequest request) {
        Long userId = getUserIdFromToken(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        NoteComment comment = noteCommentService.getById(commentId);
        if (comment == null) {
            return Result.error("评论不存在");
        }

        // 验证所有权
        if (!comment.getUserId().equals(userId)) {
            return Result.error("无权修改他人评论");
        }

        String content = data.get("content");
        if (content == null || content.trim().isEmpty()) {
            return Result.error("评论内容不能为空");
        }

        comment.setContent(content.trim());
        noteCommentService.updateById(comment);

        return Result.success("评论修改成功");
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
