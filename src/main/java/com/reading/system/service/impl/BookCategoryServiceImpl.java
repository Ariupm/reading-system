package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.Book;
import com.reading.system.entity.BookCategory;
import com.reading.system.mapper.BookCategoryMapper;
import com.reading.system.service.BookCategoryService;
import com.reading.system.service.BookService;
import com.reading.system.controller.BookCategoryController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 图书分类服务实现类
 */
@Service
public class BookCategoryServiceImpl extends ServiceImpl<BookCategoryMapper, BookCategory> implements BookCategoryService {

    @Autowired
    private BookService bookService;

    @Override
    public List<BookCategory> getCategoryTree() {
        // 获取所有分类
        List<BookCategory> allCategories = this.list();

        // 构建树形结构
        Map<Long, BookCategory> categoryMap = new HashMap<>();
        List<BookCategory> rootCategories = new ArrayList<>();

        // 先将所有分类放入 map 中，并初始化 bookCount
        for (BookCategory category : allCategories) {
            categoryMap.put(category.getId(), category);
            if (category.getChildren() == null) {
                category.setChildren(new ArrayList<>());
            }
            // 查询该分类下的图书数量
            QueryWrapper<Book> bookQuery = new QueryWrapper<>();
            bookQuery.eq("category_id", category.getId());
            bookQuery.eq("deleted", 0);
            category.setBookCount(bookService.count(bookQuery));
        }

        // 构建父子关系
        for (BookCategory category : allCategories) {
            if (category.getParentId() == null || category.getParentId() == 0) {
                rootCategories.add(category);
            } else {
                BookCategory parent = categoryMap.get(category.getParentId());
                if (parent != null && parent.getChildren() != null) {
                    parent.getChildren().add(category);
                }
            }
        }

        return rootCategories;
    }

    @Override
    public boolean hasBooksAssociated(Long categoryId) {
        // 查询是否有图书关联该分类
        QueryWrapper<Book> wrapper = new QueryWrapper<>();
        wrapper.eq("category_id", categoryId);
        wrapper.eq("deleted", 0);
        return bookService.count(wrapper) > 0;
    }

    @Override
    public boolean hasChildCategories(Long categoryId) {
        // 查询是否有子分类
        QueryWrapper<BookCategory> wrapper = new QueryWrapper<>();
        wrapper.eq("parent_id", categoryId);
        wrapper.eq("deleted", 0);
        return this.count(wrapper) > 0;
    }

    @Override
    public boolean transferBooks(Long categoryId, Long targetCategoryId) {
        // 将该分类下的图书转移到新分类
        QueryWrapper<Book> wrapper = new QueryWrapper<>();
        wrapper.eq("category_id", categoryId);

        List<Book> books = bookService.list(wrapper);
        if (books.isEmpty()) {
            return true;
        }

        for (Book book : books) {
            book.setCategoryId(targetCategoryId);
            bookService.updateById(book);
        }
        return true;
    }

    @Override
    public boolean updateSortOrder(List<BookCategoryController.SortRequest> sortRequests) {
        if (sortRequests == null || sortRequests.isEmpty()) {
            return false;
        }

        try {
            for (BookCategoryController.SortRequest request : sortRequests) {
                BookCategory category = new BookCategory();
                category.setId(request.getId());
                category.setSortOrder(request.getSortOrder());
                this.updateById(category);
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public BookCategoryController.CategoryStats getCategoryStats() {
        BookCategoryController.CategoryStats stats = new BookCategoryController.CategoryStats();

        QueryWrapper<BookCategory> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("deleted", 0);

        // 总分类数
        long total = this.count(queryWrapper);
        stats.setTotalCategories(total);

        // 顶级分类数
        QueryWrapper<BookCategory> topLevelQuery = new QueryWrapper<>();
        topLevelQuery.eq("deleted", 0).and(w -> w.eq("parent_id", 0).or().isNull("parent_id"));
        long topLevel = this.count(topLevelQuery);
        stats.setTopLevelCategories(topLevel);

        // 子分类数
        stats.setSubCategories(total - topLevel);

        // 有关联图书的分类数
        List<BookCategory> allCategories = this.list();
        long categoriesWithBooks = 0;
        for (BookCategory category : allCategories) {
            if (hasBooksAssociated(category.getId())) {
                categoriesWithBooks++;
            }
        }
        stats.setCategoriesWithBooks(categoriesWithBooks);

        return stats;
    }
}
