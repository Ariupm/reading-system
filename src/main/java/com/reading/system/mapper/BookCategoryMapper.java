package com.reading.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.reading.system.entity.BookCategory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 图书分类Mapper接口
 */
@Mapper
public interface BookCategoryMapper extends BaseMapper<BookCategory> {
}