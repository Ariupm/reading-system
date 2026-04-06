package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.Book;
import com.reading.system.entity.BookContent;
import com.reading.system.mapper.BookMapper;
import com.reading.system.service.BookContentService;
import com.reading.system.service.BookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.List;

/**
 * 图书服务实现类
 */
@Service
public class BookServiceImpl extends ServiceImpl<BookMapper, Book> implements BookService {

    @Autowired
    private BookContentService bookContentService;

    @Override
    public boolean uploadBook(Book book, String fileName) {
        book.setFilePath(fileName);
        book.setStatus(0); // 待审核状态

        // 设置默认值
        if (book.getViewCount() == null) {
            book.setViewCount(0);
        }
        if (book.getDownloadCount() == null) {
            book.setDownloadCount(0);
        }
        if (book.getRating() == null) {
            book.setRating(new java.math.BigDecimal("0.0"));
        }
        if (book.getRatingCount() == null) {
            book.setRatingCount(0);
        }
        if (book.getDeleted() == null) {
            book.setDeleted(0);
        }

        return this.save(book);
    }

    @Override
    public boolean uploadBookWithContent(Book book, String fileName, String filePath, String fileType) {
        // 先保存图书信息
        boolean saved = uploadBook(book, fileName);
        if (!saved) {
            return false;
        }

        // 解析章节内容（支持 txt 和 docx 文件）
        if ("txt".equalsIgnoreCase(fileType) || "docx".equalsIgnoreCase(fileType)) {
            int totalWordCount = bookContentService.parseAndSaveContent(book.getId(), filePath, fileType);
            // 更新图书的字数
            if (totalWordCount > 0) {
                book.setWordCount(totalWordCount);
                this.updateById(book);
            }
        }

        return true;
    }
    
    @Override
    public boolean auditBook(Long bookId, Integer status, String remark) {
        Book book = this.getById(bookId);
        if (book == null) {
            return false;
        }
        
        book.setStatus(status);
        return this.updateById(book);
    }
    
    @Override
    public List<Book> searchBooks(String keyword, Long categoryId, String sortBy) {
        QueryWrapper<Book> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1); // 只搜索已发布的图书

        // 全文检索：支持书名、作者、描述
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like("title", keyword)
                    .or().like("author", keyword)
                    .or().like("description", keyword));
        }

        if (categoryId != null) {
            wrapper.eq("category_id", categoryId);
        }

        // 支持多种排序方式
        if ("popular".equals(sortBy)) {
            wrapper.orderByDesc("view_count");
        } else if ("rating".equals(sortBy)) {
            wrapper.orderByDesc("rating");
        } else if ("downloads".equals(sortBy)) {
            wrapper.orderByDesc("download_count");
        } else {
            // 默认按发布时间排序
            wrapper.orderByDesc("created_time");
        }

        return this.list(wrapper);
    }
    
    @Override
    public List<Book> getRecommendedBooks(Long userId, int size) {
        // 简单的推荐算法：按评分和浏览量排序
        QueryWrapper<Book> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1);
        wrapper.orderByDesc("rating", "view_count");
        Page<Book> page = new Page<>(1, size);
        return this.page(page, wrapper).getRecords();
    }
    
    @Override
    public void increaseViewCount(Long bookId) {
        Book book = this.getById(bookId);
        if (book != null) {
            book.setViewCount(book.getViewCount() + 1);
            this.updateById(book);
        }
    }
    
    @Override
    public void increaseDownloadCount(Long bookId) {
        Book book = this.getById(bookId);
        if (book != null) {
            book.setDownloadCount(book.getDownloadCount() + 1);
            this.updateById(book);
        }
    }

    @Override
    public void updateWordCount(Long bookId) {
        Integer totalWords = bookContentService.getTotalWordCount(bookId);
        if (totalWords != null) {
            Book book = this.getById(bookId);
            if (book != null) {
                book.setWordCount(totalWords);
                this.updateById(book);
            }
        }
    }
}