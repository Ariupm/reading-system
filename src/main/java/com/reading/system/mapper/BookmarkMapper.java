package com.reading.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.reading.system.entity.Bookmark;
import org.apache.ibatis.annotations.Mapper;

/**
 * 书签 Mapper 接口
 */
@Mapper
public interface BookmarkMapper extends BaseMapper<Bookmark> {
}
