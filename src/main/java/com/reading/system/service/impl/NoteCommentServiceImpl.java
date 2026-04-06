package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.NoteComment;
import com.reading.system.entity.User;
import com.reading.system.mapper.NoteCommentMapper;
import com.reading.system.mapper.UserMapper;
import com.reading.system.service.NoteCommentService;
import com.reading.system.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 心情笔记评论服务实现类
 */
@Service
public class NoteCommentServiceImpl extends ServiceImpl<NoteCommentMapper, NoteComment> implements NoteCommentService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private NotificationService notificationService;

    @Override
    public List<NoteComment> getNoteComments(Long noteId) {
        QueryWrapper<NoteComment> wrapper = new QueryWrapper<>();
        wrapper.eq("note_id", noteId)
                .eq("status", 1)
                .orderByDesc("created_time");
        List<NoteComment> comments = this.list(wrapper);

        // 为每个评论填充用户名
        if (comments != null && !comments.isEmpty()) {
            for (NoteComment comment : comments) {
                if (comment.getUserId() != null) {
                    User user = userMapper.selectById(comment.getUserId());
                    if (user != null) {
                        comment.setAuthorName(user.getNickname());
                    }
                }
            }
        }

        return comments;
    }

    @Override
    public Page<NoteComment> getUserComments(Long userId, Integer pageNum, Integer pageSize) {
        return getUserCommentsByType(userId, pageNum, pageSize, null);
    }

    /**
     * 根据类型和排序获取用户评论列表
     */
    public Page<NoteComment> getUserCommentsByType(Long userId, Integer pageNum, Integer pageSize, String sortBy) {
        Page<NoteComment> page = new Page<>(pageNum, pageSize);
        QueryWrapper<NoteComment> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .ne("status", 2); // 排除已删除的评论

        // 根据排序方式排序
        if ("likes".equals(sortBy)) {
            wrapper.orderByDesc("like_count");
        } else {
            wrapper.orderByDesc("created_time");
        }
        return this.page(page, wrapper);
    }

    @Override
    @Transactional
    public NoteComment addComment(Long noteId, Long userId, String content, Long parentId) {
        NoteComment comment = new NoteComment();
        comment.setNoteId(noteId);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setParentId(parentId != null ? parentId : 0L);
        comment.setStatus(1);
        comment.setLikeCount(0);

        this.save(comment);
        return comment;
    }

    @Override
    @Transactional
    public boolean deleteComment(Long commentId, Long userId) {
        NoteComment comment = this.getById(commentId);
        if (comment == null || !comment.getUserId().equals(userId)) {
            return false;
        }

        // 逻辑删除：status=2 表示已删除
        comment.setStatus(2);
        return this.updateById(comment);
    }

    @Override
    public int getCommentCount(Long noteId) {
        QueryWrapper<NoteComment> wrapper = new QueryWrapper<>();
        wrapper.eq("note_id", noteId)
                .eq("status", 1);
        return Math.toIntExact(this.count(wrapper));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendNoteCommentReplyNotification(Long commentId, Long replyUserId) {
        try {
            // 获取原评论
            NoteComment comment = this.getById(commentId);
            if (comment == null || comment.getParentId() == null) {
                return;
            }

            // 获取父评论（被回复的评论）
            NoteComment parentComment = this.getById(comment.getParentId());
            if (parentComment == null) {
                return;
            }

            // 获取回复用户的昵称
            User replyUser = userMapper.selectById(replyUserId);
            String replyUserNickname = replyUser != null ? replyUser.getNickname() : "某用户";

            // 构建通知内容
            String title = "新回复提醒";
            String message = "用户\"" + replyUserNickname + "\"回复了您的笔记评论";

            // 发送通知
            notificationService.createNotification(parentComment.getUserId(), "comment", title, message);
        } catch (Exception e) {
            // 记录日志但不影响主流程
            e.printStackTrace();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendNoteCommentLikeNotification(Long commentId, Long likeUserId) {
        try {
            // 获取原评论
            NoteComment comment = this.getById(commentId);
            if (comment == null) {
                return;
            }

            // 获取点赞用户的昵称
            User likeUser = userMapper.selectById(likeUserId);
            String likeUserNickname = likeUser != null ? likeUser.getNickname() : "某用户";

            // 构建通知内容
            String title = "点赞提醒";
            String message = "用户\"" + likeUserNickname + "\"赞了您的笔记评论";

            // 发送通知
            notificationService.createNotification(comment.getUserId(), "like", title, message);
        } catch (Exception e) {
            // 记录日志但不影响主流程
            e.printStackTrace();
        }
    }
}
