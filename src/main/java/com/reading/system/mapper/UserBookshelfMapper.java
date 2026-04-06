package com.reading.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.reading.system.entity.UserBookshelf;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户书架Mapper接口
 */
@Mapper
public interface UserBookshelfMapper extends BaseMapper<UserBookshelf> {
}