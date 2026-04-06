package com.reading.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.reading.system.entity.NoteComment;

import java.util.List;

/**
 * 心情笔记评论服务接口
 */
public interface NoteCommentService extends IService<NoteComment> {

    /**
     * 获取笔记的评论列表
     */
    List<NoteComment> getNoteComments(Long noteId);

    /**
     * 获取用户的评论列表
     */
    Page<NoteComment> getUserComments(Long userId, Integer pageNum, Integer pageSize);

    /**
     * 根据类型和排序获取用户评论列表
     */
    Page<NoteComment> getUserCommentsByType(Long userId, Integer pageNum, Integer pageSize, String sortBy);

    /**
     * 添加评论
     */
    NoteComment addComment(Long noteId, Long userId, String content, Long parentId);

    /**
     * 删除评论
     */
    boolean deleteComment(Long commentId, Long userId);

    /**
     * 获取笔记的评论总数
     */
    int getCommentCount(Long noteId);

    /**
     * 发送笔记评论回复通知
     */
    void sendNoteCommentReplyNotification(Long commentId, Long replyUserId);

    /**
     * 发送笔记评论点赞通知
     */
    void sendNoteCommentLikeNotification(Long commentId, Long likeUserId);
}
