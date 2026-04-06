package com.reading.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.reading.system.entity.Book;

import java.util.List;

/**
 * 图书服务接口
 */
public interface BookService extends IService<Book> {
    
    /**
     * 上传图书
     */
    boolean uploadBook(Book book, String fileName);

    /**
     * 上传图书并解析章节内容
     */
    boolean uploadBookWithContent(Book book, String fileName, String filePath, String fileType);
    
    /**
     * 审核图书
     */
    boolean auditBook(Long bookId, Integer status, String remark);
    
    /**
     * 搜索图书
     */
    List<Book> searchBooks(String keyword, Long categoryId, String sortBy);
    
    /**
     * 获取推荐图书
     */
    List<Book> getRecommendedBooks(Long userId, int size);
    
    /**
     * 增加浏览次数
     */
    void increaseViewCount(Long bookId);
    
    /**
     * 增加下载次数
     */
    void increaseDownloadCount(Long bookId);

    /**
     * 更新书籍字数（从 book_content 表重新计算）
     */
    void updateWordCount(Long bookId);
}