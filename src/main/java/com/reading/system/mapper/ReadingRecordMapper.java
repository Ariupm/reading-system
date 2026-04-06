package com.reading.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.reading.system.entity.ReadingRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 阅读记录Mapper接口
 */
@Mapper
public interface ReadingRecordMapper extends BaseMapper<ReadingRecord> {
}