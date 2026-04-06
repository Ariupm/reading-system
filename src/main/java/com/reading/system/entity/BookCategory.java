package com.reading.system.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 图书分类实体类
 */
@Data
@TableName("book_category")
public class BookCategory {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private String name;
    
    private String description;
    
    private Long parentId;
    
    private String icon;
    
    private Integer level;
    
    private Integer sortOrder;
    
    private Integer status;
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdTime;
    
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedTime;
    
    @TableLogic
    private Integer deleted;
    
    // 子分类列表（非数据库字段）
    @TableField(exist = false)
    private java.util.List<BookCategory> children;

    // 图书数量（非数据库字段）
    @TableField(exist = false)
    private Long bookCount = 0L;
}