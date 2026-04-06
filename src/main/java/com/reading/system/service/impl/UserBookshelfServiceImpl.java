package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.Book;
import com.reading.system.entity.UserBookshelf;
import com.reading.system.mapper.UserBookshelfMapper;
import com.reading.system.service.BookService;
import com.reading.system.service.UserBookshelfService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户书架服务实现类
 */
@Service
public class UserBookshelfServiceImpl extends ServiceImpl<UserBookshelfMapper, UserBookshelf> implements UserBookshelfService {
    
    @Autowired
    private BookService bookService;
    
    @Override
    public boolean addToBookshelf(Long userId, Long bookId) {
        // 检查图书是否存在且已发布
        Book book = bookService.getById(bookId);
        if (book == null || !book.getStatus().equals(1)) {
            return false;
        }
        
        // 检查是否已添加
        if (isInBookshelf(userId, bookId)) {
            return true; // 已存在，返回成功
        }
        
        UserBookshelf bookshelf = new UserBookshelf();
        bookshelf.setUserId(userId);
        bookshelf.setBookId(bookId);
        return this.save(bookshelf);
    }
    
    @Override
    public boolean removeFromBookshelf(Long userId, Long bookId) {
        QueryWrapper<UserBookshelf> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.eq("book_id", bookId);
        return this.remove(wrapper);
    }
    
    @Override
    public List<UserBookshelf> getUserBookshelf(Long userId) {
        QueryWrapper<UserBookshelf> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.eq("deleted", 0);
        wrapper.orderByDesc("created_time");

        List<UserBookshelf> bookshelfList = this.list(wrapper);

        // 填充图书信息
        for (UserBookshelf item : bookshelfList) {
            Book book = bookService.getById(item.getBookId());
            item.setBook(book);
        }

        return bookshelfList;
    }
    
    @Override
    public boolean isInBookshelf(Long userId, Long bookId) {
        QueryWrapper<UserBookshelf> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.eq("book_id", bookId);
        wrapper.eq("deleted", 0);
        return this.count(wrapper) > 0;
    }
}