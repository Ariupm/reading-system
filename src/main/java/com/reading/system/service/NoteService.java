package com.reading.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.reading.system.entity.Note;
import java.util.Map;

/**
 * 心情笔记服务接口
 */
public interface NoteService extends IService<Note> {

    /**
     * 获取用户的心情笔记列表
     */
    Page<Note> getUserNotes(Long userId, Integer pageNum, Integer pageSize);

    /**
     * 获取公开的心情笔记列表（心情广场）
     */
    Page<Map<String, Object>> getPublicNotes(Integer pageNum, Integer pageSize, String keyword, String sortBy);

    /**
     * 获取笔记详情
     */
    Note getNoteDetail(Long id);

    /**
     * 增加浏览数
     */
    void increaseViewCount(Long id);

    /**
     * 点赞笔记
     */
    boolean likeNote(Long noteId, Long userId);

    /**
     * 取消点赞
     */
    boolean unlikeNote(Long noteId, Long userId);

    /**
     * 检查是否已点赞
     */
    boolean isLiked(Long noteId, Long userId);

    /**
     * 获取笔记点赞数
     */
    int getLikeCount(Long noteId);
}
