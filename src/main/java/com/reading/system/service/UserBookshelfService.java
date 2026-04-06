package com.reading.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.reading.system.entity.UserBookshelf;

import java.util.List;

/**
 * 用户书架服务接口
 */
public interface UserBookshelfService extends IService<UserBookshelf> {
    
    /**
     * 添加图书到书架
     */
    boolean addToBookshelf(Long userId, Long bookId);
    
    /**
     * 从书架移除图书
     */
    boolean removeFromBookshelf(Long userId, Long bookId);
    
    /**
     * 获取用户书架列表
     */
    List<UserBookshelf> getUserBookshelf(Long userId);
    
    /**
     * 检查图书是否在书架中
     */
    boolean isInBookshelf(Long userId, Long bookId);
}