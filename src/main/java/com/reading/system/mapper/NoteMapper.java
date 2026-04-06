package com.reading.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.reading.system.entity.Note;
import org.apache.ibatis.annotations.Mapper;

/**
 * 心情笔记 Mapper 接口
 */
@Mapper
public interface NoteMapper extends BaseMapper<Note> {
}
