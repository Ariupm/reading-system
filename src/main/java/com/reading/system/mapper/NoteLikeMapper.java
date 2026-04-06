package com.reading.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.reading.system.entity.NoteLike;
import org.apache.ibatis.annotations.Mapper;

/**
 * 心情笔记点赞 Mapper 接口
 */
@Mapper
public interface NoteLikeMapper extends BaseMapper<NoteLike> {
}
