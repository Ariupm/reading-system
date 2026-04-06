package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.Book;
import com.reading.system.entity.Bookmark;
import com.reading.system.mapper.BookmarkMapper;
import com.reading.system.service.BookmarkService;
import com.reading.system.service.BookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 书签服务实现类
 */
@Service
public class BookmarkServiceImpl extends ServiceImpl<BookmarkMapper, Bookmark> implements BookmarkService {

    @Autowired
    private BookService bookService;

    @Value("${server.port:8080}")
    private String serverPort;

    @Override
    public boolean addBookmark(Long userId, Long bookId, String chapterTitle, Integer pageNumber, Integer position, String note) {
        // 检查是否已存在相同位置的书签
        Bookmark existing = getExistingBookmark(userId, bookId, chapterTitle);
        if (existing != null) {
            // 更新现有书签
            existing.setPageNumber(pageNumber);
            existing.setPosition(position);
            existing.setNote(note);
            return updateById(existing);
        }

        // 创建新书签
        Bookmark bookmark = new Bookmark();
        bookmark.setUserId(userId);
        bookmark.setBookId(bookId);
        bookmark.setChapterTitle(chapterTitle);
        bookmark.setPageNumber(pageNumber);
        bookmark.setPosition(position);
        bookmark.setNote(note);
        bookmark.setCreatedTime(LocalDateTime.now());
        bookmark.setDeleted(0);

        return save(bookmark);
    }

    @Override
    public boolean deleteBookmark(Long bookmarkId) {
        return removeById(bookmarkId);
    }

    @Override
    public List<Bookmark> getUserBookmarks(Long userId, Long bookId) {
        QueryWrapper<Bookmark> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        if (bookId != null) {
            wrapper.eq("book_id", bookId);
        }
        wrapper.orderByDesc("created_time");
        return list(wrapper);
    }

    @Override
    public Bookmark getExistingBookmark(Long userId, Long bookId, String chapterTitle) {
        QueryWrapper<Bookmark> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
               .eq("book_id", bookId)
               .eq("chapter_title", chapterTitle);
        return getOne(wrapper);
    }

    @Override
    public int getUserBookmarkCount(Long userId) {
        QueryWrapper<Bookmark> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        return Math.toIntExact(count(wrapper));
    }

    @Override
    public Page<Bookmark> getUserBookmarksWithPagination(Long userId, Page<Bookmark> page) {
        QueryWrapper<Bookmark> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.orderByDesc("created_time");
        return page(page, wrapper);
    }

    @Override
    public List<Map<String, Object>> getBookmarksWithBookInfo(List<Bookmark> bookmarks) {
        return bookmarks.stream().map(bookmark -> {
            Map<String, Object> result = new HashMap<>();
            result.put("id", bookmark.getId());
            result.put("bookId", bookmark.getBookId());
            result.put("chapterTitle", bookmark.getChapterTitle());
            result.put("pageNumber", bookmark.getPageNumber());
            result.put("position", bookmark.getPosition());
            result.put("createdTime", bookmark.getCreatedTime());

            // 获取图书信息
            Book book = bookService.getById(bookmark.getBookId());
            if (book != null) {
                result.put("bookTitle", book.getTitle());
                // 生成完整的封面图片 URL
                String coverImage = book.getCoverImage();
                if (coverImage != null && !coverImage.isEmpty()) {
                    result.put("bookCover", "http://localhost:" + serverPort + "/api/uploads/" + coverImage);
                } else {
                    result.put("bookCover", null);
                }
            } else {
                result.put("bookTitle", "未知图书");
                result.put("bookCover", null);
            }

            return result;
        }).collect(Collectors.toList());
    }
}
