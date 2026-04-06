package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.Note;
import com.reading.system.entity.NoteComment;
import com.reading.system.entity.NoteLike;
import com.reading.system.entity.User;
import com.reading.system.mapper.NoteMapper;
import com.reading.system.service.NoteCommentService;
import com.reading.system.service.NoteLikeService;
import com.reading.system.service.NoteService;
import com.reading.system.service.NotificationService;
import com.reading.system.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 心情笔记服务实现类
 */
@Service
public class NoteServiceImpl extends ServiceImpl<NoteMapper, Note> implements NoteService {

    @Autowired
    private NoteLikeService noteLikeService;

    @Autowired
    private UserService userService;

    @Autowired
    private NoteCommentService noteCommentService;

    @Autowired
    private NotificationService notificationService;

    @Override
    public Page<Note> getUserNotes(Long userId, Integer pageNum, Integer pageSize) {
        Page<Note> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Note> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.orderByDesc("created_time");
        return this.page(page, wrapper);
    }

    @Override
    public Page<Map<String, Object>> getPublicNotes(Integer pageNum, Integer pageSize, String keyword, String sortBy) {
        Page<Note> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Note> wrapper = new QueryWrapper<>();
        wrapper.eq("is_public", 1);
        wrapper.eq("status", 1);

        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like("title", keyword)
                    .or().like("content", keyword)
                    .or().like("tags", keyword));
        }

        if ("hot".equals(sortBy)) {
            wrapper.orderByDesc("view_count", "like_count");
        } else {
            wrapper.orderByDesc("created_time");
        }

        Page<Note> notePage = this.page(page, wrapper);

        // 转换为包含作者信息的 Map 列表
        Page<Map<String, Object>> resultPage = new Page<>(pageNum, pageSize);
        resultPage.setTotal(notePage.getTotal());
        resultPage.setRecords(notePage.getRecords().stream().map(note -> {
            Map<String, Object> noteMap = new HashMap<>();
            noteMap.put("id", note.getId());
            noteMap.put("title", note.getTitle());
            noteMap.put("content", note.getContent());
            noteMap.put("tags", note.getTags());
            noteMap.put("isPublic", note.getIsPublic());
            noteMap.put("status", note.getStatus());
            noteMap.put("viewCount", note.getViewCount());
            noteMap.put("likeCount", note.getLikeCount());
            // 获取评论数量
            noteMap.put("commentCount", noteCommentService.getCommentCount(note.getId()));
            noteMap.put("createdTime", note.getCreatedTime());
            noteMap.put("updatedTime", note.getUpdatedTime());

            // 获取作者信息
            User author = userService.getById(note.getUserId());
            if (author != null) {
                noteMap.put("authorName", author.getNickname() != null ? author.getNickname() : author.getUsername());
                noteMap.put("authorAvatar", author.getAvatar());
            } else {
                noteMap.put("authorName", "匿名");
                noteMap.put("authorAvatar", null);
            }

            return noteMap;
        }).collect(Collectors.toList()));

        return resultPage;
    }

    @Override
    public Note getNoteDetail(Long id) {
        return this.getById(id);
    }

    @Override
    @Transactional
    public void increaseViewCount(Long id) {
        Note note = this.getById(id);
        if (note != null) {
            note.setViewCount(note.getViewCount() + 1);
            this.updateById(note);
        }
    }

    @Override
    @Transactional
    public boolean likeNote(Long noteId, Long userId) {
        // 检查是否已点赞
        QueryWrapper<NoteLike> wrapper = new QueryWrapper<>();
        wrapper.eq("note_id", noteId).eq("user_id", userId);
        if (noteLikeService.getBaseMapper().selectOne(wrapper) != null) {
            return false;
        }

        // 添加点赞记录
        NoteLike noteLike = new NoteLike();
        noteLike.setNoteId(noteId);
        noteLike.setUserId(userId);
        noteLikeService.save(noteLike);

        // 更新笔记点赞数
        Note note = this.getById(noteId);
        if (note != null) {
            note.setLikeCount(note.getLikeCount() + 1);
            this.updateById(note);

            // 发送点赞通知（排除自己赞自己的情况）
            if (!note.getUserId().equals(userId)) {
                sendNoteLikeNotification(noteId, userId);
            }
        }

        return true;
    }

    /**
     * 发送笔记点赞通知
     */
    private void sendNoteLikeNotification(Long noteId, Long likeUserId) {
        try {
            // 获取笔记
            Note note = this.getById(noteId);
            if (note == null) {
                return;
            }

            // 获取点赞用户的昵称
            User likeUser = userService.getById(likeUserId);
            String likeUserNickname = likeUser != null ? likeUser.getNickname() : "某用户";

            // 构建通知内容
            String title = "点赞提醒";
            String message = "用户\"" + likeUserNickname + "\"赞了您的笔记《" + note.getTitle() + "》";

            // 发送通知
            notificationService.createNotification(note.getUserId(), "like", title, message);
        } catch (Exception e) {
            // 记录日志但不影响主流程
            e.printStackTrace();
        }
    }

    @Override
    @Transactional
    public boolean unlikeNote(Long noteId, Long userId) {
        // 删除点赞记录
        QueryWrapper<NoteLike> wrapper = new QueryWrapper<>();
        wrapper.eq("note_id", noteId).eq("user_id", userId);
        boolean removed = noteLikeService.remove(wrapper);

        if (removed) {
            // 更新笔记点赞数
            Note note = this.getById(noteId);
            if (note != null && note.getLikeCount() > 0) {
                note.setLikeCount(note.getLikeCount() - 1);
                this.updateById(note);
            }
        }

        return removed;
    }

    @Override
    public boolean isLiked(Long noteId, Long userId) {
        QueryWrapper<NoteLike> wrapper = new QueryWrapper<>();
        wrapper.eq("note_id", noteId).eq("user_id", userId);
        return noteLikeService.getBaseMapper().selectOne(wrapper) != null;
    }

    @Override
    public int getLikeCount(Long noteId) {
        QueryWrapper<NoteLike> wrapper = new QueryWrapper<>();
        wrapper.eq("note_id", noteId);
        return Math.toIntExact(noteLikeService.getBaseMapper().selectCount(wrapper));
    }
}
