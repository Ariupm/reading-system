package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.Comment;
import com.reading.system.entity.CommentLike;
import com.reading.system.mapper.CommentLikeMapper;
import com.reading.system.service.CommentLikeService;
import com.reading.system.service.CommentService;
import com.reading.system.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 评论点赞服务实现类
 */
@Service
public class CommentLikeServiceImpl extends ServiceImpl<CommentLikeMapper, CommentLike> implements CommentLikeService {

    @Autowired
    private CommentService commentService;

    @Autowired
    private NotificationService notificationService;

    @Override
    @Transactional
    public boolean likeComment(Long userId, Long commentId) {
        // 检查是否已点赞
        if (hasLiked(userId, commentId)) {
            return false;
        }

        // 添加点赞记录
        CommentLike commentLike = new CommentLike();
        commentLike.setCommentId(commentId);
        commentLike.setUserId(userId);
        commentLike.setCreatedTime(LocalDateTime.now());
        save(commentLike);

        // 更新评论点赞数
        Comment comment = commentService.getById(commentId);
        if (comment != null) {
            comment.setLikeCount(comment.getLikeCount() + 1);
            commentService.updateById(comment);

            // 发送点赞通知（排除自己赞自己的情况）
            if (!comment.getUserId().equals(userId)) {
                commentService.sendCommentLikeNotification(commentId, userId);
            }
        }

        return true;
    }

    @Override
    @Transactional
    public boolean unlikeComment(Long userId, Long commentId) {
        // 删除点赞记录
        QueryWrapper<CommentLike> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).eq("comment_id", commentId);
        boolean removed = remove(wrapper);

        if (removed) {
            // 更新评论点赞数
            Comment comment = commentService.getById(commentId);
            if (comment != null && comment.getLikeCount() > 0) {
                comment.setLikeCount(comment.getLikeCount() - 1);
                commentService.updateById(comment);
            }
        }

        return removed;
    }

    @Override
    public boolean hasLiked(Long userId, Long commentId) {
        QueryWrapper<CommentLike> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).eq("comment_id", commentId);
        return count(wrapper) > 0;
    }

    @Override
    public int getLikeCount(Long commentId) {
        QueryWrapper<CommentLike> wrapper = new QueryWrapper<>();
        wrapper.eq("comment_id", commentId);
        return Math.toIntExact(count(wrapper));
    }
}
