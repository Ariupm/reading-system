package com.reading.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.reading.system.entity.SystemLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统日志 Mapper 接口
 */
@Mapper
public interface SystemLogMapper extends BaseMapper<SystemLog> {
}
