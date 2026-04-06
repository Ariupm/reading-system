package com.reading.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.reading.system.entity.Comment;

import java.util.List;
import java.util.Map;

/**
 * 评论服务接口
 */
public interface CommentService extends IService<Comment> {

    /**
     * 获取用户的评论列表（分页）
     */
    Page<Comment> getUserComments(Long userId, Integer pageNum, Integer pageSize);

    /**
     * 获取评论详情（包含图书信息）
     */
    Map<String, Object> getCommentDetailWithBook(Long commentId);

    /**
     * 删除用户评论（验证所有权）
     */
    boolean deleteUserComment(Long commentId, Long userId);

    /**
     * 获取评论收到的点赞总数
     */
    int getReceivedLikeCount(Long userId);

    /**
     * 获取评论回复列表
     */
    List<Comment> getCommentReplies(Long commentId);

    /**
     * 根据用户 ID 获取用户信息
     */
    com.reading.system.entity.User getUserById(Long userId);

    /**
     * 更新图书评分
     */
    void updateBookRating(Long bookId);

    /**
     * 根据父评论 ID 获取回复列表（分页）
     */
    Map<String, Object> getRepliesByParentId(Long parentId, Integer pageNum, Integer pageSize);

    /**
     * 获取用户个人评论统计
     */
    Map<String, Object> getUserCommentStats(Long userId);

    /**
     * 获取用户个人评论列表（带筛选和排序）
     */
    Page<Comment> getUserCommentList(Long userId, Integer pageNum, Integer pageSize, String type, String sortBy);

    /**
     * 发送评论回复通知
     */
    void sendCommentReplyNotification(Long commentId, Long replyUserId);

    /**
     * 发送评论点赞通知
     */
    void sendCommentLikeNotification(Long commentId, Long likeUserId);
}