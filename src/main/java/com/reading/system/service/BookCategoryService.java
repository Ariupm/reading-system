package com.reading.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.reading.system.entity.BookCategory;

import java.util.List;

/**
 * 图书分类服务接口
 */
public interface BookCategoryService extends IService<BookCategory> {

    /**
     * 获取分类树形结构
     */
    List<BookCategory> getCategoryTree();

    /**
     * 检查分类是否关联了图书
     */
    boolean hasBooksAssociated(Long categoryId);

    /**
     * 检查分类是否有子分类
     */
    boolean hasChildCategories(Long categoryId);

    /**
     * 将分类下的图书转移到新分类
     */
    boolean transferBooks(Long categoryId, Long targetCategoryId);

    /**
     * 更新分类排序
     */
    boolean updateSortOrder(List<com.reading.system.controller.BookCategoryController.SortRequest> sortRequests);

    /**
     * 获取分类统计信息
     */
    com.reading.system.controller.BookCategoryController.CategoryStats getCategoryStats();
}
