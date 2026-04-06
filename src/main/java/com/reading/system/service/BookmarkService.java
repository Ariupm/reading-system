package com.reading.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.reading.system.entity.Bookmark;

import java.util.List;
import java.util.Map;

/**
 * 书签服务接口
 */
public interface BookmarkService extends IService<Bookmark> {

    /**
     * 添加书签
     */
    boolean addBookmark(Long userId, Long bookId, String chapterTitle, Integer pageNumber, Integer position, String note);

    /**
     * 删除书签
     */
    boolean deleteBookmark(Long bookmarkId);

    /**
     * 获取用户的书签列表
     */
    List<Bookmark> getUserBookmarks(Long userId, Long bookId);

    /**
     * 检查是否已存在书签
     */
    Bookmark getExistingBookmark(Long userId, Long bookId, String chapterTitle);

    /**
     * 获取用户的书签数量
     */
    int getUserBookmarkCount(Long userId);

    /**
     * 分页获取用户的书签列表
     */
    Page<Bookmark> getUserBookmarksWithPagination(Long userId, Page<Bookmark> page);

    /**
     * 获取书签列表并关联图书信息
     */
    List<Map<String, Object>> getBookmarksWithBookInfo(List<Bookmark> bookmarks);
}
