package com.reading.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.reading.system.common.Result;
import com.reading.system.entity.BookCategory;
import com.reading.system.service.BookCategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 图书分类管理控制器
 */
@RestController
@RequestMapping("/admin/categories")
public class BookCategoryController {

    @Autowired
    private BookCategoryService bookCategoryService;

    /**
     * 获取分类列表（分页）
     */
    @GetMapping
    public Result<Page<BookCategory>> getCategoryList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer parentId) {
        
        Page<BookCategory> page = new Page<>(pageNum, pageSize);
        QueryWrapper<BookCategory> queryWrapper = new QueryWrapper<>();
        
        if (keyword != null && !keyword.isEmpty()) {
            queryWrapper.like("name", keyword).or().like("description", keyword);
        }
        
        if (parentId != null) {
            queryWrapper.eq("parent_id", parentId);
        }
        
        queryWrapper.orderByAsc("sort_order");
        
        Page<BookCategory> result = bookCategoryService.page(page, queryWrapper);
        return Result.success(result);
    }

    /**
     * 获取所有分类（树形结构）
     */
    @GetMapping("/tree")
    public Result<List<BookCategory>> getCategoryTree() {
        List<BookCategory> categories = bookCategoryService.getCategoryTree();
        return Result.success(categories);
    }

    /**
     * 获取分类详情
     */
    @GetMapping("/{id}")
    public Result<BookCategory> getCategoryById(@PathVariable Long id) {
        BookCategory category = bookCategoryService.getById(id);
        if (category == null) {
            return Result.error("分类不存在");
        }
        return Result.success(category);
    }

    /**
     * 创建分类
     */
    @PostMapping
    public Result<String> createCategory(@RequestBody BookCategory category) {
        // 验证分类名称唯一性
        QueryWrapper<BookCategory> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("name", category.getName());
        if (bookCategoryService.count(queryWrapper) > 0) {
            return Result.error("分类名称已存在");
        }
        
        if (bookCategoryService.save(category)) {
            return Result.success("分类创建成功");
        }
        return Result.error("分类创建失败");
    }

    /**
     * 更新分类
     */
    @PutMapping("/{id}")
    public Result<String> updateCategory(@PathVariable Long id, @RequestBody BookCategory category) {
        category.setId(id);
        
        // 验证分类名称唯一性（排除自己）
        QueryWrapper<BookCategory> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("name", category.getName()).ne("id", id);
        if (bookCategoryService.count(queryWrapper) > 0) {
            return Result.error("分类名称已存在");
        }
        
        if (bookCategoryService.updateById(category)) {
            return Result.success("分类更新成功");
        }
        return Result.error("分类更新失败");
    }

    /**
     * 删除分类（支持图书转移）
     */
    @DeleteMapping("/{id}")
    public Result<String> deleteCategory(@PathVariable Long id,
                                         @RequestParam(required = false) Long targetCategoryId) {
        // 检查是否有子分类
        if (bookCategoryService.hasChildCategories(id)) {
            return Result.error("该分类下还有子分类，无法删除");
        }

        // 检查是否有图书关联
        if (bookCategoryService.hasBooksAssociated(id)) {
            if (targetCategoryId == null) {
                // 返回错误，前端显示转移对话框
                return Result.error("该分类下有关联的图书，请先选择目标分类进行转移");
            }
            if (targetCategoryId.equals(id)) {
                return Result.error("不能将图书转移到同一分类");
            }
            // 转移图书
            if (!bookCategoryService.transferBooks(id, targetCategoryId)) {
                return Result.error("图书转移失败");
            }
        }

        if (bookCategoryService.removeById(id)) {
            return Result.success("分类删除成功");
        }
        return Result.error("分类删除失败");
    }

    /**
     * 转移分类下的图书
     */
    @PostMapping("/{id}/transfer-books")
    public Result<String> transferBooks(@PathVariable Long id,
                                        @RequestParam Long targetCategoryId) {
        if (targetCategoryId == null) {
            return Result.error("目标分类不能为空");
        }
        if (targetCategoryId.equals(id)) {
            return Result.error("不能将图书转移到同一分类");
        }
        if (!bookCategoryService.hasBooksAssociated(id)) {
            return Result.success("该分类下没有图书，无需转移");
        }
        if (bookCategoryService.transferBooks(id, targetCategoryId)) {
            return Result.success("图书转移成功");
        }
        return Result.error("图书转移失败");
    }

    /**
     * 检查分类是否有关联图书
     */
    @GetMapping("/{id}/has-books")
    public Result<Boolean> hasBooks(@PathVariable Long id) {
        boolean hasBooks = bookCategoryService.hasBooksAssociated(id);
        return Result.success(hasBooks);
    }

    /**
     * 恢复已删除的分类
     */
    @PutMapping("/{id}/restore")
    public Result<String> restoreCategory(@PathVariable Long id) {
        BookCategory category = bookCategoryService.getById(id);
        if (category == null) {
            return Result.error("分类不存在");
        }
        category.setDeleted(0);
        if (bookCategoryService.updateById(category)) {
            return Result.success("分类恢复成功");
        }
        return Result.error("分类恢复失败");
    }

    /**
     * 批量删除分类
     */
    @DeleteMapping("/batch")
    public Result<String> batchDeleteCategories(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的分类");
        }
        
        // 检查每个分类是否可以删除
        for (Long id : ids) {
            QueryWrapper<BookCategory> childQuery = new QueryWrapper<>();
            childQuery.eq("parent_id", id);
            if (bookCategoryService.count(childQuery) > 0) {
                BookCategory category = bookCategoryService.getById(id);
                return Result.error("分类\"" + category.getName() + "\"下还有子分类，无法删除");
            }
            
            if (bookCategoryService.hasBooksAssociated(id)) {
                BookCategory category = bookCategoryService.getById(id);
                return Result.error("分类\"" + category.getName() + "\"下有关联的图书，无法删除");
            }
        }
        
        if (bookCategoryService.removeBatchByIds(ids)) {
            return Result.success("批量删除成功");
        }
        return Result.error("批量删除失败");
    }

    /**
     * 更新分类排序
     */
    @PutMapping("/sort")
    public Result<String> updateSortOrder(@RequestBody List<SortRequest> sortRequests) {
        if (sortRequests == null || sortRequests.isEmpty()) {
            return Result.error("排序数据不能为空");
        }
        
        boolean success = bookCategoryService.updateSortOrder(sortRequests);
        if (success) {
            return Result.success("排序更新成功");
        }
        return Result.error("排序更新失败");
    }

    /**
     * 获取分类统计信息
     */
    @GetMapping("/stats")
    public Result<CategoryStats> getCategoryStats() {
        CategoryStats stats = bookCategoryService.getCategoryStats();
        return Result.success(stats);
    }

    /**
     * 排序请求实体类
     */
    public static class SortRequest {
        private Long id;
        private Integer sortOrder;

        // getters and setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Integer getSortOrder() { return sortOrder; }
        public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    }

    /**
     * 分类统计信息实体类
     */
    public static class CategoryStats {
        private Long totalCategories;
        private Long topLevelCategories;
        private Long subCategories;
        private Long categoriesWithBooks;

        // getters and setters
        public Long getTotalCategories() { return totalCategories; }
        public void setTotalCategories(Long totalCategories) { this.totalCategories = totalCategories; }
        public Long getTopLevelCategories() { return topLevelCategories; }
        public void setTopLevelCategories(Long topLevelCategories) { this.topLevelCategories = topLevelCategories; }
        public Long getSubCategories() { return subCategories; }
        public void setSubCategories(Long subCategories) { this.subCategories = subCategories; }
        public Long getCategoriesWithBooks() { return categoriesWithBooks; }
        public void setCategoriesWithBooks(Long categoriesWithBooks) { this.categoriesWithBooks = categoriesWithBooks; }
    }
}