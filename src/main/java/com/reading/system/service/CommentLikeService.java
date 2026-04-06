package com.reading.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.reading.system.entity.CommentLike;

/**
 * 评论点赞服务接口
 */
public interface CommentLikeService extends IService<CommentLike> {

    /**
     * 点赞评论
     */
    boolean likeComment(Long userId, Long commentId);

    /**
     * 取消点赞
     */
    boolean unlikeComment(Long userId, Long commentId);

    /**
     * 检查是否已点赞
     */
    boolean hasLiked(Long userId, Long commentId);

    /**
     * 获取评论点赞数
     */
    int getLikeCount(Long commentId);
}
